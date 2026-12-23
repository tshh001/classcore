package com.tshh.classCore.administration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("activity_reminder")
public class ActivityReminder {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String activityType;
    private String activityId;
    private LocalDateTime createdAt;
}
