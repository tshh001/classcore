package com.tshh.classCore.common.event;

public record UserNotificationEvent(
        String userId,
        String type,
        String title,
        String content,
        String targetUrl
) {}
