package com.tshh.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.result.ResponseCodes;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.dto.IdentityDtos.*;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.auth.service.UserService;
import com.tshh.auth.service.IdentityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class IdentityServiceImpl implements IdentityService {
    private final SysUserMapper sysUserMapper;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final UserAuthorizationService authorizationService;

    @Override
    public SaResult login(LoginRequest request) {
        if (request == null || isBlank(request.account()) || isBlank(request.password())) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "账号、密码和验证码不能为空");
        }
        if (request.account().trim().length() > 100
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "账号或密码长度无效");
        }
        if (!userService.verifyCaptcha(request.captchaKey(), request.captchaCode())) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "验证码无效或已过期");
        }

        SysUser user = sysUserMapper.selectOne(
                new QueryWrapper<SysUser>().eq("account", request.account().trim())
        );
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "账号或密码错误");
        }

        List<String> permissions = authorizationService.permissionsFor(user.getId());
        User userInfo = toUser(user);
        StpUtil.login(user.getId());
        return SaResult.data(new LoginResult(
                StpUtil.getTokenName(),
                StpUtil.getTokenValue(),
                userInfo,
                permissions
        ));
    }

    @Override
    public SaResult logout() {
        StpUtil.logout();
        return SaResult.ok();
    }

    @Override
    public SaResult currentUser() {
        SysUser user = currentUserRecord();
        if (user == null) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "当前账号不存在或已失效");
        }
        String userId = user.getId();
        return SaResult.data(new CurrentUser(
                toUser(user),
                authorizationService.permissionsFor(userId),
                authorizationService.menusFor(userId)
        ));
    }

    @Override
    public SaResult profile() {
        SysUser user = currentUserRecord();
        return user == null
                ? ResponseCodes.error(ResponseCodes.Module.AUTH, "当前账号不存在或已失效")
                : SaResult.data(toUser(user));
    }

    @Override
    public SaResult updateProfile(ProfileUpdate request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "姓名不能为空");
        }
        if (request.name().trim().length() > 100
                || exceedsLength(request.department(), 100)
                || exceedsLength(request.title(), 100)
                || exceedsLength(request.className(), 100)
                || exceedsLength(request.contact(), 255)) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "个人资料字段超出长度限制");
        }
        SysUser user = currentUserRecord();
        if (user == null) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "当前账号不存在或已失效");
        }
        user.setName(request.name().trim());
        if (request.department() != null) {
            user.setDepartment(request.department().trim());
        }
        if (request.title() != null) {
            user.setTitle(request.title().trim());
        }
        if (request.className() != null) {
            user.setClassName(request.className().trim());
        }
        if (request.contact() != null) {
            user.setContact(request.contact().trim());
        }
        if (sysUserMapper.updateById(user) != 1) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "个人资料更新失败");
        }
        return SaResult.data(toUser(user));
    }

    @Override
    public SaResult updatePassword(PasswordUpdate request) {
        if (request == null || isBlank(request.oldPassword()) || isBlank(request.newPassword())) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "新旧密码不能为空");
        }
        if (request.newPassword().length() < 8
                || request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "新密码至少 8 个字符且不超过 72 字节");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "新密码不能与旧密码相同");
        }
        SysUser user = currentUserRecord();
        if (user == null || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "旧密码错误");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        if (sysUserMapper.updateById(user) != 1) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "密码更新失败");
        }
        StpUtil.logout();
        return SaResult.ok();
    }

    private SysUser currentUserRecord() {
        return sysUserMapper.selectById(StpUtil.getLoginIdAsString());
    }

    private User toUser(SysUser user) {
        return new User(
                user.getId(),
                user.getAccount(),
                user.getName(),
                authorizationService.rolesFor(user.getId()),
                user.getStatus(),
                user.getDepartment(),
                user.getTitle(),
                user.getClassName(),
                user.getContact()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean exceedsLength(String value, int maximum) {
        return value != null && value.trim().length() > maximum;
    }
}
