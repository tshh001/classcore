package com.tshh.classCore.discussion.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.*;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.ContentReport;

/**
 * 研讨生命周期、课程成员权限、时间范围、发言及互动。
 * 匿名发言对学生隐藏真实身份，仅授权教师可查看。
 */
public interface DiscussionService {
    SaResult list(String courseId, Long pageNum, Long pageSize, String status);

    SaResult create(String courseId, Discussion request);

    SaResult detail(String discussionId);

    SaResult update(String discussionId, Discussion request);

    SaResult publish(String discussionId);

    SaResult close(String discussionId);

    SaResult pinDiscussion(String discussionId, Discussion request);

    SaResult delete(String discussionId);

    SaResult posts(String discussionId, Long pageNum, Long pageSize);

    SaResult post(String discussionId, DiscussionPost request);

    SaResult like(String postId, Like request);

    SaResult pinPost(String postId, DiscussionPost request);

    SaResult report(String discussionId);

    SaResult reportContent(ContentReport request);
}
