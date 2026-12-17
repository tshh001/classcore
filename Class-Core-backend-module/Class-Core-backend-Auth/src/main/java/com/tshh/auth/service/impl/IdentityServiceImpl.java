package com.tshh.auth.service.impl;

import com.tshh.auth.result.AuthResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.dto.IdentityDtos.*;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.ProfileCatalogMapper;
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
    private final ProfileCatalogMapper profileCatalogMapper;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final UserAuthorizationService authorizationService;

    @Override
    public SaResult login(LoginRequest request) {
        if (request == null || isBlank(request.account()) || isBlank(request.password())) {
            return AuthResponseCodes.error("账号、密码和验证码不能为空");
        }
        if (request.account().trim().length() > 100
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return AuthResponseCodes.error("账号或密码长度无效");
        }
        if (!userService.verifyCaptcha(request.captchaKey(), request.captchaCode())) {
            return AuthResponseCodes.error("验证码无效或已过期");
        }

        SysUser user = sysUserMapper.selectOne(
                new QueryWrapper<SysUser>().eq("account", request.account().trim())
        );
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            return AuthResponseCodes.error("账号或密码错误");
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
            return AuthResponseCodes.error("当前账号不存在或已失效");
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
                ? AuthResponseCodes.error("当前账号不存在或已失效")
                : SaResult.data(toUser(user));
    }

    @Override
    public SaResult updateProfile(SysUser request) {
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            return AuthResponseCodes.error("姓名不能为空");
        }
        if (request.getName().trim().length() > 100
                || exceedsLength(request.getDepartment(), 100)
                || exceedsLength(request.getTitle(), 100)
                || exceedsLength(request.getClassName(), 100)
                || exceedsLength(request.getContact(), 255)) {
            return AuthResponseCodes.error("个人资料字段超出长度限制");
        }
        SysUser user = currentUserRecord();
        if (user == null) {
            return AuthResponseCodes.error("当前账号不存在或已失效");
        }
        if (request.getDepartment() != null
                && !isCatalogValue("DEPARTMENT", request.getDepartment())) {
            return AuthResponseCodes.error("院系目录项无效或已停用");
        }
        if (request.getTitle() != null && !isCatalogValue("TITLE", request.getTitle())) {
            return AuthResponseCodes.error("职称目录项无效或已停用");
        }
        user.setName(request.getName().trim());
        if (request.getDepartment() != null) {
            user.setDepartment(blankToNull(request.getDepartment()));
        }
        if (request.getTitle() != null) {
            user.setTitle(blankToNull(request.getTitle()));
        }
        if (request.getClassName() != null) {
            user.setClassName(blankToNull(request.getClassName()));
        }
        if (request.getContact() != null) {
            user.setContact(request.getContact().trim());
        }
        if (sysUserMapper.updateById(user) != 1) {
            return AuthResponseCodes.error("个人资料更新失败");
        }
        return SaResult.data(toUser(user));
    }

    @Override
    public SaResult updatePassword(PasswordUpdate request) {
        if (request == null || isBlank(request.oldPassword()) || isBlank(request.newPassword())) {
            return AuthResponseCodes.error("新旧密码不能为空");
        }
        if (request.newPassword().length() < 8
                || request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            return AuthResponseCodes.error("新密码至少 8 个字符且不超过 72 字节");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            return AuthResponseCodes.error("新密码不能与旧密码相同");
        }
        SysUser user = currentUserRecord();
        if (user == null || !passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            return AuthResponseCodes.error("旧密码错误");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        if (sysUserMapper.updateById(user) != 1) {
            return AuthResponseCodes.error("密码更新失败");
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

    private boolean isCatalogValue(String kind, String value) {
        String normalized = blankToNull(value);
        return normalized == null || profileCatalogMapper.countEnabledItem(kind, normalized) == 1;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
