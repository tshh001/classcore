package com.tshh.auth.controller;


import org.springframework.http.MediaType;
import cn.dev33.satoken.util.SaResult;
import com.tshh.auth.result.AuthResponseCodes;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.entity.dto.AdminBootstrapRequest;
import com.tshh.auth.service.AuthRateLimitService;
import com.tshh.auth.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    private  final UserService userService;
    private final AuthRateLimitService rateLimitService;

    @GetMapping("/captcha")
    public SaResult getCaptcha(HttpServletRequest request) {
        if (!rateLimitService.allow("captcha", request.getRemoteAddr(), 60, Duration.ofMinutes(10))) {
            return AuthResponseCodes.error("验证码请求过于频繁，请稍后重试");
        }
        return SaResult.data(userService.getCaptcha(request.getRemoteAddr()));
    }

    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult registerUser(@RequestBody UserDto userDto, HttpServletRequest request) {
        if (!rateLimitService.allow("register", request.getRemoteAddr(), 5, Duration.ofHours(1))) {
            return AuthResponseCodes.error("注册请求过于频繁，请稍后重试");
        }
        userService.registerUser(userDto);
        return SaResult.ok();
    }

    @PostMapping(value = "/bootstrap-admin", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult bootstrapAdmin(
            @RequestBody AdminBootstrapRequest request,
            @RequestHeader(value = "X-ClassCore-Bootstrap-Token", required = false) String token,
            HttpServletRequest servletRequest) {
        if (!rateLimitService.allow("bootstrap-admin", servletRequest.getRemoteAddr(), 5, Duration.ofHours(1))) {
            return AuthResponseCodes.error("管理员引导请求过于频繁，请稍后重试");
        }
        userService.bootstrapAdmin(request, token);
        return SaResult.ok();
    }

}
