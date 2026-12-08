package com.tshh.classCore.common.result;

/**
 * 响应状态码接口
 * 所有异常状态码都需要实现该接口
 * 用于区分基础异常码与不同业务异常码
 */
public interface IResultCode {

    Integer getCode();

    String getMessage();
}
