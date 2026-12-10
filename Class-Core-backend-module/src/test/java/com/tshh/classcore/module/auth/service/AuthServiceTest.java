package com.tshh.classcore.module.auth.service;

import com.tshh.classcore.module.auth.platform.MiniProgramIdentityProvider;
import com.tshh.classcore.module.auth.repository.UserAccountRepository;
import com.tshh.classcore.module.captcha.service.CaptchaService;
import com.tshh.classCore.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AuthServiceTest {

    @Test
    void rejectsInvalidCaptchaBeforeContactingWechatOrCreatingAnAccount() {
        MiniProgramIdentityProvider identityProvider = mock(MiniProgramIdentityProvider.class);
        CaptchaService captchaService = mock(CaptchaService.class);
        UserAccountRepository userAccountRepository = mock(UserAccountRepository.class);
        BusinessException captchaFailure = new BusinessException(40001, "验证码无效或已过期");
        doThrow(captchaFailure).when(captchaService).verifyAndConsume("captcha-id", "wrong");
        AuthService authService = new AuthService(identityProvider, captchaService, userAccountRepository);

        BusinessException thrown = assertThrows(
                BusinessException.class,
                () -> authService.login(new AuthService.LoginRequest("wx-code", "captcha-id", "wrong"))
        );

        assertSame(captchaFailure, thrown);
        verifyNoInteractions(identityProvider, userAccountRepository);
    }
}
