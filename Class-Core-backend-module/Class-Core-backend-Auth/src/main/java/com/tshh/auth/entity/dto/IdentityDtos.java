package com.tshh.auth.entity.dto;

import java.util.List;

public final class IdentityDtos {
    private IdentityDtos() {
    }

    public record LoginRequest(String account, String password, String captchaKey, String captchaCode) {
    }

    public record PasswordUpdate(String oldPassword, String newPassword) {
    }

    public record User(String id,
                       String account,
                       String name,
                       List<String> roles,
                       Integer status,
                       String department,
                       String departmentId,
                       String majorId,
                       String classId,
                       String major,
                       String classNumber,
                       String title,
                       String className,
                       String contact,
                       boolean profileEditAllowed,
                       java.time.LocalDateTime profileEditAvailableAt) {
    }

    public record Menu(String id, String name, String path, String parentId) {
    }

    public record LoginResult(String tokenName, String tokenValue, User user, List<String> permissions) {
    }

    public record CurrentUser(User user, List<String> permissions, List<Menu> menus) {
    }

}
