package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 用户与角色的多对多关联表。
 */
@Data
@TableName("sys_user_role")
public class SysUserRole {
    /** 被授予角色的用户 id。 */
    private String userId;
    /** 授予用户的角色 id。 */
    private String roleId;
}
