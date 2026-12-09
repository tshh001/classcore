package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String account;
    private String passwordHash;
    private String name;
    private Integer status;
    private String department;
    private String title;
    private String className;
    private String contact;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
