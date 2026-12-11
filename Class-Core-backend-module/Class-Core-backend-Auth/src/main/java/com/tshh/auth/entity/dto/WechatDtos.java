package com.tshh.auth.entity.dto;

public final class WechatDtos {
    private WechatDtos() {
    }

    public record LoginRequest(String code, String captchaKey, String captchaCode) {
    }

    public record BindRequest(String code) {
    }
}
