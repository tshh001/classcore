package com.tshh.auth.controller;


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

import java.util.List;

/**
 * 登录及个人资料接口。
 */
@RestController
@RequiredArgsConstructor
public class IdentityController {
    private final IdentityService identityService;


    @PostMapping(value = "/auth/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult login(@Valid @RequestBody LoginRequest request) {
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
