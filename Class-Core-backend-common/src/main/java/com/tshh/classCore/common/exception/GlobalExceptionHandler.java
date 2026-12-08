package com.tshh.classCore.common.exception;

import com.tshh.classCore.common.result.BaseResultCode;
import com.tshh.classCore.common.result.FileResultCode;
import com.tshh.classCore.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器
 *
 * <p>
 * 统一将异常转换为 {@link Result} 返回
 * </p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {


    /* ==================== 业务异常 ==================== */

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("【业务异常】code={}, message={}", e.getCode(), e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    /* ==================== 文件超出大小限制异常 ==================== */

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        log.warn("【文件超出大小限制】message={}", e.getMessage());
        return Result.error(FileResultCode.FILE_SIZE_EXCEED);
    }

    /* ==================== @RequestBody + @Valid 校验失败 ==================== */

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("【参数校验失败】message={}", msg);
        return Result.error(BaseResultCode.BAD_REQUEST.getCode(), msg);
    }

    /* ==================== 查询参数绑定 ==================== */

    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("【参数校验失败】message={}", msg);
        return Result.error(BaseResultCode.BAD_REQUEST.getCode(), msg);
    }

    /* ==================== 路径参数类型转换失败 ==================== */

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("【参数类型不匹配】name={}, value={}", e.getName(), e.getValue());
        return Result.error(BaseResultCode.BAD_REQUEST);
    }

    /* ==================== 请求体不可读 ==================== */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("【请求体解析失败】message={}", e.getMessage());
        return Result.error(BaseResultCode.BAD_REQUEST);
    }

    /* ==================== 请求方法不支持 ==================== */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("【请求方法不支持】message={}", e.getMessage(), e);
        return Result.error(BaseResultCode.NOT_ALLOW);
    }

    /* ==================== 处理 404 资源不存在（需配合配置开启） ==================== */
    @ExceptionHandler(NoHandlerFoundException.class)
    public Result<Void> handleNotFound(NoHandlerFoundException e) {
        log.warn("【资源不存在】message={}", e.getMessage());
        return Result.error(BaseResultCode.NOT_FOUND);
    }

    /* ==================== 兜底异常 ==================== */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("【系统异常】", e);
        return Result.error(BaseResultCode.INTERNAL_ERROR);
    }
}
