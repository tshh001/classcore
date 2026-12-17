package com.tshh.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.dto.RoleDtos.RoleIds;
import com.tshh.auth.mapper.SysPermissionMapper;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysRolePermissionMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.auth.service.UserAuthorizationService;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoleServiceImplTest {
    @Test
    void refusesToRemoveEveryRoleFromAUser() {
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        SysPermissionMapper permissionMapper = mock(SysPermissionMapper.class);
        SysRolePermissionMapper rolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysUserMapper userMapper = mock(SysUserMapper.class);
        SysUserRoleMapper userRoleMapper = mock(SysUserRoleMapper.class);
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        when(userMapper.selectById("user-id")).thenReturn(new SysUser());

        RoleServiceImpl service = new RoleServiceImpl(
                roleMapper, permissionMapper, rolePermissionMapper, userMapper, userRoleMapper,
                authorizationService);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);

            assertNotNull(service.updateUserRoles("user-id", new RoleIds(List.of())));

            verify(userMapper).selectById("user-id");
            verify(userRoleMapper, never()).delete(any());
        }
    }
}
