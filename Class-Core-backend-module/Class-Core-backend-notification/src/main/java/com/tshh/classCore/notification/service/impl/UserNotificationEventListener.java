package com.tshh.classCore.notification.service.impl;

import com.tshh.classCore.common.event.UserNotificationEvent;
import com.tshh.classCore.common.event.CourseNotificationEvent;
import com.tshh.classCore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserNotificationEventListener {
    private final NotificationService notificationService;

    @EventListener
    public void handle(UserNotificationEvent event) {
        notificationService.notifyUser(
                event.userId(), event.type(), event.title(), event.content(), event.targetUrl());
    }

    @EventListener
    public void handle(CourseNotificationEvent event) {
        notificationService.notifyCourseMembers(
                event.courseId(), event.type(), event.title(), event.content(), event.targetUrl());
    }
}
