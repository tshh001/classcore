package com.tshh.classCore.common.result;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 统一响应结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> implements Serializable {

    // 状态码
    private Integer code;
    // 状态码描述信息
    private String message;
    // 响应数据
    private T data;

    // ==================== 成功 ====================

    public static <T> Result<T> success() {
        return build(BaseResultCode.SUCCESS, null);
    }

    public static <T> Result<T> success(T data) {
        return build(BaseResultCode.SUCCESS, data);
    }

    // ==================== 失败 ====================

    public static <T> Result<T> error(IResultCode resultCode) {
        return build(resultCode, null);
    }

    public static <T> Result<T> error(Integer code, String message) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMessage(message);
        return r;
    }

    // ==================== 内部构建 ====================

    private static <T> Result<T> build(IResultCode resultCode, T data) {
        Result<T> r = new Result<>();
        r.setCode(resultCode.getCode());
        r.setMessage(resultCode.getMessage());
        r.setData(data);
        return r;
    }
}
