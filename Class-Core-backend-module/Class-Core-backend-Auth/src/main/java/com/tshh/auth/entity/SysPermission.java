package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@Data
@TableName("sys_permission")
public class SysPermission {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String code;
    private String name;
    private String type;
    private String parentId;
    private String path;
}
