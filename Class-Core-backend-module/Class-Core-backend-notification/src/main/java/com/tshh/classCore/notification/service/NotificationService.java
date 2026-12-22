package com.tshh.classCore.notification.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.*;
import com.tshh.classCore.notification.entity.Feedback;

/** Notification, active-announcement, and signed-in user's feedback operations. */
public interface NotificationService {
    SaResult notifications(Long pageNum, Long pageSize, Boolean read);

    SaResult markRead(String notificationId);

    SaResult markAllRead();

    SaResult heartbeat(Long limit);

    SaResult announcements(Long pageNum, Long pageSize);

    SaResult createCourseNotice(String courseId, CourseNotice request);

    void notifyCourseMembers(String courseId, String type, String title, String content, String targetUrl);

    void notifyUser(String userId, String type, String title, String content, String targetUrl);

    SaResult submitFeedback(Feedback request);

    SaResult myFeedback(Long pageNum, Long pageSize);
}
