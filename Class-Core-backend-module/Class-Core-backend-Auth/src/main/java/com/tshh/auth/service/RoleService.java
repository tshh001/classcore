package com.tshh.auth.service;

import cn.dev33.satoken.util.SaResult;
import java.util.List;
import com.tshh.auth.entity.dto.RoleDtos.*;

/** Maintains role and permission assignments for administrators. */
public interface RoleService {
    SaResult roles();

    SaResult permissions();

    SaResult rolePermissions(String roleId);

    SaResult updateRolePermissions(String roleId, PermissionIds request);

    SaResult updateUserRoles(String userId, RoleIds request);
}
