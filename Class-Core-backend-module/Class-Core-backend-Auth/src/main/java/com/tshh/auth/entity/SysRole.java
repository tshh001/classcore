package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * RBAC 角色定义；一条记录表示一种可授予用户的角色。
 */
@Data
@TableName("sys_role")
public class SysRole {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 角色唯一编码，供权限判断使用，如 teacher、student。 */
    private String code;
    /** 角色的界面显示名称。 */
    private String name;
}
