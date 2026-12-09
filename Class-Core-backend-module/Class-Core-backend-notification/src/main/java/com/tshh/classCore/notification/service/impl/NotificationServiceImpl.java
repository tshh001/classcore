package com.tshh.classCore.notification.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.*;
import com.tshh.classCore.notification.service.NotificationService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {
    @Override
    public SaResult notifications(Long pageNum, Long pageSize, Boolean read) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult markRead(String notificationId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult announcements(Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult submitFeedback(FeedbackInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult myFeedback(Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }
}
