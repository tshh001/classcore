package com.tshh.auth.entity.dto;

/**
 * 注册请求字段暂定；需要结合实际注册规则确认。
 */
public record UserDto(String account, String password, String captchaKey, String captchaCode) {
}
