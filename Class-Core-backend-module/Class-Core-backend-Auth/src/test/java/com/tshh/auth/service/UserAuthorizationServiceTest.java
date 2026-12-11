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
    void resolvesRolesPermissionsAndMenuItemsFromAssignments() {
        SysUserRoleMapper userRoleMapper = mock(SysUserRoleMapper.class);
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        SysRolePermissionMapper rolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysPermissionMapper permissionMapper = mock(SysPermissionMapper.class);

        SysUserRole assignment = new SysUserRole();
        assignment.setUserId("user-1");
        assignment.setRoleId("role-1");
        when(userRoleMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(assignment));

        SysRole role = new SysRole();
        role.setId("role-1");
        role.setCode("student");
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role));

        SysRolePermission rolePermission = new SysRolePermission();
        rolePermission.setRoleId("role-1");
        rolePermission.setPermissionId("permission-1");
        SysRolePermission actionPermission = new SysRolePermission();
        actionPermission.setRoleId("role-1");
        actionPermission.setPermissionId("permission-2");
        when(rolePermissionMapper.selectList(any(QueryWrapper.class)))
                .thenReturn(List.of(rolePermission, actionPermission));

        SysPermission menu = new SysPermission();
        menu.setId("permission-1");
        menu.setCode("course:view");
        menu.setName("Courses");
        menu.setType("MENU");
        menu.setPath("/courses");
        SysPermission action = new SysPermission();
        action.setId("permission-2");
        action.setCode("course:join");
        action.setType("ACTION");
        when(permissionMapper.selectBatchIds(any())).thenReturn(List.of(menu, action));

        UserAuthorizationService service = new UserAuthorizationService(
                userRoleMapper,
                roleMapper,
                rolePermissionMapper,
                permissionMapper
        );

        assertEquals(List.of("student"), service.rolesFor("user-1"));
        assertEquals(List.of("course:view", "course:join"), service.permissionsFor("user-1"));
        assertEquals(List.of("/courses"), service.menusFor("user-1").stream().map(menuItem -> menuItem.path()).toList());
    }
}
