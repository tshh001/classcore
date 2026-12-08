package com.tshh.classCore.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum YesOrNoEnum {

    YES(1, "是"),
    NO(0, "否")

    ;

    private final Integer code;
    private final String message;

    /**
     * 校验状态值是否合法，供 @IsEnumValue 注解反射调用
     * 数据为空直接返回true，交由其他非空校验注解校验
     */
    public static boolean isValid(Integer code) {
        if (code == null) {
            return true;
        }
        for (YesOrNoEnum value : values()) {
            if (value.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
    /**
     * 根据编码获取中文描述（如导出场景 1 -> 是，0 -> 否）
     */
    public static String messageOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (YesOrNoEnum value : values()) {
            if (value.code.equals(code)) {
                return value.message;
            }
        }
        return "";
    }
}
