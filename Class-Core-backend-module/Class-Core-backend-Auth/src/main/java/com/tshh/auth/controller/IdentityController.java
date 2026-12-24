package com.tshh.auth.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.auth.entity.dto.IdentityDtos.*;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.service.IdentityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import com.tshh.auth.result.AuthResponseCodes;
import com.tshh.auth.service.AuthRateLimitService;
import java.time.Duration;

import java.util.List;

/**
 * 登录及个人资料接口。
 */
@Tag(name = "登录与个人资料", description = "账号登录、退出、当前用户、个人资料与密码")
@RestController
@RequiredArgsConstructor
public class IdentityController {
    private final IdentityService identityService;
    private final AuthRateLimitService rateLimitService;

    @PostMapping(value = "/auth/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult login(@Valid @RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        String clientAddress = servletRequest.getRemoteAddr();
        String account = request == null || request.account() == null ? "" : request.account().trim();
        if (!rateLimitService.allow("login-ip", clientAddress, 60, Duration.ofMinutes(10))
                || !rateLimitService.allow("login-account",
                clientAddress + ":" + account,
                10, Duration.ofMinutes(10))) {
            return AuthResponseCodes.error("登录请求过于频繁，请稍后重试");
        }
        return identityService.login(request);
    }

    @PostMapping("/auth/logout")
    public SaResult logout() {
        return identityService.logout();
    }

    @GetMapping("/auth/me")
    public SaResult currentUser() {
        return identityService.currentUser();
    }

    @GetMapping("/users/me")
    public SaResult profile() {
        return identityService.profile();
    }

    @PutMapping(value = "/users/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateProfile(@RequestBody SysUser request) {
        return identityService.updateProfile(request);
    }

    @PutMapping(value = "/users/me/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updatePassword(@RequestBody PasswordUpdate request) {
        return identityService.updatePassword(request);
    }
}
