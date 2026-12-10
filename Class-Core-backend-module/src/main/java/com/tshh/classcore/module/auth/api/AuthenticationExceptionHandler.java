package com.tshh.classcore.module.auth.api;

import cn.dev33.satoken.exception.NotLoginException;
import com.tshh.classCore.common.result.BaseResultCode;
import com.tshh.classCore.common.result.Result;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthenticationExceptionHandler {

    @ExceptionHandler(NotLoginException.class)
    public Result<Void> handleNotLoggedIn(NotLoginException exception) {
        return Result.error(BaseResultCode.UNAUTHORIZED);
    }
}
