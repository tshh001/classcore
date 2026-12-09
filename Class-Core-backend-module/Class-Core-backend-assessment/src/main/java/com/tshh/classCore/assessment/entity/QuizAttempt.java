package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@TableName("quiz_attempt")
public class QuizAttempt {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String quizId;
    private String userId;
    private Integer attemptNo;
    private LocalDateTime startedAt;
    private LocalDateTime deadlineAt;
    private String status;
    private LocalDateTime submittedAt;
    private BigDecimal objectiveScore;
    private BigDecimal totalScore;
}
