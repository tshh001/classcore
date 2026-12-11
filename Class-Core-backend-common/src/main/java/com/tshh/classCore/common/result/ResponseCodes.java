package com.tshh.classCore.common.result;

import cn.dev33.satoken.util.SaResult;

/**
 * Stable response codes shared by framework errors and business modules.
 */
public final class ResponseCodes {
    public static final int SUCCESS = 200;
    public static final int INVALID_REQUEST = 1001;
    public static final int UNAUTHENTICATED = 1002;
    public static final int FORBIDDEN = 1003;
    public static final int PAYLOAD_TOO_LARGE = 1004;
    public static final int INTERNAL_ERROR = 1005;
    public static final int NOT_FOUND = 1006;
    public static final int METHOD_NOT_ALLOWED = 1007;
    public static final int NOT_IMPLEMENTED = 1008;

    private ResponseCodes() {
    }

    public enum Module {
        AUTH(1100),
        COURSE(2100),
        DISCUSSION(3100),
        ASSESSMENT(4100),
        VOTE(5100),
        MATERIAL(6100),
        NOTIFICATION(7100),
        STATISTICS(8100),
        ADMINISTRATION(9100);

        private final int errorCode;

        Module(int errorCode) {
            this.errorCode = errorCode;
        }

        public int errorCode() {
            return errorCode;
        }
    }

    public static SaResult error(Module module, String message) {
        return SaResult.error(message).setCode(module.errorCode());
    }
}
