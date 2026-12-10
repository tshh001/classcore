package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 题目与知识点的多对多关联。
 */
@Data
@TableName("question_knowledge_point")
public class QuestionKnowledgePoint {
    /** 关联的题目 id。 */
    private String questionId;
    /** 关联的知识点 id。 */
    private String knowledgePointId;
}
