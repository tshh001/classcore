package com.tshh.auth.wechat;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class WechatMiniProgramIdentityProvider {

    private final RestClient restClient;
    private final WechatProperties properties;

    public WechatMiniProgramIdentityProvider(RestClient.Builder restClientBuilder, WechatProperties properties) {
        this.restClient = restClientBuilder.baseUrl("https://api.weixin.qq.com").build();
        this.properties = properties;
    }

    public PlatformIdentity exchangeAuthorizationCode(String code) {
        if (properties.getAppId().isBlank() || properties.getAppSecret().isBlank()) {
            throw new WechatAuthenticationException("微信小程序登录配置缺失");
        }

        WechatSessionResponse response;
        try {
            response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/sns/jscode2session")
                            .queryParam("appid", properties.getAppId())
                            .queryParam("secret", properties.getAppSecret())
                            .queryParam("js_code", code)
                            .queryParam("grant_type", "authorization_code")
                            .build())
                    .retrieve()
                    .body(WechatSessionResponse.class);
        } catch (RestClientException exception) {
            throw new WechatAuthenticationException("微信登录服务暂不可用");
        }

        if (response == null || response.openId() == null || response.openId().isBlank()
                || (response.errorCode() != null && response.errorCode() != 0)) {
            throw new WechatAuthenticationException("微信授权码无效");
        }
        return new PlatformIdentity(response.openId(), response.unionId());
    }

    public record PlatformIdentity(String subject, String unionId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record WechatSessionResponse(
            @JsonProperty("openid") String openId,
            @JsonProperty("unionid") String unionId,
            @JsonProperty("errcode") Integer errorCode
    ) {
    }
}
