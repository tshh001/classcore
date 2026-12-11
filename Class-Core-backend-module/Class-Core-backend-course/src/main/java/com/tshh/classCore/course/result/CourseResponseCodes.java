package com.tshh.classCore.course.result;

import cn.dev33.satoken.util.SaResult;

public final class CourseResponseCodes {
    public static final int BUSINESS_ERROR = 2100;
    public static final int INVALID_REQUEST = 2101;
    public static final int NOT_FOUND = 2102;
    public static final int FORBIDDEN = 2103;
    public static final int CONFLICT = 2104;

    private CourseResponseCodes() {
    }

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(BUSINESS_ERROR);
    }
}
