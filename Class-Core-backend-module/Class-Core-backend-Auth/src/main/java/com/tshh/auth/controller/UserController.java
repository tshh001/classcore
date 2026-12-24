package com.tshh.auth.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import cn.dev33.satoken.util.SaResult;
import com.tshh.auth.result.AuthResponseCodes;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.service.AuthRateLimitService;
import com.tshh.auth.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;

@Tag(name = "注册与验证码", description = "验证码获取与自助注册")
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

}
