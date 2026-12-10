package com.tshh.auth.controller;


import org.springframework.http.MediaType;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.util.IpUtil;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    private  final UserService userService;

    @GetMapping("/captcha")
    public SaResult getCaptcha(HttpServletRequest request) {
        String ip = IpUtil.getRealIp(request);
        return SaResult.data(userService.getCaptcha(ip));
    }

    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult registerUser(@RequestBody UserDto userDto) {
        userService.registerUser(userDto);
        return SaResult.ok();
    }

}
