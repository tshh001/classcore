package com.tshh.auth.entity.vo;

/**
 * 验证码图片及其唯一标识。
 */
public record CaptchaVO(String captchaImg, String captchaKey) {
}
