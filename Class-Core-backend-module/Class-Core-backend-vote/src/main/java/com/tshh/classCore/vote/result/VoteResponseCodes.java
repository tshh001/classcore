package com.tshh.classCore.vote.result;

import cn.dev33.satoken.util.SaResult;

public final class VoteResponseCodes {
    public static final int BUSINESS_ERROR = 5100;
    public static final int INVALID_REQUEST = 5101;
    public static final int NOT_FOUND = 5102;
    public static final int FORBIDDEN = 5103;
    public static final int CONFLICT = 5104;

    private VoteResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
