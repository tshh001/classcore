package com.tshh.classCore.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("notification")
public class Notification {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String userId;
    private String type;
    private String title;
    private String content;
    private String targetUrl;
    private Boolean isRead;
    private LocalDateTime createdAt;
}
