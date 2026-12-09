package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("question_knowledge_point")
public class QuestionKnowledgePoint {
    private String questionId;
    private String knowledgePointId;
}
