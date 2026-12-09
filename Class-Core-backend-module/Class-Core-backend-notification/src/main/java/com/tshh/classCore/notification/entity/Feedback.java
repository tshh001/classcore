package com.tshh.classCore.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("feedback")
public class Feedback {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String submitterId;
    private String category;
    private String content;
    private String status;
    private String reply;
    private LocalDateTime createdAt;
}
