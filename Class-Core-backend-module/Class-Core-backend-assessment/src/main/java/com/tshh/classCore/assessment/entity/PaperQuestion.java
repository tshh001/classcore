package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("paper_question")
public class PaperQuestion {
    private String paperId;
    private String questionId;
    private BigDecimal score;
    private Integer sortOrder;
}
