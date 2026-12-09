package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

@Data
@TableName("question_option")
public class QuestionOption {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String questionId;
    private String content;
    private Integer sortOrder;
}
