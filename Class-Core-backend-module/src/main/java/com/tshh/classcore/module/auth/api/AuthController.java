package com.tshh.classcore.module.auth.api;

import com.tshh.classcore.module.auth.service.AuthService;
import com.tshh.classcore.module.captcha.service.CaptchaService;
import com.tshh.classCore.common.result.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;

    public AuthController(AuthService authService, CaptchaService captchaService) {
        this.authService = authService;
        this.captchaService = captchaService;
    }

    @PostMapping("/captcha")
    public Result<CaptchaService.CaptchaChallenge> captcha() {
        return Result.success(captchaService.issue());
    }

    @PostMapping("/wechat/login")
    public Result<AuthService.LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(
                new AuthService.LoginRequest(request.code(), request.captchaId(), request.captchaCode())
        ));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

    public record LoginRequest(
            @NotBlank String code,
            @NotBlank String captchaId,
            @NotBlank String captchaCode
    ) {
    }
}
