package com.tshh.classCore.discussion.result;

import cn.dev33.satoken.util.SaResult;

public final class DiscussionResponseCodes {
    public static final int BUSINESS_ERROR = 3100;
    public static final int INVALID_REQUEST = 3101;
    public static final int NOT_FOUND = 3102;
    public static final int FORBIDDEN = 3103;
    public static final int CONFLICT = 3104;

    private DiscussionResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
