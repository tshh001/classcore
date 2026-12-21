package com.tshh.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysPermission;
import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysRolePermission;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.mapper.SysPermissionMapper;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysRolePermissionMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserAuthorizationServiceTest {

    @Test
    void resolvesRolesPermissionsAndMenusFromRbacRelations() {
        SysUserRoleMapper userRoleMapper = mock(SysUserRoleMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        SysRolePermissionMapper rolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysPermissionMapper permissionMapper = mock(SysPermissionMapper.class);
        UserAuthorizationService service = new UserAuthorizationService(
                userRoleMapper, roleMapper, rolePermissionMapper, permissionMapper);

        SysUserRole userRole = new SysUserRole();
        userRole.setUserId("user-id");
        userRole.setRoleId("admin-role");
        SysRole admin = new SysRole();
        admin.setId("admin-role");
        admin.setCode("admin");
        SysRolePermission rolePermission = new SysRolePermission();
        rolePermission.setRoleId("admin-role");
        rolePermission.setPermissionId("admin-menu");
        SysPermission permission = new SysPermission();
        permission.setId("admin-menu");
        permission.setCode("menu:admin");
        permission.setName("管理工作台");
        permission.setType("menu");
        permission.setPath("/pages/admin/index");

        when(userRoleMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(userRole));
        when(roleMapper.selectBatchIds(List.of("admin-role"))).thenReturn(List.of(admin));
        when(rolePermissionMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(rolePermission));
        when(permissionMapper.selectBatchIds(List.of("admin-menu"))).thenReturn(List.of(permission));
        when(userRoleMapper.hasApiAccess("user-id", "menu:admin")).thenReturn(true);

        assertEquals(List.of("admin"), service.rolesFor("user-id"));
        assertEquals(List.of("menu:admin"), service.permissionsFor("user-id"));
        org.junit.jupiter.api.Assertions.assertTrue(service.hasApiAccessFor("user-id", "menu:admin"));
        assertEquals(1, service.menusFor("user-id").size());
        assertEquals("/pages/admin/index", service.menusFor("user-id").get(0).path());
    }
}
