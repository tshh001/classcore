package com.tshh.classcore.validation.anno;


import com.tshh.classcore.validation.validator.IsEnumValueValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = IsEnumValueValidator.class)
public @interface IsEnumValue {

    /**
     * 错误提示信息
     */
    String message() default "参数值有误";

    /**
     * 分组校验
     */
    Class<?>[] groups() default {};

    /**
     * 负载信息
     */
    Class<? extends Payload>[] payload() default {};

    /**
     * 指定需要校验的枚举类
     */
    Class<? extends Enum<?>> enumClass();
}
