package com.tshh.classCore.administration.result;

import cn.dev33.satoken.util.SaResult;

public final class AdministrationResponseCodes {
    public static final int BUSINESS_ERROR = 9100;
    public static final int INVALID_REQUEST = 9101;
    public static final int NOT_FOUND = 9102;
    public static final int FORBIDDEN = 9103;
    public static final int CONFLICT = 9104;

    private AdministrationResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
