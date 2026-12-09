package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Data
@TableName("quiz_attempt_answer")
public class QuizAttemptAnswer {
    private String attemptId;
    private String quizQuestionId;
    private String answer;
    private BigDecimal score;
    private String gradingStatus;
    private String comment;
    private LocalDateTime savedAt;
}
