package com.tshh.classCore.discussion.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 用户提交的内容举报及管理员处理记录。
 */
@Data
@TableName("content_report")
public class ContentReport {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 提交举报的用户 id。 */
    private String reporterId;
    /** 被举报对象类型，如研讨发言或题目。 */
    private String targetType;
    /** 被举报对象的业务 id。 */
    private String targetId;
    /** 举报原因。 */
    private String reason;
    /** 当前业务状态；具体状态值由对应业务状态约定定义。 */
    private String status;
    /** 提交举报时保存的上下文，便于管理员判断。 */
    private String context;
    /** 管理员处理方式，如删除内容或驳回举报。 */
    private String resolutionAction;
    /** 管理员处理说明。 */
    private String resolutionReason;
    /** 处理举报的管理员用户 id。 */
    private String resolverId;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
    /** 举报处理完成时间。 */
    private LocalDateTime resolvedAt;
}
