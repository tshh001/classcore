package com.tshh.auth.service.impl;

import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.auth.service.CaptchaService;
import com.tshh.classCore.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private CaptchaService captchaService;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private SysUserRoleMapper sysUserRoleMapper;
    @Mock
    private PasswordEncoder passwordEncoder;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(
                captchaService, sysUserMapper, sysRoleMapper, sysUserRoleMapper, passwordEncoder);
        when(captchaService.verifyAndConsume("captcha-key", "1234")).thenReturn(true);
        when(sysUserMapper.selectCount(any())).thenReturn(0L);
    }

    @Test
    void registrationAssignsTheExistingStudentRole() throws NoSuchMethodException {
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(sysUserMapper.insert(any(SysUser.class))).thenReturn(1);
        when(sysUserRoleMapper.insert(any(SysUserRole.class))).thenReturn(1);
        SysRole studentRole = new SysRole();
        studentRole.setId("student-role");
        studentRole.setCode("student");
        when(sysRoleMapper.selectOne(any())).thenReturn(studentRole);

        userService.registerUser(registrationRequest());

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        ArgumentCaptor<SysUserRole> roleCaptor = ArgumentCaptor.forClass(SysUserRole.class);
        verify(sysUserMapper).insert(userCaptor.capture());
        verify(sysUserRoleMapper).insert(roleCaptor.capture());
        assertEquals(userCaptor.getValue().getId(), roleCaptor.getValue().getUserId());
        assertEquals("student-role", roleCaptor.getValue().getRoleId());
        assertNotNull(UserServiceImpl.class.getMethod("registerUser", UserDto.class)
                .getAnnotation(Transactional.class));
    }

    @Test
    void missingStudentRoleFailsWithoutCreatingAUser() {
        when(sysRoleMapper.selectOne(any())).thenReturn(null);

        BusinessException exception = assertThrows(
                BusinessException.class, () -> userService.registerUser(registrationRequest()));

        assertEquals("系统未配置 student 角色，无法完成注册", exception.getMessage());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
        verify(sysUserRoleMapper, never()).insert(any(SysUserRole.class));
    }

    private UserDto registrationRequest() {
        return new UserDto("new-student", "password123", "captcha-key", "1234");
    }
}
