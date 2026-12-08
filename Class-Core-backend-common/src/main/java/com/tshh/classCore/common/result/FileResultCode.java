package com.tshh.classCore.common.result;


import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文件相关的状态码
 */
@Getter
@AllArgsConstructor
public enum FileResultCode implements IResultCode {

    /** 文件为空 */
    FILE_IS_NULL(1001, "文件为空，请选择文件"),
    /** 文件大小为0 */
    FILE_SIZE_ZERO(1002, "文件大小为0，请上传有效文件"),
    /** 文件名为空 */
    FILE_NAME_EMPTY(1003, "文件名为空，请上传有效文件"),
    /** 文件过大 */
    FILE_SIZE_EXCEED(1004, "文件大小超出限制"),
    /** 不支持的文件类型 **/
    FILE_TYPE_NOT_ALLOWED(1005, "不支持的文件类型"),
    /** 上传失败 */
    FILE_UPLOAD_ERROR(1006, "文件上传失败，请稍后再试"),
    /** 删除失败 */
    FILE_DELETE_ERROR(1007, "文件删除失败，请稍后再试"),

    ;

    private final Integer code;
    private final String message;
}
