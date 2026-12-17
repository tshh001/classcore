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
        String className) {
}
