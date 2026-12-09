package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("backup")
public class Backup {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String status;
    private String storageKey;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
}
