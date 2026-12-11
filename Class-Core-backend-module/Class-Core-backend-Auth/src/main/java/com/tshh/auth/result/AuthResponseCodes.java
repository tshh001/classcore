package com.tshh.auth.result;

import cn.dev33.satoken.util.SaResult;

public final class AuthResponseCodes {
    public static final int BUSINESS_ERROR = 1100;
    public static final int INVALID_REQUEST = 1101;
    public static final int UNAUTHENTICATED = 1102;
    public static final int FORBIDDEN = 1103;
    public static final int CONFLICT = 1104;

    private AuthResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
