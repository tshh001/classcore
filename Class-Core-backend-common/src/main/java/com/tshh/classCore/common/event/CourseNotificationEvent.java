package com.tshh.classCore.common.event;

public record CourseNotificationEvent(
        String courseId,
        String type,
        String title,
        String content,
        String targetUrl
) {}
