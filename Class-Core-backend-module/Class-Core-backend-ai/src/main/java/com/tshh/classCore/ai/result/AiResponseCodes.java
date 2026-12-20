package com.tshh.classCore.ai.result;

import cn.dev33.satoken.util.SaResult;

public final class AiResponseCodes {
    private AiResponseCodes() {}

    public static SaResult error(String message) {
        return SaResult.error(message).setCode(2600);
    }
}
