package com.tshh.classCore.notification.service.impl;

import com.tshh.classCore.common.event.CourseNotificationEvent;
import com.tshh.classCore.common.event.UserNotificationEvent;
import com.tshh.classCore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class UserNotificationEventListenerTest {
    @Test
    void dispatchesUserAndCourseNotifications() {
        NotificationService notificationService = mock(NotificationService.class);
        UserNotificationEventListener listener = new UserNotificationEventListener(notificationService);

        listener.handle(new UserNotificationEvent(
                "student-id", "COURSE_APPLICATION", "审核结果", "申请未通过", "/pages/courses/index"));
        listener.handle(new CourseNotificationEvent(
                "course-id", "DISCUSSION", "研讨标题", "新研讨", "/pages/discussion-list/index?courseId=course-id"));

        verify(notificationService).notifyUser(
                "student-id", "COURSE_APPLICATION", "审核结果", "申请未通过", "/pages/courses/index");
        verify(notificationService).notifyCourseMembers(
                "course-id", "DISCUSSION", "研讨标题", "新研讨", "/pages/discussion-list/index?courseId=course-id");
    }
}
