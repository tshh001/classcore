package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;

/**
 * 选择题的选项内容和显示顺序。
 */
@Data
@TableName("question_option")
public class QuestionOption {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 选项所属的题目 id。 */
    private String questionId;
    /** 选项显示内容。 */
    private String content;
    /** 选项显示顺序。 */
    private Integer sortOrder;
}
