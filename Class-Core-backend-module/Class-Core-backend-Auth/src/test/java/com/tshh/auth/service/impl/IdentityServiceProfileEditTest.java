package com.tshh.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.ProfileCatalogMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.result.AuthResponseCodes;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.auth.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityServiceProfileEditTest {
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private ProfileCatalogMapper profileCatalogMapper;
    @Mock
    private UserService userService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserAuthorizationService authorizationService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private IdentityServiceImpl identityService;

    @Test
    void rejectsProfileEditDuringOneYearCooldown() {
        SysUser user = existingUser();
        user.setProfileLastEditAt(LocalDateTime.now().minusMonths(6));
        when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(user);

        SaResult result;
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn(user.getId());
            result = identityService.updateProfile(changedName("Updated name"));
        }

        assertNotNull(result);
        assertEquals(AuthResponseCodes.BUSINESS_ERROR, result.getCode());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void allowsOneEditAndStartsCooldownAfterSuccessfulSave() {
        SysUser user = existingUser();
        when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(user);
        when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

        SaResult result;
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn(user.getId());
            result = identityService.updateProfile(changedName("Updated name"));
        }

        assertEquals(200, result.getCode());
        assertNotNull(user.getProfileLastEditAt());
    }

    @Test
    void firstProfileSaveCompletesProfileWithoutConsumingTheEdit() {
        SysUser user = existingUser();
        user.setProfileCompletedAt(null);
        when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(user);
        when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

        SaResult result;
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn(user.getId());
            result = identityService.updateProfile(changedName("Completed profile"));
        }

        assertEquals(200, result.getCode());
        assertNotNull(user.getProfileCompletedAt());
        org.junit.jupiter.api.Assertions.assertNull(user.getProfileLastEditAt());
    }

    @Test
    void existingClassDataDoesNotTurnAnUnchangedSaveIntoAnEdit() {
        SysUser user = existingUser();
        user.setDepartmentId("department-id");
        user.setMajorId("major-id");
        user.setClassName(null);
        user.setProfileLastEditAt(LocalDateTime.now().minusMonths(6));
        when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(user);
        when(profileCatalogMapper.findEnabledDepartmentName("department-id")).thenReturn("Department");
        when(profileCatalogMapper.findEnabledMajorName("major-id", "department-id")).thenReturn("Major");
        when(profileCatalogMapper.findMajorName("major-id")).thenReturn("Major");
        when(authorizationService.rolesFor(user.getId())).thenReturn(List.of("student"));

        SaResult result;
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn(user.getId());
            result = identityService.updateProfile(changedName(user.getName()));
        }

        assertEquals(200, result.getCode());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    private SysUser existingUser() {
        SysUser user = new SysUser();
        user.setId("user-id");
        user.setName("Current name");
        user.setProfileCompletedAt(LocalDateTime.now().minusYears(2));
        return user;
    }

    private SysUser changedName(String name) {
        SysUser request = new SysUser();
        request.setName(name);
        return request;
    }
}
