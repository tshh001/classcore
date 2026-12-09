package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("content_report")
public class ContentReport {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String reporterId;
    private String targetType;
    private String targetId;
    private String reason;
    private String status;
    private String context;
    private String resolutionAction;
    private String resolutionReason;
    private String resolverId;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;
}
