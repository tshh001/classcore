package com.tshh.classCore.discussion.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.*;

/**
 * TODO: 校验课程成员资格、讨论时间和主题状态，处理发言及互动。
 * 匿名发言需对学生隐藏真实身份，课程教师仅在授权范围内查看。
 */
public interface DiscussionService {
    SaResult list(String courseId, Long pageNum, Long pageSize, String status);

    SaResult create(String courseId, DiscussionInput request);

    SaResult detail(String discussionId);

    SaResult update(String discussionId, DiscussionInput request);

    SaResult publish(String discussionId);

    SaResult close(String discussionId);

    SaResult pinDiscussion(String discussionId, Pin request);

    SaResult delete(String discussionId);

    SaResult posts(String discussionId, Long pageNum, Long pageSize);

    SaResult post(String discussionId, PostInput request);

    SaResult like(String postId, Like request);

    SaResult pinPost(String postId, Pin request);

    SaResult report(String discussionId);

    SaResult reportContent(ContentReport request);
}
