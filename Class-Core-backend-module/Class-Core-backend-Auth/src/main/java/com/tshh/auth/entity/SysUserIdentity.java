package com.tshh.auth.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user_identity")
public class SysUserIdentity {

    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String userId;
    private String platform;
    private String platformSubject;
    private String unionId;
    private LocalDateTime createdAt;
}
