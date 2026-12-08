package com.tshh.classcore.validation.validator;


import com.tshh.classcore.validation.anno.IsEnumValue;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Method;

/**
 * 枚举数据校验器
 */
public class IsEnumValueValidator implements ConstraintValidator<IsEnumValue, Integer> {

    // 校验方法名称
    private static final String VALID_METHOD_NAME = "isValid";
    // 枚举类对应Class对象
    private Class<? extends Enum<?>> enumClass;
    // 校验方法
    private Method isValidMethod;

    @Override
    public void initialize(IsEnumValue constraintAnnotation) {
        try {
            // 获取枚举类
            this.enumClass = constraintAnnotation.enumClass();
            // 获取静态的isValid(Integer)方法
            this.isValidMethod = enumClass.getMethod(VALID_METHOD_NAME, Integer.class);
        } catch (NoSuchMethodException e) {
            throw new RuntimeException("枚举类 " + enumClass.getName() + " 未定义静态的校验方法");
        }
    }

    @Override
    public boolean isValid(Integer i, ConstraintValidatorContext constraintValidatorContext) {
        try {
            // 直接调用静态的isValid方法，参数为待校验值
            Boolean result = (Boolean) isValidMethod.invoke(null, i);
            // 防止isValid返回null，默认视为不合法
            return Boolean.TRUE.equals(result);
        } catch (Exception e) {
            throw new RuntimeException("调用枚举 " + enumClass.getName() + " 的静态校验方法失败，参数值：" + i);
        }
    }
}
