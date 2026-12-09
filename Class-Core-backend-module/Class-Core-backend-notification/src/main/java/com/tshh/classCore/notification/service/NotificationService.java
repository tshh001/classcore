package com.tshh.classCore.notification.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.*;

/**
 * TODO: 生成活动提醒及待办消息，只允许接收人查看和修改自己的消息。
 * TODO: 展示有效公告，保存师生反馈并提供本人处理结果查询。
 */
public interface NotificationService {
    SaResult notifications(Long pageNum, Long pageSize, Boolean read);

    SaResult markRead(String notificationId);

    SaResult announcements(Long pageNum, Long pageSize);

    SaResult submitFeedback(FeedbackInput request);

    SaResult myFeedback(Long pageNum, Long pageSize);
}
