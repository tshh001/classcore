package com.tshh.classCore.assessment.result;

import cn.dev33.satoken.util.SaResult;

public final class AssessmentResponseCodes {
    public static final int BUSINESS_ERROR = 4100;
    public static final int INVALID_REQUEST = 4101;
    public static final int NOT_FOUND = 4102;
    public static final int FORBIDDEN = 4103;
    public static final int CONFLICT = 4104;

    private AssessmentResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
