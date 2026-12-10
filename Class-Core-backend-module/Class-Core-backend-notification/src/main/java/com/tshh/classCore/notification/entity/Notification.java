package com.tshh.classCore.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;

/**
 * 发给单个用户的站内通知及已读状态。
 */
@Data
@TableName("notification")
public class Notification {
        /** 当前记录的唯一标识。 */
@TableId(value = "id", type = IdType.INPUT)
    private String id;
    /** 通知接收人用户 id。 */
    private String userId;
    /** 通知类别，如课程、研讨或测验提醒。 */
    private String type;
    /** 通知标题。 */
    private String title;
    /** 通知正文。 */
    private String content;
    /** 点击通知后跳转的站内路径。 */
    private String targetUrl;
    /** 接收人是否已读。 */
    private Boolean isRead;
    /** 记录创建时间。 */
    private LocalDateTime createdAt;
}
