package com.tshh.auth.service;

import com.tshh.auth.entity.SysUser;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileEditPolicyTest {
    @Test
    void profileCompletionLeavesOneEditAvailable() {
        SysUser user = new SysUser();
        LocalDateTime completedAt = LocalDateTime.of(2026, 1, 1, 12, 0);

        ProfileEditPolicy.recordSave(user, completedAt, true);

        assertEquals(completedAt, user.getProfileCompletedAt());
        assertNull(user.getProfileLastEditAt());
        assertTrue(ProfileEditPolicy.canEdit(user, completedAt.plusDays(1)));
    }

    @Test
    void successfulEditLocksFurtherChangesUntilOneYearLater() {
        SysUser user = new SysUser();
        user.setProfileCompletedAt(LocalDateTime.of(2025, 1, 1, 12, 0));
        LocalDateTime editedAt = LocalDateTime.of(2026, 1, 1, 12, 0);

        assertTrue(ProfileEditPolicy.canEdit(user, editedAt));
        ProfileEditPolicy.recordSave(user, editedAt, true);

        assertFalse(ProfileEditPolicy.canEdit(user, editedAt.plusYears(1).minusSeconds(1)));
        assertTrue(ProfileEditPolicy.canEdit(user, editedAt.plusYears(1)));
        assertEquals(editedAt.plusYears(1), ProfileEditPolicy.availableAt(user));
    }

    @Test
    void unchangedSaveDoesNotConsumeTheAllowedEdit() {
        SysUser user = new SysUser();
        LocalDateTime completedAt = LocalDateTime.of(2025, 6, 1, 9, 0);
        user.setProfileCompletedAt(completedAt);

        ProfileEditPolicy.recordSave(user, completedAt.plusDays(1), false);

        assertNull(user.getProfileLastEditAt());
        assertTrue(ProfileEditPolicy.canEdit(user, completedAt.plusDays(1)));
    }
}
