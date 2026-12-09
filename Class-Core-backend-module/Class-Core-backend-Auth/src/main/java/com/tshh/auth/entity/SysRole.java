package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@Data
@TableName("sys_role")
public class SysRole {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String code;
    private String name;
}
