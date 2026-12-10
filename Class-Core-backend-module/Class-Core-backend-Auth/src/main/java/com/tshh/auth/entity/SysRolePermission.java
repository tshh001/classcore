package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 角色与权限的多对多关联表。
 */
@Data
@TableName("sys_role_permission")
public class SysRolePermission {
    /** 拥有该权限的角色 id。 */
    private String roleId;
    /** 授予角色的权限 id。 */
    private String permissionId;
}
