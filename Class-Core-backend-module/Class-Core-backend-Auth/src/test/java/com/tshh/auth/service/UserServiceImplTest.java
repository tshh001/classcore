package com.tshh.auth.service;

import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.service.impl.UserServiceImpl;
import com.tshh.classCore.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class UserServiceImplTest {

    @Test
    void rejectsPasswordsOutsideBcryptLimitBeforeConsumingCaptcha() {
        CaptchaService captchaService = mock(CaptchaService.class);
        SysUserMapper userMapper = mock(SysUserMapper.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        UserServiceImpl service = new UserServiceImpl(captchaService, userMapper, passwordEncoder);
        UserDto request = new UserDto("student", "a".repeat(73), "captcha-key", "code");

        assertThrows(BusinessException.class, () -> service.registerUser(request));

        verifyNoInteractions(captchaService, userMapper, passwordEncoder);
    }
}
