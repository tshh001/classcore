package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import java.math.BigDecimal;

/**
 * 一次作答中学生对单道题目的答案和批改结果。
 */
@Data
@TableName("quiz_attempt_answer")
public class QuizAttemptAnswer {
    /** 所属测验作答记录 id。 */
    private String attemptId;
    /** 本次作答对应的测验题目快照 id。 */
    private String quizQuestionId;
    /** 学生提交的答案 JSON。 */
    private String answer;
    /** 该题当前批改得分。 */
    private BigDecimal score;
    /** 该题未批改、自动批改或教师已批改状态。 */
    private String gradingStatus;
    /** 教师对该题的批改意见。 */
    private String comment;
    /** 答案最近保存时间。 */
    private LocalDateTime savedAt;
}
