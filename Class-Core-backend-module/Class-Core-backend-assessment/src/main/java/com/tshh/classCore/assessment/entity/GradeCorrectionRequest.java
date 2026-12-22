package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("grade_correction_request")
public class GradeCorrectionRequest {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String quizId;
    private String attemptId;
    private String studentId;
    private String teacherId;
    private String requestedByAdminId;
    private String reason;
    private String status;
    private LocalDateTime createdAt;
    private String completedByTeacherId;
    private LocalDateTime completedAt;
}
