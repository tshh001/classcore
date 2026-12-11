package com.tshh.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.auth.mapper.SysPermissionMapper;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysRolePermissionMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.auth.service.impl.RoleServiceImpl;
import com.tshh.classCore.common.result.ResponseCodes;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verifyNoInteractions;

class RoleServiceImplTest {

    @Test
    void deniesRoleListingToNonAdministratorsWithoutQueryingDatabase() {
        SysRoleMapper roleMapper = mock(SysRoleMapper.class);
        SysPermissionMapper permissionMapper = mock(SysPermissionMapper.class);
        SysRolePermissionMapper rolePermissionMapper = mock(SysRolePermissionMapper.class);
        SysUserMapper userMapper = mock(SysUserMapper.class);
        SysUserRoleMapper userRoleMapper = mock(SysUserRoleMapper.class);
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        RoleServiceImpl service = new RoleServiceImpl(
                roleMapper,
                permissionMapper,
                rolePermissionMapper,
                userMapper,
                userRoleMapper,
                authorizationService
        );

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            assertEquals(ResponseCodes.Module.AUTH.errorCode(), service.roles().getCode());
            verifyNoInteractions(
                    roleMapper,
                    permissionMapper,
                    rolePermissionMapper,
                    userMapper,
                    userRoleMapper,
                    authorizationService
            );
        }
    }
}
