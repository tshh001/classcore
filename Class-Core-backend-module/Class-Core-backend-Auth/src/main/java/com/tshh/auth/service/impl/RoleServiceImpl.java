package com.tshh.auth.service.impl;

import cn.dev33.satoken.util.SaResult;
import java.util.List;
import com.tshh.auth.entity.dto.RoleDtos.*;
import com.tshh.auth.service.RoleService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class RoleServiceImpl implements RoleService {
    @Override
    public SaResult roles() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult permissions() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult rolePermissions(String roleId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateRolePermissions(String roleId, PermissionIds request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateUserRoles(String userId, RoleIds request) {
        throw new FeatureNotImplementedException();
    }
}
