package com.tshh.classCore.common.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.result.ResponseCodes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
 * 统一将异常转换为 {@link SaResult} 返回
 * </p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(FeatureNotImplementedException.class)
    public ResponseEntity<SaResult> handleNotImplemented(FeatureNotImplementedException e) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED)
                .body(SaResult.error(e.getMessage()).setCode(ResponseCodes.NOT_IMPLEMENTED));
    }

    @ExceptionHandler(NotLoginException.class)
    public SaResult handleNotLogin(NotLoginException e) {
        log.warn("【未登录】message={}", e.getMessage());
        return SaResult.error(e.getMessage()).setCode(ResponseCodes.UNAUTHENTICATED);
    }

    @ExceptionHandler({NotPermissionException.class, NotRoleException.class})
    public SaResult handleNotPermission(Exception e) {
        log.warn("【无权限】message={}", e.getMessage());
        return SaResult.error("无权限访问").setCode(ResponseCodes.FORBIDDEN);
    }

    /* ==================== 业务异常 ==================== */

    @ExceptionHandler(BusinessException.class)
    public SaResult handleBusinessException(BusinessException e) {
        log.warn("【业务异常】code={}, message={}", e.getCode(), e.getMessage());
        return SaResult.error(e.getMessage()).setCode(e.getCode());
    }

    /* ==================== 文件超出大小限制异常 ==================== */

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public SaResult handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        log.warn("【文件超出大小限制】message={}", e.getMessage());
        return SaResult.error("文件大小超出限制").setCode(ResponseCodes.PAYLOAD_TOO_LARGE);
    }

    /* ==================== @RequestBody + @Valid 校验失败 ==================== */

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public SaResult handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("【参数校验失败】message={}", msg);
        return SaResult.error(msg).setCode(ResponseCodes.INVALID_REQUEST);
    }

    /* ==================== 查询参数绑定 ==================== */

    @ExceptionHandler(BindException.class)
    public SaResult handleBindException(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("【参数校验失败】message={}", msg);
        return SaResult.error(msg).setCode(ResponseCodes.INVALID_REQUEST);
    }

    /* ==================== 路径参数类型转换失败 ==================== */

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public SaResult handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("【参数类型不匹配】name={}, value={}", e.getName(), e.getValue());
        return SaResult.error("请求有误").setCode(ResponseCodes.INVALID_REQUEST);
    }

    /* ==================== 请求体不可读 ==================== */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public SaResult handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("【请求体解析失败】message={}", e.getMessage());
        return SaResult.error("请求有误").setCode(ResponseCodes.INVALID_REQUEST);
    }

    /* ==================== 请求方法不支持 ==================== */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public SaResult handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("【请求方法不支持】message={}", e.getMessage(), e);
        return SaResult.error("请求方式不允许").setCode(ResponseCodes.METHOD_NOT_ALLOWED);
    }

    /* ==================== 处理 404 资源不存在（需配合配置开启） ==================== */
    @ExceptionHandler(NoHandlerFoundException.class)
    public SaResult handleNotFound(NoHandlerFoundException e) {
        log.warn("【资源不存在】message={}", e.getMessage());
        return SaResult.error("资源不存在").setCode(ResponseCodes.NOT_FOUND);
    }

    /* ==================== 兜底异常 ==================== */
    @ExceptionHandler(Exception.class)
    public SaResult handleException(Exception e) {
        log.error("【系统异常】", e);
        return SaResult.error("系统内部错误").setCode(ResponseCodes.INTERNAL_ERROR);
    }
}
