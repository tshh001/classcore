package com.tshh.auth.service;

import com.tshh.auth.entity.SysUser;

import java.time.LocalDateTime;

public final class ProfileEditPolicy {
    private ProfileEditPolicy() {
    }

    public static boolean canEdit(SysUser user, LocalDateTime now) {
        LocalDateTime availableAt = availableAt(user);
        return availableAt == null || !now.isBefore(availableAt);
    }

    public static LocalDateTime availableAt(SysUser user) {
        return user.getProfileLastEditAt() == null
                ? null
                : user.getProfileLastEditAt().plusYears(1);
    }

    public static void recordSave(SysUser user, LocalDateTime now, boolean profileChanged) {
        if (user.getProfileCompletedAt() == null) {
            user.setProfileCompletedAt(now);
        } else if (profileChanged) {
            user.setProfileLastEditAt(now);
        }
    }
}
