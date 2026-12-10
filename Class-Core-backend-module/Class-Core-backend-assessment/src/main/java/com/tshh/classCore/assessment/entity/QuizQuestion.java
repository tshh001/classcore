package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.math.BigDecimal;

/**
 * 测验发布时保存的题目快照、答案快照和分值。
 */
@Data
@TableName("quiz_question")
public class QuizQuestion {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 所属测验 id。 */
    private String quizId;
    /** 来源题库的题目 id。 */
    private String questionId;
    /** 发布时固定的题型。 */
    private String type;
    /** 发布时固定的题干快照，避免题库改题影响已发布测验。 */
    private String stem;
    /** 发布时固定的选项 JSON 快照。 */
    private String optionsSnapshot;
    /** 发布时固定的标准答案 JSON；不可在作答 API 中泄露给学生。 */
    private String answerSnapshot;
    /** 发布时固定的题目解析快照。 */
    private String analysisSnapshot;
    /** 发布时固定的知识点 id JSON 数组。 */
    private String knowledgePointsSnapshot;
    /** 该题在此次测验中的满分。 */
    private BigDecimal score;
    /** 题目在测验中的显示顺序。 */
    private Integer sortOrder;
}
