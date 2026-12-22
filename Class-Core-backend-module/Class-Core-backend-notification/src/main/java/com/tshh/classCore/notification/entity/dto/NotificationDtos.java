package com.tshh.classCore.notification.entity.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record Id(String id) {}
    public record CourseNotice(String title, String content) {}
    public record NotificationDispatch(int recipientCount) {}
    public record Notification(String id,
                               String type,
                               String title,
                               String content,
                               String targetUrl,
                               Boolean read,
                               LocalDateTime createdAt) {}
    public record Announcement(String id,
                               String title,
                               String content,
                               String type,
                               Boolean pinned,
                               LocalDateTime startsAt,
                               LocalDateTime endsAt) {}
    public record Feedback(String id,
                           String submitterId,
                           String category,
                           String content,
                           String status,
                           String reply,
                           LocalDateTime createdAt) {}
    public record HeartbeatResult(LocalDateTime serverTime, List<Notification> pendingNotifications,
                                  long unreadCount) {}

}
