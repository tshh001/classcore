package com.tshh.classCore.material.result;

import cn.dev33.satoken.util.SaResult;

public final class MaterialResponseCodes {
    public static final int BUSINESS_ERROR = 6100;
    public static final int INVALID_REQUEST = 6101;
    public static final int NOT_FOUND = 6102;
    public static final int FORBIDDEN = 6103;
    public static final int CONFLICT = 6104;

    private MaterialResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
