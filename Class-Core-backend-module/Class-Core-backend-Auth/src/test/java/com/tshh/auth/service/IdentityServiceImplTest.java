package com.tshh.auth.service;

import com.tshh.auth.entity.dto.IdentityDtos.LoginRequest;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.service.impl.IdentityServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IdentityServiceImplTest {

    @Test
    void rejectsLoginBeforeLookingUpAccountsWhenCaptchaIsInvalid() {
        SysUserMapper userMapper = mock(SysUserMapper.class);
        UserService userService = mock(UserService.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        when(userService.verifyCaptcha("captcha-key", "wrong")).thenReturn(false);
        IdentityServiceImpl service =
                new IdentityServiceImpl(userMapper, userService, passwordEncoder, authorizationService);

        service.login(new LoginRequest("student", "password", "captcha-key", "wrong"));

        verifyNoInteractions(userMapper, passwordEncoder);
    }
}
