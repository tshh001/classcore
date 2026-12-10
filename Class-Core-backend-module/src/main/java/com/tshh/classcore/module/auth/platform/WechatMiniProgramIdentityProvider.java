package com.tshh.classcore.module.auth.platform;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.tshh.classcore.module.auth.config.WechatProperties;
import com.tshh.classcore.module.auth.result.ModuleResultCode;
import com.tshh.classCore.common.exception.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class WechatMiniProgramIdentityProvider implements MiniProgramIdentityProvider {

    private final RestClient restClient;
    private final WechatProperties properties;

    public WechatMiniProgramIdentityProvider(RestClient.Builder restClientBuilder, WechatProperties properties) {
        this.restClient = restClientBuilder.baseUrl("https://api.weixin.qq.com").build();
        this.properties = properties;
    }

    @Override
    public PlatformIdentity exchangeAuthorizationCode(String code) {
        if (properties.getAppId().isBlank() || properties.getAppSecret().isBlank()) {
            throw new BusinessException(ModuleResultCode.WECHAT_CONFIGURATION_MISSING);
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
            throw new BusinessException(ModuleResultCode.WECHAT_SERVICE_UNAVAILABLE);
        }

        if (response == null || response.openId() == null || response.openId().isBlank()
                || (response.errorCode() != null && response.errorCode() != 0)) {
            throw new BusinessException(ModuleResultCode.WECHAT_CODE_INVALID);
        }

        return new PlatformIdentity("WECHAT_MINI_PROGRAM", response.openId(), response.unionId());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record WechatSessionResponse(
            @JsonProperty("openid") String openId,
            @JsonProperty("unionid") String unionId,
            @JsonProperty("errcode") Integer errorCode
    ) {
    }
}
