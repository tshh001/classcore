package com.tshh.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.dto.IdentityDtos.LoginRequest;
import com.tshh.auth.entity.dto.IdentityDtos.PasswordUpdate;
import com.tshh.auth.mapper.ProfileCatalogMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.auth.service.UserService;
import com.tshh.classCore.common.event.SystemAuditEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdentityServiceImplTest {
    @Test
    void changingPasswordInvalidatesEverySessionForTheAccount() {
        SysUser user = new SysUser();
        user.setId("user-id");
        user.setPasswordHash("old-hash");
        SysUserMapper userMapper = mock(SysUserMapper.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(userMapper.selectById("user-id")).thenReturn(user);
        when(passwordEncoder.matches("old-password", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");
        when(userMapper.updateById(any(SysUser.class))).thenReturn(1);
        IdentityServiceImpl service = new IdentityServiceImpl(
                userMapper, mock(ProfileCatalogMapper.class), mock(UserService.class), passwordEncoder,
                mock(UserAuthorizationService.class), mock(ApplicationEventPublisher.class));

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("user-id");

            var result = service.updatePassword(new PasswordUpdate("old-password", "new-password"));

            assertEquals(200, result.getCode());
            stpUtil.verify(() -> StpUtil.kickout("user-id"));
        }
    }

    @Test
    void recordsFailedLoginWithoutStoringTheSubmittedAccount() {
        SysUser user = new SysUser();
        user.setId("user-id");
        user.setStatus(1);
        user.setPasswordHash("stored-hash");
        SysUserMapper userMapper = mock(SysUserMapper.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        UserService userService = mock(UserService.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(userService.verifyCaptcha("captcha-key", "1234")).thenReturn(true);
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);
        IdentityServiceImpl service = new IdentityServiceImpl(
                userMapper, mock(ProfileCatalogMapper.class), userService, passwordEncoder,
                mock(UserAuthorizationService.class), eventPublisher);

        var result = service.login(new LoginRequest("private-account", "wrong-password",
                "captcha-key", "1234"));

        assertEquals(1100, result.getCode());
        verify(eventPublisher).publishEvent(new SystemAuditEvent("user-id", "AUTH_LOGIN_FAILURE",
                "AUTHENTICATION", null, "FAILURE"));
    }
}
