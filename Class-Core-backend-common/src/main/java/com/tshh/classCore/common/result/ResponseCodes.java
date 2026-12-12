package com.tshh.classCore.common.result;

/**
 * Stable response codes for framework-level errors only.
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

}
