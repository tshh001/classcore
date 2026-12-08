package com.tshh.classCore.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum StatusEnum {

    DISABLE(0, "禁用"),
    ENABLE(1, "启用")

    ;

    private final Integer status;
    private final String message;

    /**
     * 校验状态值是否合法，供 @IsEnumValue 注解反射调用
     * 数据为空直接返回true，交由其他非空校验注解校验
     */
    public static boolean isValid(Integer status) {
        if (status == null) {
            return true;
        }
        for (StatusEnum value : values()) {
            if (value.status.equals(status)) {
                return true;
            }
        }
        return false;
    }
}
