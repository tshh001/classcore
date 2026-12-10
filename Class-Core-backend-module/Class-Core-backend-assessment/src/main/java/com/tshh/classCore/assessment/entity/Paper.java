package com.tshh.classCore.assessment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 试卷基础信息及所有者。
 */
@Data
@TableName("paper")
public class Paper {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 试卷创建者用户 id。 */
    private String ownerId;
    /** 试卷名称。 */
    private String name;
    /** 试卷编辑或发布状态。 */
    private String status;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
