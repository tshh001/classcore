package com.tshh.classCore.notification.result;

import cn.dev33.satoken.util.SaResult;

public final class NotificationResponseCodes {
    public static final int BUSINESS_ERROR = 7100;
    public static final int INVALID_REQUEST = 7101;
    public static final int NOT_FOUND = 7102;
    public static final int FORBIDDEN = 7103;
    public static final int CONFLICT = 7104;

    private NotificationResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
