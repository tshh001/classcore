package com.tshh.auth.service;

import cn.dev33.satoken.util.SaResult;
import java.util.List;
import com.tshh.auth.entity.dto.RoleDtos.*;

/**
 * TODO: 维护用户、角色、权限之间的关系，并通过 Sa-Token 提供角色和权限列表。
 * 用户停用或权限发生变化时，需要处理已有会话及权限缓存。
 */
public interface RoleService {
    SaResult roles();

    SaResult permissions();

    SaResult rolePermissions(String roleId);

    SaResult updateRolePermissions(String roleId, PermissionIds request);

    SaResult updateUserRoles(String userId, RoleIds request);
}
