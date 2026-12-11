package com.tshh.auth.wechat;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WechatMiniProgramIdentityProviderTest {

    @Test
    void exchangesAuthorizationCodeForOpenId() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(
                        "https://api.weixin.qq.com/sns/jscode2session"
                                + "?appid=app-id&secret=app-secret&js_code=temporary-code"
                                + "&grant_type=authorization_code"
                ))
                .andRespond(withSuccess(
                        "{\"openid\":\"openid-1\",\"unionid\":\"union-1\"}",
                        MediaType.APPLICATION_JSON
                ));
        WechatProperties properties = new WechatProperties();
        properties.setAppId("app-id");
        properties.setAppSecret("app-secret");
        WechatMiniProgramIdentityProvider provider =
                new WechatMiniProgramIdentityProvider(builder, properties);

        WechatMiniProgramIdentityProvider.PlatformIdentity identity =
                provider.exchangeAuthorizationCode("temporary-code");

        assertEquals("openid-1", identity.subject());
        assertEquals("union-1", identity.unionId());
        server.verify();
    }

    @Test
    void rejectsInvalidAuthorizationCode() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(org.hamcrest.Matchers.startsWith(
                        "https://api.weixin.qq.com/sns/jscode2session"
                )))
                .andRespond(withSuccess(
                        "{\"errcode\":40029,\"errmsg\":\"invalid code\"}",
                        MediaType.APPLICATION_JSON
                ));
        WechatProperties properties = new WechatProperties();
        properties.setAppId("app-id");
        properties.setAppSecret("app-secret");
        WechatMiniProgramIdentityProvider provider =
                new WechatMiniProgramIdentityProvider(builder, properties);

        assertThrows(WechatAuthenticationException.class,
                () -> provider.exchangeAuthorizationCode("invalid-code"));
        server.verify();
    }
}
