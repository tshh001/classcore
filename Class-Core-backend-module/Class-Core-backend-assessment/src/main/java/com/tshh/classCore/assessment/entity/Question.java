package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 题库题目正文、答案、解析和共享审核信息。
 */
@Data
@TableName("question")
public class Question {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 课程私有题目所属课程 id；共享题目可为空。 */
    private String courseId;
    /** 题目创建者用户 id。 */
    private String ownerId;
    /** 题目可见范围，如个人、课程或共享题库。 */
    private String scope;
    /** 题型，如单选、多选、判断或主观题。 */
    private String type;
    /** 题目题干。 */
    private String stem;
    /** 标准答案 JSON；按题型保存答案值或选项 id 数组。 */
    private String answer;
    /** 答案解析。 */
    private String analysis;
    /** 共享题目审核状态。 */
    private String reviewStatus;
    /** 题目审核意见或驳回原因。 */
    private String reviewReason;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
