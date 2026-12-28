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
import com.tshh.auth.service.ProfileEditPolicy;
import com.tshh.classCore.common.event.SystemAuditEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class IdentityServiceImpl implements IdentityService {
    private final SysUserMapper sysUserMapper;
    private final ProfileCatalogMapper profileCatalogMapper;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final UserAuthorizationService authorizationService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public SaResult login(LoginRequest request) {
        if (request == null || isBlank(request.account()) || isBlank(request.password())) {
            return loginFailure(null, "账号、密码和验证码不能为空");
        }
        if (request.account().trim().length() > 100
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return loginFailure(null, "账号或密码长度无效");
        }
        if (!userService.verifyCaptcha(request.captchaKey(), request.captchaCode())) {
            return loginFailure(null, "验证码无效或已过期");
        }

        SysUser user = sysUserMapper.selectOne(
                new QueryWrapper<SysUser>().eq("account", request.account().trim())
        );
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            return loginFailure(user == null ? null : user.getId(), "账号或密码错误");
        }

        List<String> permissions = authorizationService.permissionsFor(user.getId());
        User userInfo = toUser(user);
        StpUtil.login(user.getId());
        eventPublisher.publishEvent(new SystemAuditEvent(user.getId(), "AUTH_LOGIN_SUCCESS",
                "AUTHENTICATION", null, "SUCCESS"));
        return SaResult.data(new LoginResult(
                StpUtil.getTokenName(),
                StpUtil.getTokenValue(),
                userInfo,
                permissions
        ));
    }

    @Override
    public SaResult logout() {
        String userId = StpUtil.getLoginIdAsString();
        StpUtil.logout();
        eventPublisher.publishEvent(new SystemAuditEvent(userId, "AUTH_LOGOUT",
                "AUTHENTICATION", null, "SUCCESS"));
        return SaResult.ok();
    }

    private SaResult loginFailure(String userId, String message) {
        eventPublisher.publishEvent(new SystemAuditEvent(userId, "AUTH_LOGIN_FAILURE",
                "AUTHENTICATION", null, "FAILURE"));
        return AuthResponseCodes.error(message);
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
    @Transactional
    public SaResult updateProfile(SysUser request) {
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            return AuthResponseCodes.error("姓名不能为空");
        }
        if (request.getName().trim().length() > 100
                || exceedsLength(request.getDepartment(), 100)
                || exceedsLength(request.getTitle(), 100)
                || exceedsLength(request.getClassNumber(), 20)
                || exceedsLength(request.getContact(), 255)) {
            return AuthResponseCodes.error("个人资料字段超出长度限制");
        }
        SysUser user = currentUserRecordForUpdate();
        if (user == null) {
            return AuthResponseCodes.error("当前账号不存在或已失效");
        }
        if (request.getTitle() != null && !isCatalogValue("TITLE", request.getTitle())) {
            return AuthResponseCodes.error("职称目录项无效或已停用");
        }
        String departmentId = user.getDepartmentId();
        if (request.getDepartmentId() != null) {
            departmentId = blankToNull(request.getDepartmentId());
        } else if (request.getDepartment() != null) {
            String legacyDepartment = blankToNull(request.getDepartment());
            departmentId = legacyDepartment == null ? null
                    : profileCatalogMapper.findEnabledDepartmentId(legacyDepartment);
            if (legacyDepartment != null && departmentId == null) {
                return AuthResponseCodes.error("学院目录项无效或已停用");
            }
        }
        String department = departmentId == null ? null
                : profileCatalogMapper.findEnabledDepartmentName(departmentId);
        if (departmentId != null && department == null) {
            return AuthResponseCodes.error("学院目录项无效或已停用");
        }

        String majorId = request.getMajorId() == null
                ? user.getMajorId() : blankToNull(request.getMajorId());
        String majorName = null;
        String classId = null;
        String classNumber = null;
        if (majorId != null) {
            if (departmentId == null) return AuthResponseCodes.error("选择专业前请先选择学院");
            majorName = profileCatalogMapper.findEnabledMajorName(majorId, departmentId);
            if (majorName == null) return AuthResponseCodes.error("专业不属于所选学院或已停用");
            if (!authorizationService.rolesFor(user.getId()).contains("student")) {
                return AuthResponseCodes.error("只有学生账号可以设置专业和班级");
            }
            if (request.getClassId() != null) {
                classId = blankToNull(request.getClassId());
                if (classId != null) {
                    classNumber = Objects.equals(classId, user.getClassId())
                            && Objects.equals(majorId, user.getMajorId())
                            ? profileCatalogMapper.findClassNumber(classId, majorId)
                            : profileCatalogMapper.findEnabledClassNumber(classId, majorId);
                    if (classNumber == null) return AuthResponseCodes.error("所选班级不属于该专业或已停用");
                }
            } else if (request.getClassNumber() != null) {
                String requestedClassNumber = blankToNull(request.getClassNumber());
                if (requestedClassNumber != null && !requestedClassNumber.matches("\\d{1,20}")) {
                    return AuthResponseCodes.error("班级序号只能由 1 到 20 位数字组成");
                }
                classNumber = requestedClassNumber;
                classId = classNumber == null ? null
                        : profileCatalogMapper.findEnabledClassId(majorId, classNumber);
                if (classNumber != null && classId == null) {
                    return AuthResponseCodes.error("班级序号不属于该专业或已停用");
                }
            } else if (Objects.equals(majorId, user.getMajorId())) {
                classId = user.getClassId();
                classNumber = classId == null ? null
                        : profileCatalogMapper.findClassNumber(classId, majorId);
                if (classId != null && classNumber == null) {
                    return AuthResponseCodes.error("当前班级与专业关联无效，请重新选择班级");
                }
            }
        } else if ((request.getClassId() != null && !request.getClassId().isBlank())
                || (request.getClassNumber() != null && !request.getClassNumber().isBlank())) {
            return AuthResponseCodes.error("请先选择专业再选择班级");
        } else if (user.getMajorId() != null && !authorizationService.rolesFor(user.getId()).contains("student")) {
            return AuthResponseCodes.error("只有学生账号可以设置专业和班级");
        }

        String name = request.getName().trim();
        String title = request.getTitle() == null ? user.getTitle() : blankToNull(request.getTitle());
        String contact = request.getContact() == null ? user.getContact() : request.getContact().trim();
        String updatedDepartment = request.getDepartmentId() != null || request.getDepartment() != null
                ? department : user.getDepartment();
        String updatedDepartmentId = request.getDepartmentId() != null || request.getDepartment() != null
                ? departmentId : user.getDepartmentId();
        String className = majorName == null ? null
                : classNumber == null ? majorName : majorName + " " + classNumber + "班";
        boolean classFieldsProvided = request.getMajorId() != null
                || request.getClassId() != null
                || request.getClassNumber() != null;
        boolean profileChanged = !Objects.equals(user.getName(), name)
                || !Objects.equals(user.getTitle(), title)
                || !Objects.equals(user.getContact(), contact)
                || !Objects.equals(user.getDepartment(), updatedDepartment)
                || !Objects.equals(user.getDepartmentId(), updatedDepartmentId)
                || (classFieldsProvided
                && (!Objects.equals(user.getMajorId(), majorId)
                || !Objects.equals(user.getClassId(), classId)
                || !Objects.equals(user.getClassNumber(), classNumber)
                || !Objects.equals(user.getClassName(), className)));
        LocalDateTime now = LocalDateTime.now();
        if (profileChanged && !ProfileEditPolicy.canEdit(user, now)) {
            String availableAt = ProfileEditPolicy.availableAt(user)
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            return AuthResponseCodes.error("个人资料一年内只能修改一次，下次可修改时间：" + availableAt);
        }

        if (!profileChanged && user.getProfileCompletedAt() != null) {
            return SaResult.data(toUser(user));
        }

        ProfileEditPolicy.recordSave(user, now, profileChanged);
        user.setName(name);
        if (request.getDepartmentId() != null || request.getDepartment() != null) {
            user.setDepartment(department);
            user.setDepartmentId(departmentId);
        }
        if (request.getTitle() != null) {
            user.setTitle(title);
        }
        if (classFieldsProvided) {
            user.setMajorId(majorId);
            user.setClassId(classId);
            user.setClassNumber(classNumber);
            user.setClassName(className);
        }
        if (request.getContact() != null) {
            user.setContact(contact);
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
        StpUtil.kickout(user.getId());
        return SaResult.ok();
    }

    private SysUser currentUserRecord() {
        return sysUserMapper.selectById(StpUtil.getLoginIdAsString());
    }

    private SysUser currentUserRecordForUpdate() {
        return sysUserMapper.selectOne(new QueryWrapper<SysUser>()
                .eq("id", StpUtil.getLoginIdAsString())
                .last("FOR UPDATE"));
    }

    private User toUser(SysUser user) {
        String major = user.getMajorId() == null ? null : profileCatalogMapper.findMajorName(user.getMajorId());
        String classNumber = user.getClassId() == null ? user.getClassNumber()
                : profileCatalogMapper.findClassNumber(user.getClassId(), user.getMajorId());
        String className = major == null ? user.getClassName()
                : classNumber == null ? major : major + " " + classNumber + "班";
        return new User(
                user.getId(),
                user.getAccount(),
                user.getName(),
                authorizationService.rolesFor(user.getId()),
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
