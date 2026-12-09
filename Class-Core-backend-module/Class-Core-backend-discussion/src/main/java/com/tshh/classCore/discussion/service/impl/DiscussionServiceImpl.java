package com.tshh.classCore.discussion.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.*;
import com.tshh.classCore.discussion.service.DiscussionService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class DiscussionServiceImpl implements DiscussionService {
    @Override
    public SaResult list(String courseId, Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult create(String courseId, DiscussionInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult detail(String discussionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult update(String discussionId, DiscussionInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult publish(String discussionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult close(String discussionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult pinDiscussion(String discussionId, Pin request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult delete(String discussionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult posts(String discussionId, Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult post(String discussionId, PostInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult like(String postId, Like request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult pinPost(String postId, Pin request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult report(String discussionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult reportContent(ContentReport request) {
        throw new FeatureNotImplementedException();
    }
}
