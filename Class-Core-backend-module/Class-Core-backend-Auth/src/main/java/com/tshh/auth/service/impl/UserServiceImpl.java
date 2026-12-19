package com.tshh.auth.service.impl;

import com.tshh.auth.result.AuthResponseCodes;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.auth.mapper.ProfileCatalogMapper;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.entity.dto.AdminBootstrapRequest;
import com.tshh.auth.entity.vo.CaptchaVO;
import com.tshh.auth.service.CaptchaService;
import com.tshh.auth.service.UserService;
import com.tshh.classCore.common.exception.BusinessException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String STUDENT_ROLE_CODE = "student";
    private static final Set<String> SELF_REGISTRATION_ROLE_CODES = Set.of("student", "teacher");

    private final CaptchaService captchaService;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final ProfileCatalogMapper profileCatalogMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${classcore.bootstrap.admin-token:}")
    private String adminBootstrapToken;

    @Override
    public CaptchaVO getCaptcha(String ip) {
        return captchaService.issue();
    }

    @Override
    public boolean verifyCaptcha(String captchaKey, String captchaCode) {
        return captchaService.verifyAndConsume(captchaKey, captchaCode);
    }

    @Override
    @Transactional
    public void registerUser(UserDto userDto) {
        if (userDto == null || isBlank(userDto.account()) || isBlank(userDto.password())) {
            throw authError("账号和密码不能为空");
        }
        String account = userDto.account().trim();
        if (account.length() > 100) {
            throw authError("账号长度不能超过 100 个字符");
        }
        if (userDto.password().length() < 8
                || userDto.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw authError("密码至少 8 个字符且不超过 72 字节");
        }
        String roleCode = registrationRoleCode(userDto.roleCode());
        String departmentId = normalizeDepartmentId(userDto.departmentId(), userDto.department());
        String department = departmentId == null ? null : profileCatalogMapper.findDepartmentName(departmentId);
        String title = "teacher".equals(roleCode)
                ? catalogValue("TITLE", userDto.title(), "职称")
                : null;
        if ("student".equals(roleCode) && !isBlank(userDto.title())) {
            throw authError("学生账号不能设置教师职称");
        }
        String majorId = null;
        String classId = null;
        String classNumber = null;
        String className = null;
        if ("student".equals(roleCode)) {
            majorId = optionalText(userDto.majorId(), "专业");
            String requestedClassId = optionalText(userDto.classId(), "班级");
            String requestedClassNumber = normalizeClassNumber(userDto.classNumber());
            if (majorId != null) {
                if (departmentId == null) throw authError("选择专业前请先选择学院");
                className = profileCatalogMapper.findEnabledMajorName(majorId, departmentId);
                if (className == null) throw authError("专业不属于所选学院或已停用");
                if (requestedClassId != null) {
                    classNumber = profileCatalogMapper.findEnabledClassNumber(requestedClassId, majorId);
                    if (classNumber == null) throw authError("所选班级不属于该专业或已停用");
                    if (requestedClassNumber != null && !requestedClassNumber.equals(classNumber)) {
                        throw authError("班级序号与所选班级不一致");
                    }
                    classId = requestedClassId;
                } else if (requestedClassNumber != null) {
                    classId = profileCatalogMapper.findEnabledClassId(majorId, requestedClassNumber);
                    if (classId == null) throw authError("班级序号不属于该专业或已停用");
                    classNumber = requestedClassNumber;
                }
                className = formatClassName(className, classNumber);
            } else if (requestedClassId != null || requestedClassNumber != null) {
                throw authError("请先选择专业再选择班级");
            } else if (!isBlank(userDto.className())) {
                throw authError("请通过专业和班级选择设置班级");
            }
        } else if (!isBlank(userDto.majorId()) || !isBlank(userDto.classId()) || !isBlank(userDto.classNumber())
                || !isBlank(userDto.className())) {
            throw authError("教师账号不能设置学生专业或班级");
        }
        if (!captchaService.verifyAndConsume(userDto.captchaKey(), userDto.captchaCode())) {
            throw authError("验证码无效或已过期");
        }

        Long existingUsers = sysUserMapper.selectCount(
                new QueryWrapper<SysUser>().eq("account", account)
        );
        if (existingUsers != null && existingUsers > 0) {
            throw authError("账号已存在");
        }

        SysRole role = sysRoleMapper.selectOne(
                new QueryWrapper<SysRole>().eq("code", roleCode)
        );
        if (role == null) {
            throw authError("系统未配置所选注册角色，无法完成注册");
        }

        createUser(account, userDto.password(), role, department, departmentId, majorId,
                classId, classNumber, title, className);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void bootstrapAdmin(AdminBootstrapRequest request, String token) {
        if (adminBootstrapToken == null || adminBootstrapToken.length() < 32
                || token == null || !MessageDigest.isEqual(
                adminBootstrapToken.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8))) {
            throw authError("管理员引导不可用");
        }
        if (request == null || isBlank(request.account()) || isBlank(request.password())) {
            throw authError("账号和密码不能为空");
        }
        String account = request.account().trim();
        if (account.length() > 100) {
            throw authError("账号长度不能超过 100 个字符");
        }
        if (request.password().length() < 8
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw authError("密码至少 8 个字符且不超过 72 字节");
        }
        Long existingUsers = sysUserMapper.selectCount(null);
        if (existingUsers == null || existingUsers != 0) {
            throw authError("管理员引导不可用");
        }
        SysRole role = sysRoleMapper.selectOne(
                new QueryWrapper<SysRole>().eq("code", "admin")
        );
        if (role == null) {
            throw authError("系统未配置管理员角色，无法完成引导");
        }
        createUser(account, request.password(), role, null, null, null,
                null, null, null, null);
    }

    private void createUser(String account, String password, SysRole role,
                            String department, String departmentId, String majorId,
                            String classId, String classNumber, String title, String className) {
        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setId(UUID.randomUUID().toString());
        user.setAccount(account);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setName(account);
        user.setStatus(1);
        user.setDepartment(department);
        user.setDepartmentId(departmentId);
        user.setMajorId(majorId);
        user.setClassId(classId);
        user.setClassNumber(classNumber);
        user.setTitle(title);
        user.setClassName(className);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        try {
            if (sysUserMapper.insert(user) != 1) {
                throw new IllegalStateException("Failed to create user account");
            }
        } catch (DuplicateKeyException exception) {
            throw authError("账号已存在");
        }

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        if (sysUserRoleMapper.insert(userRole) != 1) {
            throw new IllegalStateException("Failed to assign role to new user");
        }
    }

    private String registrationRoleCode(String requestedRoleCode) {
        String roleCode = isBlank(requestedRoleCode)
                ? STUDENT_ROLE_CODE
                : requestedRoleCode.trim().toLowerCase(Locale.ROOT);
        if (!SELF_REGISTRATION_ROLE_CODES.contains(roleCode)) {
            throw authError("自助注册仅支持学生或教师角色");
        }
        return roleCode;
    }

    private String catalogValue(String kind, String value, String label) {
        String normalized = optionalText(value, label);
        if (normalized != null && profileCatalogMapper.countEnabledItem(kind, normalized) != 1) {
            throw authError(label + "目录项无效或已停用");
        }
        return normalized;
    }

    private String normalizeDepartmentId(String id, String legacyName) {
        if (!isBlank(id)) {
            String normalized = id.trim();
            if (profileCatalogMapper.findEnabledDepartmentName(normalized) == null) {
                throw authError("学院目录项无效或已停用");
            }
            return normalized;
        }
        String name = optionalText(legacyName, "学院");
        if (name == null) return null;
        String resolved = profileCatalogMapper.findEnabledDepartmentId(name);
        if (resolved == null) throw authError("学院目录项无效或已停用");
        return resolved;
    }

    private String normalizeClassNumber(String value) {
        String normalized = optionalText(value, "班级序号");
        if (normalized != null && !normalized.matches("\\d{1,20}")) {
            throw authError("班级序号只能由 1 到 20 位数字组成");
        }
        return normalized;
    }

    private String formatClassName(String major, String classNumber) {
        return classNumber == null ? major : major + " " + classNumber + "班";
    }

    private String optionalText(String value, String label) {
        if (isBlank(value)) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > 100) {
            throw authError(label + "长度不能超过 100 个字符");
        }
        return normalized;
    }

    private BusinessException authError(String message) {
        return new BusinessException(AuthResponseCodes.BUSINESS_ERROR, message);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
