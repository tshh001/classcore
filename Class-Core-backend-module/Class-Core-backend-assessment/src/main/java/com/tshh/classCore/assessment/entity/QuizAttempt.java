package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * 学生一次测验作答记录及得分、提交状态。
 */
@Data
@TableName("quiz_attempt")
public class QuizAttempt {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 所属测验的 id。 */
    private String quizId;
    /** 作答学生用户 id。 */
    private String userId;
    /** 该学生对该测验的第几次作答，从 1 开始。 */
    private Integer attemptNo;
    /** 本次作答开始时间。 */
    private LocalDateTime startedAt;
    /** 本次作答最晚提交时间。 */
    private LocalDateTime deadlineAt;
    /** 作答进行中、已提交或待批改等状态。 */
    private String status;
    /** 学生提交或系统自动提交的时间。 */
    private LocalDateTime submittedAt;
    /** 客观题自动批改所得分数。 */
    private BigDecimal objectiveScore;
    /** 本次测验最终总分；主观题未批改时可能为空。 */
    private BigDecimal totalScore;
}
