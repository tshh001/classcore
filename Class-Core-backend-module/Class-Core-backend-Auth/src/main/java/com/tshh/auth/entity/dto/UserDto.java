package com.tshh.auth.entity.dto;

/**
 * Public registration only supports student and teacher roles; omitted roleCode defaults to student.
 */
public record UserDto(
        String account,
        String password,
        String captchaKey,
        String captchaCode,
        String roleCode,
        String department,
        String title,
        String className,
        String departmentId,
        String majorId,
        String classNumber,
        String classId) {

    public UserDto(String account, String password, String captchaKey, String captchaCode,
                   String roleCode, String department, String title, String className) {
        this(account, password, captchaKey, captchaCode, roleCode, department, title, className,
                null, null, null, null);
    }

    public UserDto(String account, String password, String captchaKey, String captchaCode,
                   String roleCode, String department, String title, String className,
                   String departmentId, String majorId, String classNumber) {
        this(account, password, captchaKey, captchaCode, roleCode, department, title, className,
                departmentId, majorId, classNumber, null);
    }
}
