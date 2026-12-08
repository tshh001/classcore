package com.tshh.classCore.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 基础响应状态码
 * 业务状态码请在各业务模块中单独定义枚举并实现 {@link IResultCode}。
 */
@Getter
@AllArgsConstructor
public enum BaseResultCode implements IResultCode {

    /** 操作成功 **/
    SUCCESS(200, "操作成功"),
    /** 请求有误 **/
    BAD_REQUEST(400, "请求有误"),
    /** 未授权，请先登录 **/
    UNAUTHORIZED(401, "未授权"),
    /** 无权限访问 **/
    FORBIDDEN(403, "无权限访问"),
    /** 资源不存在 **/
    NOT_FOUND(404, "资源不存在"),
    /** 请求方式不允许 **/
    NOT_ALLOW(405,  "请求方式不允许"),
    /** 服务器内部错误 **/
    INTERNAL_ERROR(500, "系统内部错误"),

    ;

    private final Integer code;
    private final String message;
}
