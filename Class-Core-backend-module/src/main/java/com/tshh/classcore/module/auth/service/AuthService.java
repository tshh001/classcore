package com.tshh.classcore.module.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.classcore.module.auth.platform.MiniProgramIdentityProvider;
import com.tshh.classcore.module.auth.platform.PlatformIdentity;
import com.tshh.classcore.module.auth.repository.UserAccountRepository;
import com.tshh.classcore.module.captcha.service.CaptchaService;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final MiniProgramIdentityProvider identityProvider;
    private final CaptchaService captchaService;
    private final UserAccountRepository userAccountRepository;

    public AuthService(
            MiniProgramIdentityProvider identityProvider,
            CaptchaService captchaService,
            UserAccountRepository userAccountRepository
    ) {
        this.identityProvider = identityProvider;
        this.captchaService = captchaService;
        this.userAccountRepository = userAccountRepository;
    }

    public LoginResponse login(LoginRequest request) {
        captchaService.verifyAndConsume(request.captchaId(), request.captchaCode());
        PlatformIdentity identity = identityProvider.exchangeAuthorizationCode(request.code());
        long userId = userAccountRepository.findOrCreate(identity);
        StpUtil.login(userId);
        return new LoginResponse(userId, StpUtil.getTokenName(), StpUtil.getTokenValue());
    }

    public void logout() {
        StpUtil.checkLogin();
        StpUtil.logout();
    }

    public record LoginRequest(String code, String captchaId, String captchaCode) {
    }

    public record LoginResponse(long userId, String tokenName, String tokenValue) {
    }
}
