package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 课程内的研讨主题、开放时间和发布状态。
 */
@Data
@TableName("discussion")
public class Discussion {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 所属课程的 id。 */
    private String courseId;
    /** 标题。 */
    private String title;
    /** 研讨任务说明和发言要求。 */
    private String requirement;
    /** 是否允许该研讨中的发言匿名展示。 */
    private Boolean anonymousEnabled;
    /** 研讨开始时间。 */
    private LocalDateTime startsAt;
    /** 研讨截止时间。 */
    private LocalDateTime endsAt;
    /** 研讨发布、开放或关闭状态。 */
    private String status;
    /** 是否置顶显示。 */
    private Boolean pinned;
    /** 管理员提前结束活动的原因。 */
    private String closeReason;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
