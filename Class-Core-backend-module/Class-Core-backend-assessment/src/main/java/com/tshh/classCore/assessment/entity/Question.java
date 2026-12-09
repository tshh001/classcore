package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

@Data
@TableName("question")
public class Question {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String courseId;
    private String ownerId;
    private String scope;
    private String type;
    private String stem;
    private String answer;
    private String analysis;
    private String reviewStatus;
    private String reviewReason;
    private LocalDateTime createdAt;
}
