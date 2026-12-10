package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;

/**
 * 试卷包含的题目、分值和题目顺序。
 */
@Data
@TableName("paper_question")
public class PaperQuestion {
    /** 所属试卷 id。 */
    private String paperId;
    /** 纳入试卷的题目 id。 */
    private String questionId;
    /** 该题在试卷中的满分。 */
    private BigDecimal score;
    /** 题目在试卷中的显示顺序。 */
    private Integer sortOrder;
}
