package com.tshh.classCore.discussion.entity.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class DiscussionDtos {
    private DiscussionDtos() {}

    public record Id(String id) {}
    public record DiscussionInput(String title,
                                  String requirement,
                                  Boolean anonymousEnabled,
                                  LocalDateTime startsAt,
                                  LocalDateTime endsAt) {}
    public record Discussion(String id,
                             String courseId,
                             String title,
                             String requirement,
                             Boolean anonymousEnabled,
                             LocalDateTime startsAt,
                             LocalDateTime endsAt,
                             String status,
                             Boolean pinned) {}
    public record PostInput(String content, String parentId, Boolean anonymous) {}
    public record Post(String id,
                       String discussionId,
                       String parentId,
                       String displayName,
                       String content,
                       LocalDateTime createdAt,
                       Boolean pinned,
                       Boolean liked,
                       Long likeCount) {}
    public record Pin(Boolean pinned) {}
    public record Like(Boolean liked) {}
    public record Report(String discussionId, Long postCount, Long participantCount, List<Post> highlights) {}
    public record ContentReport(String targetType, String targetId, String reason) {}

}
