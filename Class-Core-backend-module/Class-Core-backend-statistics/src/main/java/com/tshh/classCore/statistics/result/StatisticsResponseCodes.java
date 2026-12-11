package com.tshh.classCore.statistics.result;

import cn.dev33.satoken.util.SaResult;

public final class StatisticsResponseCodes {
    public static final int BUSINESS_ERROR = 8100;
    public static final int INVALID_REQUEST = 8101;
    public static final int NOT_FOUND = 8102;
    public static final int FORBIDDEN = 8103;
    public static final int CONFLICT = 8104;

    private StatisticsResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
