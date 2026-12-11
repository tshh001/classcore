package com.tshh.auth.controller;

import cn.dev33.satoken.util.SaResult;
import com.tshh.auth.entity.dto.WechatDtos.BindRequest;
import com.tshh.auth.entity.dto.WechatDtos.LoginRequest;
import com.tshh.auth.service.WechatIdentityService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WechatController {

    private final WechatIdentityService wechatIdentityService;

    @PostMapping("/auth/wechat/login")
    public SaResult login(@RequestBody LoginRequest request) {
        return wechatIdentityService.login(request);
    }

    @PostMapping("/auth/wechat/bind")
    public SaResult bind(@RequestBody BindRequest request) {
        return wechatIdentityService.bind(request);
    }
}
