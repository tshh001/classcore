package com.tshh.auth.service;

import cn.dev33.satoken.stp.StpInterface;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysPermission;
import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysRolePermission;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.entity.dto.IdentityDtos.Menu;
import com.tshh.auth.mapper.SysPermissionMapper;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysRolePermissionMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserAuthorizationService implements StpInterface {

    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return permissionsFor(String.valueOf(loginId));
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return rolesFor(String.valueOf(loginId));
    }

    public List<String> rolesFor(String userId) {
        List<String> roleIds = userRoleMapper.selectList(new QueryWrapper<SysUserRole>()
                        .eq("user_id", userId))
                .stream()
                .map(SysUserRole::getRoleId)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        return roleMapper.selectBatchIds(roleIds).stream()
                .map(SysRole::getCode)
                .distinct()
                .toList();
    }

    public List<String> permissionsFor(String userId) {
        List<String> roleIds = userRoleMapper.selectList(new QueryWrapper<SysUserRole>()
                        .eq("user_id", userId))
                .stream()
                .map(SysUserRole::getRoleId)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        List<String> permissionIds = rolePermissionMapper.selectList(new QueryWrapper<SysRolePermission>()
                        .in("role_id", roleIds))
                .stream()
                .map(SysRolePermission::getPermissionId)
                .distinct()
                .toList();
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        return permissionMapper.selectBatchIds(permissionIds).stream()
                .map(SysPermission::getCode)
                .distinct()
                .toList();
    }

    public boolean hasApiAccessFor(String userId, String permissionCode) {
        return userRoleMapper.hasApiAccess(userId, permissionCode);
    }

    public List<Menu> menusFor(String userId) {
        List<String> roleIds = userRoleMapper.selectList(new QueryWrapper<SysUserRole>()
                        .eq("user_id", userId))
                .stream()
                .map(SysUserRole::getRoleId)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        List<String> permissionIds = rolePermissionMapper.selectList(new QueryWrapper<SysRolePermission>()
                        .in("role_id", roleIds))
                .stream()
                .map(SysRolePermission::getPermissionId)
                .distinct()
                .toList();
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        return permissionMapper.selectBatchIds(permissionIds).stream()
                .filter(permission -> "menu".equalsIgnoreCase(permission.getType()))
                .map(permission -> new Menu(
                        permission.getId(),
                        permission.getName(),
                        permission.getPath(),
                        permission.getParentId()
                ))
                .toList();
    }
}
