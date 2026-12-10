package com.tshh.classcore.module.auth.result;

import com.tshh.classCore.common.result.IResultCode;

public enum ModuleResultCode implements IResultCode {
    CAPTCHA_INVALID(40001, "验证码无效或已过期"),
    WECHAT_CODE_INVALID(40002, "微信授权码无效"),
    WECHAT_SERVICE_UNAVAILABLE(50301, "微信登录服务暂不可用"),
    WECHAT_CONFIGURATION_MISSING(50001, "微信小程序登录配置缺失");

    private final Integer code;
    private final String message;

    ModuleResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public Integer getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
