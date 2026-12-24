package com.tshh.auth.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.auth.entity.dto.RoleDtos.*;
import com.tshh.auth.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 角色和权限接口；仅管理员可以读取或修改 RBAC 配置。
 */
@Tag(name = "角色权限", description = "角色、权限和用户角色绑定")
@RestController
@RequiredArgsConstructor
public class RoleController {
    private final RoleService roleService;


    @GetMapping("/admin/roles")
    public SaResult roles() {
        return roleService.roles();
    }

    @GetMapping("/admin/permissions")
    public SaResult permissions() {
        return roleService.permissions();
    }

    @GetMapping("/admin/roles/{roleId}/permissions")
    public SaResult rolePermissions(@PathVariable("roleId") String roleId) {
        return roleService.rolePermissions(roleId);
    }

    @PutMapping(value = "/admin/roles/{roleId}/permissions", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateRolePermissions(@PathVariable("roleId") String roleId, @RequestBody PermissionIds request) {
        return roleService.updateRolePermissions(roleId, request);
    }

    @PutMapping(value = "/admin/users/{userId}/roles", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateUserRoles(@PathVariable("userId") String userId, @RequestBody RoleIds request) {
        return roleService.updateUserRoles(userId, request);
    }
}
