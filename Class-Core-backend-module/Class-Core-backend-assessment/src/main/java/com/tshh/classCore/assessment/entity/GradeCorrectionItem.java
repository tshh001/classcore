package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("grade_correction_item")
public class GradeCorrectionItem {
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    private String requestId;
    private String questionId;
    private BigDecimal oldScore;
    private String oldComment;
    private BigDecimal newScore;
    private String newComment;
    private LocalDateTime createdAt;
}
