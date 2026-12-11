package com.tshh.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.result.ResponseCodes;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysPermission;
import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysRolePermission;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.entity.dto.RoleDtos.Permission;
import com.tshh.auth.entity.dto.RoleDtos.PermissionIds;
import com.tshh.auth.entity.dto.RoleDtos.Role;
import com.tshh.auth.entity.dto.RoleDtos.RoleIds;
import com.tshh.auth.mapper.SysPermissionMapper;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysRolePermissionMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.auth.service.RoleService;
import com.tshh.auth.service.UserAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final UserAuthorizationService authorizationService;

    @Override
    public SaResult roles() {
        if (!isAdministrator()) {
            return forbidden();
        }
        List<Role> roles = roleMapper.selectList(new QueryWrapper<SysRole>().orderByAsc("code"))
                .stream()
                .map(role -> new Role(role.getId(), role.getCode(), role.getName()))
                .toList();
        return SaResult.data(roles);
    }

    @Override
    public SaResult permissions() {
        if (!isAdministrator()) {
            return forbidden();
        }
        List<Permission> permissions = permissionMapper
                .selectList(new QueryWrapper<SysPermission>().orderByAsc("parent_id", "id"))
                .stream()
                .map(this::toPermission)
                .toList();
        return SaResult.data(permissions);
    }

    @Override
    public SaResult rolePermissions(String roleId) {
        if (!isAdministrator()) {
            return forbidden();
        }
        if (isBlank(roleId) || roleMapper.selectById(roleId) == null) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "角色不存在");
        }
        List<String> permissionIds = rolePermissionMapper.selectList(
                        new QueryWrapper<SysRolePermission>().eq("role_id", roleId))
                .stream()
                .map(SysRolePermission::getPermissionId)
                .distinct()
                .toList();
        if (permissionIds.isEmpty()) {
            return SaResult.data(List.of());
        }
        return SaResult.data(permissionMapper.selectBatchIds(permissionIds).stream()
                .map(this::toPermission)
                .toList());
    }

    @Override
    @Transactional
    public SaResult updateRolePermissions(String roleId, PermissionIds request) {
        if (!isAdministrator()) {
            return forbidden();
        }
        if (isBlank(roleId) || roleMapper.selectById(roleId) == null) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "角色不存在");
        }
        if (request == null || request.permissionIds() == null
                || request.permissionIds().stream().anyMatch(this::isBlank)) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "权限列表无效");
        }
        List<String> permissionIds = request.permissionIds().stream().distinct().toList();
        if (!permissionIds.isEmpty()
                && permissionMapper.selectBatchIds(permissionIds).size() != permissionIds.size()) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "权限列表包含不存在的权限");
        }

        rolePermissionMapper.delete(new QueryWrapper<SysRolePermission>().eq("role_id", roleId));
        for (String permissionId : permissionIds) {
            SysRolePermission relation = new SysRolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionId);
            if (rolePermissionMapper.insert(relation) != 1) {
                throw new IllegalStateException("Failed to update role permissions");
            }
        }
        return SaResult.ok();
    }

    @Override
    @Transactional
    public SaResult updateUserRoles(String userId, RoleIds request) {
        if (!isAdministrator()) {
            return forbidden();
        }
        if (isBlank(userId) || userMapper.selectById(userId) == null) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "用户不存在");
        }
        if (request == null || request.roleIds() == null
                || request.roleIds().stream().anyMatch(this::isBlank)) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "角色列表无效");
        }
        List<String> roleIds = request.roleIds().stream().distinct().toList();
        List<SysRole> roles = roleIds.isEmpty() ? List.of() : roleMapper.selectBatchIds(roleIds);
        if (roles.size() != roleIds.size()) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "角色列表包含不存在的角色");
        }
        if (userId.equals(StpUtil.getLoginIdAsString())
                && authorizationService.rolesFor(userId).contains("admin")
                && roles.stream().noneMatch(role -> "admin".equals(role.getCode()))) {
            return ResponseCodes.error(ResponseCodes.Module.AUTH, "不能移除当前管理员自己的管理员角色");
        }

        userRoleMapper.delete(new QueryWrapper<SysUserRole>().eq("user_id", userId));
        for (String roleId : roleIds) {
            SysUserRole relation = new SysUserRole();
            relation.setUserId(userId);
            relation.setRoleId(roleId);
            if (userRoleMapper.insert(relation) != 1) {
                throw new IllegalStateException("Failed to update user roles");
            }
        }
        return SaResult.ok();
    }

    private boolean isAdministrator() {
        return StpUtil.hasRole("admin");
    }

    private SaResult forbidden() {
        return ResponseCodes.error(ResponseCodes.Module.AUTH, "无管理员权限");
    }

    private Permission toPermission(SysPermission permission) {
        return new Permission(
                permission.getId(),
                permission.getCode(),
                permission.getName(),
                permission.getType(),
                permission.getParentId()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
