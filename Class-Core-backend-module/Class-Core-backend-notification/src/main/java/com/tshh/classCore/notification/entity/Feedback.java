package com.tshh.classCore.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 用户提交的意见反馈及管理员回复。
 */
@Data
@TableName("feedback")
public class Feedback {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 提交反馈的用户 id。 */
    private String submitterId;
    /** 反馈类别。 */
    private String category;
    /** 用户提交的反馈正文。 */
    private String content;
    /** 反馈待处理、处理中或已回复状态。 */
    private String status;
    /** 管理员给用户的处理回复。 */
    private String reply;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
