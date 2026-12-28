package com.tshh.auth.service;

import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.SysUserIdentity;
import com.tshh.auth.entity.dto.IdentityDtos.LoginResult;
import com.tshh.auth.entity.dto.IdentityDtos.User;
import com.tshh.auth.entity.dto.WechatDtos.BindRequest;
import com.tshh.auth.entity.dto.WechatDtos.LoginRequest;
import com.tshh.auth.mapper.SysUserIdentityMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.ProfileCatalogMapper;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.auth.wechat.WechatAuthenticationException;
import com.tshh.auth.wechat.WechatMiniProgramIdentityProvider;
import cn.dev33.satoken.stp.StpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WechatIdentityService {

    private static final String PLATFORM = "WECHAT_MINI_PROGRAM";

    private final CaptchaService captchaService;
    private final SysUserIdentityMapper identityMapper;
    private final SysUserMapper userMapper;
    private final ProfileCatalogMapper profileCatalogMapper;
    private final WechatMiniProgramIdentityProvider identityProvider;
    private final UserAuthorizationService authorizationService;

    public SaResult login(LoginRequest request) {
        if (request == null || isBlank(request.code())) {
            return SaResult.error("微信授权码不能为空");
        }
        if (!captchaService.verifyAndConsume(request.captchaKey(), request.captchaCode())) {
            return SaResult.error("验证码无效或已过期");
        }

        WechatMiniProgramIdentityProvider.PlatformIdentity platformIdentity;
        try {
            platformIdentity = identityProvider.exchangeAuthorizationCode(request.code());
        } catch (WechatAuthenticationException exception) {
            return SaResult.error(exception.getMessage());
        }

        SysUserIdentity identity = findIdentity(platformIdentity.subject());
        if (identity == null) {
            return SaResult.error("微信尚未绑定账号，请先使用账号登录后绑定");
        }
        SysUser user = userMapper.selectById(identity.getUserId());
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            return SaResult.error("账号不可用");
        }

        List<String> roles = authorizationService.rolesFor(user.getId());
        List<String> permissions = authorizationService.permissionsFor(user.getId());
        String major = user.getMajorId() == null ? null : profileCatalogMapper.findMajorName(user.getMajorId());
        String classNumber = user.getClassId() == null ? user.getClassNumber()
                : profileCatalogMapper.findClassNumber(user.getClassId(), user.getMajorId());
        String className = major == null ? user.getClassName()
                : classNumber == null ? major : major + " " + classNumber + "班";
        StpUtil.login(user.getId());
        User userInfo = new User(
                user.getId(),
                user.getAccount(),
                user.getName(),
                roles,
                user.getStatus(),
                user.getDepartmentId() == null ? user.getDepartment()
                        : profileCatalogMapper.findDepartmentName(user.getDepartmentId()),
                user.getDepartmentId(),
                user.getMajorId(),
                user.getClassId(),
                major,
                classNumber,
                user.getTitle(),
                className,
                user.getContact(),
                ProfileEditPolicy.canEdit(user, LocalDateTime.now()),
                ProfileEditPolicy.availableAt(user)
        );
        return SaResult.data(new LoginResult(
                StpUtil.getTokenName(),
                StpUtil.getTokenValue(),
                userInfo,
                permissions
        ));
    }

    public SaResult bind(BindRequest request) {
        if (request == null || isBlank(request.code())) {
            return SaResult.error("微信授权码不能为空");
        }
        String userId = StpUtil.getLoginIdAsString();
        WechatMiniProgramIdentityProvider.PlatformIdentity platformIdentity;
        try {
            platformIdentity = identityProvider.exchangeAuthorizationCode(request.code());
        } catch (WechatAuthenticationException exception) {
            return SaResult.error(exception.getMessage());
        }

        SysUserIdentity existing = findIdentity(platformIdentity.subject());
        if (existing != null) {
            return userId.equals(existing.getUserId())
                    ? SaResult.ok()
                    : SaResult.error("该微信账号已绑定其他用户");
        }

        SysUserIdentity identity = new SysUserIdentity();
        identity.setId(UUID.randomUUID().toString());
        identity.setUserId(userId);
        identity.setPlatform(PLATFORM);
        identity.setPlatformSubject(platformIdentity.subject());
        identity.setUnionId(platformIdentity.unionId());
        identity.setCreatedAt(LocalDateTime.now());
        try {
            identityMapper.insert(identity);
        } catch (DuplicateKeyException exception) {
            return SaResult.error("该微信账号或当前用户已绑定其他身份");
        }
        return SaResult.ok();
    }

    private SysUserIdentity findIdentity(String subject) {
        return identityMapper.selectOne(new QueryWrapper<SysUserIdentity>()
                .eq("platform", PLATFORM)
                .eq("platform_subject", subject));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
