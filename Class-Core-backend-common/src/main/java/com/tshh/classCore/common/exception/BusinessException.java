package com.tshh.classCore.common.exception;

import com.tshh.classCore.common.result.IResultCode;
import lombok.Getter;

/**
 * 自定义业务异常 —— 抛出后由全局异常处理器统一拦截
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code;

    public BusinessException(IResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
