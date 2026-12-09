package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("system_operation")
public class SystemOperation {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String type;
    private String status;
    private String message;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
