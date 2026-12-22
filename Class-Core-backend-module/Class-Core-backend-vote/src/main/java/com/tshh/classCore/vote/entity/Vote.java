package com.tshh.classCore.vote.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 课程投票活动、选项规则和开放时间。
 */
@Data
@TableName("vote")
public class Vote {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 投票所属课程 id。 */
    private String courseId;
    /** 投票标题或问题。 */
    private String title;
    /** 选择规则，如单选或多选。 */
    private String selectionMode;
    /** 允许投票的开始时间。 */
    private LocalDateTime startsAt;
    /** 投票截止时间。 */
    private LocalDateTime endsAt;
    /** 投票草稿、开放或结束状态。 */
    private String status;
    /** 管理员提前结束活动的原因。 */
    private String closeReason;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
