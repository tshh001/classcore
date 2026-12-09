package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("audit_log")
public class AuditLog {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String userId;
    private String type;
    private String targetType;
    private String targetId;
    private String result;
    private LocalDateTime createdAt;
}
