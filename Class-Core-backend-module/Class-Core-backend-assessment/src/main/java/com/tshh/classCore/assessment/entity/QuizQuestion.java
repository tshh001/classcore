package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.math.BigDecimal;

@Data
@TableName("quiz_question")
public class QuizQuestion {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String quizId;
    private String questionId;
    private String type;
    private String stem;
    private String optionsSnapshot;
    private String answerSnapshot;
    private String analysisSnapshot;
    private String knowledgePointsSnapshot;
    private BigDecimal score;
    private Integer sortOrder;
}
