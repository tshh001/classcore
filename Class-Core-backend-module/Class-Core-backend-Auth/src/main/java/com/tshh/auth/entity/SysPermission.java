package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * RBAC 权限点和菜单节点定义。
 */
@Data
@TableName("sys_permission")
public class SysPermission {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 权限唯一编码，供 Sa-Token 权限校验使用。 */
    private String code;
    /** 权限或菜单的显示名称。 */
    private String name;
    /** 节点类型，如菜单、页面或操作权限。 */
    private String type;
    /** 父权限节点 id；为空表示顶层节点。 */
    private String parentId;
    /** 前端菜单或页面路由路径。 */
    private String path;
}
