package com.tshh.auth.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import cn.dev33.satoken.util.SaResult;
import com.tshh.auth.entity.dto.WechatDtos.BindRequest;
import com.tshh.auth.entity.dto.WechatDtos.LoginRequest;
import com.tshh.auth.service.WechatIdentityService;
import com.tshh.auth.service.AuthRateLimitService;
import com.tshh.auth.result.AuthResponseCodes;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import java.time.Duration;

@Tag(name = "微信登录", description = "微信登录与微信身份绑定")
@RestController
@RequiredArgsConstructor
public class WechatController {

    private final WechatIdentityService wechatIdentityService;
    private final AuthRateLimitService rateLimitService;

    @PostMapping("/auth/wechat/login")
    public SaResult login(@RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        if (!rateLimitService.allow("wechat-login", servletRequest.getRemoteAddr(), 60, Duration.ofMinutes(10))) {
            return AuthResponseCodes.error("登录请求过于频繁，请稍后重试");
        }
        return wechatIdentityService.login(request);
    }

    @PostMapping("/auth/wechat/bind")
    public SaResult bind(@RequestBody BindRequest request) {
        return wechatIdentityService.bind(request);
    }
}
