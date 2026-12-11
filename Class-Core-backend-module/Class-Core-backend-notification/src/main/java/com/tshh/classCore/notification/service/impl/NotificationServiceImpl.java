package com.tshh.classCore.notification.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.result.ResponseCodes;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.notification.entity.Announcement;
import com.tshh.classCore.notification.entity.Feedback;
import com.tshh.classCore.notification.entity.Notification;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.HeartbeatResult;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.FeedbackInput;
import com.tshh.classCore.notification.mapper.AnnouncementMapper;
import com.tshh.classCore.notification.mapper.FeedbackMapper;
import com.tshh.classCore.notification.mapper.NotificationMapper;
import com.tshh.classCore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationMapper notificationMapper;
    private final AnnouncementMapper announcementMapper;
    private final FeedbackMapper feedbackMapper;

    @Override
    public SaResult notifications(Long pageNum, Long pageSize, Boolean read) {
        if (!isValidPage(pageNum, pageSize)) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "分页参数无效");
        }
        QueryWrapper<Notification> query = new QueryWrapper<Notification>()
                .eq("user_id", StpUtil.getLoginIdAsString())
                .orderByDesc("created_at", "id");
        if (read != null) {
            query.eq("is_read", read);
        }
        IPage<Notification> result = notificationMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.notification.entity.dto.NotificationDtos.Notification> data =
                result.getRecords().stream().map(this::toNotificationDto).toList();
        return SaResult.data(toPageEntity(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    public SaResult markRead(String notificationId) {
        String userId = StpUtil.getLoginIdAsString();
        Notification notification = notificationMapper.selectOne(new QueryWrapper<Notification>()
                .eq("id", notificationId)
                .eq("user_id", userId));
        if (notification == null) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "通知不存在");
        }
        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notificationMapper.update(null, new UpdateWrapper<Notification>()
                    .eq("id", notificationId)
                    .eq("user_id", userId)
                    .set("is_read", true));
        }
        return SaResult.ok();
    }

    @Override
    public SaResult heartbeat(Long limit) {
        if (limit == null || limit < 1 || limit > 100) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "心跳消息数量必须在 1 到 100 之间");
        }
        StpUtil.updateLastActiveToNow();
        String userId = StpUtil.getLoginIdAsString();
        List<Notification> records = notificationMapper.selectList(new QueryWrapper<Notification>()
                .eq("user_id", userId)
                .eq("is_read", false)
                .orderByAsc("created_at", "id")
                .last("LIMIT " + limit));
        List<com.tshh.classCore.notification.entity.dto.NotificationDtos.Notification> pending =
                records.stream().map(this::toNotificationDto).toList();
        return SaResult.data(new HeartbeatResult(LocalDateTime.now(), pending));
    }

    @Override
    public SaResult announcements(Long pageNum, Long pageSize) {
        if (!isValidPage(pageNum, pageSize)) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "分页参数无效");
        }
        LocalDateTime now = LocalDateTime.now();
        QueryWrapper<Announcement> query = new QueryWrapper<Announcement>()
                .and(condition -> condition.isNull("starts_at").or().le("starts_at", now))
                .and(condition -> condition.isNull("ends_at").or().ge("ends_at", now))
                .orderByDesc("pinned")
                .orderByDesc("created_at", "id");
        IPage<Announcement> result = announcementMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.notification.entity.dto.NotificationDtos.Announcement> data =
                result.getRecords().stream().map(this::toAnnouncementDto).toList();
        return SaResult.data(toPageEntity(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    public SaResult submitFeedback(FeedbackInput request) {
        if (request == null || isBlank(request.category()) || isBlank(request.content())) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "反馈类别和内容不能为空");
        }
        String category = request.category().trim();
        String content = request.content().trim();
        if (category.length() > 100 || content.length() > 10_000) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "反馈类别或内容超出长度限制");
        }
        Feedback feedback = new Feedback();
        feedback.setId(UUID.randomUUID().toString());
        feedback.setSubmitterId(StpUtil.getLoginIdAsString());
        feedback.setCategory(category);
        feedback.setContent(content);
        feedback.setStatus("PENDING");
        feedback.setCreatedAt(LocalDateTime.now());
        if (feedbackMapper.insert(feedback) != 1) {
            throw new IllegalStateException("Failed to save feedback");
        }
        return SaResult.data(toFeedbackDto(feedback));
    }

    @Override
    public SaResult myFeedback(Long pageNum, Long pageSize) {
        if (!isValidPage(pageNum, pageSize)) {
            return ResponseCodes.error(ResponseCodes.Module.NOTIFICATION, "分页参数无效");
        }
        IPage<Feedback> result = feedbackMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new QueryWrapper<Feedback>()
                        .eq("submitter_id", StpUtil.getLoginIdAsString())
                        .orderByDesc("created_at", "id")
        );
        List<com.tshh.classCore.notification.entity.dto.NotificationDtos.Feedback> data =
                result.getRecords().stream().map(this::toFeedbackDto).toList();
        return SaResult.data(toPageEntity(pageNum, pageSize, result.getTotal(), data));
    }

    private boolean isValidPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0
                && pageSize != null && pageSize >= 5 && pageSize <= 100
                && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private <T> PageEntity<T> toPageEntity(Long pageNum, Long pageSize, long total, List<T> data) {
        PageEntity<T> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private com.tshh.classCore.notification.entity.dto.NotificationDtos.Notification toNotificationDto(
            Notification notification
    ) {
        return new com.tshh.classCore.notification.entity.dto.NotificationDtos.Notification(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getContent(),
                notification.getTargetUrl(),
                notification.getIsRead(),
                notification.getCreatedAt()
        );
    }

    private com.tshh.classCore.notification.entity.dto.NotificationDtos.Announcement toAnnouncementDto(
            Announcement announcement
    ) {
        return new com.tshh.classCore.notification.entity.dto.NotificationDtos.Announcement(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getContent(),
                announcement.getType(),
                announcement.getPinned(),
                announcement.getStartsAt(),
                announcement.getEndsAt()
        );
    }

    private com.tshh.classCore.notification.entity.dto.NotificationDtos.Feedback toFeedbackDto(
            Feedback feedback
    ) {
        return new com.tshh.classCore.notification.entity.dto.NotificationDtos.Feedback(
                feedback.getId(),
                feedback.getSubmitterId(),
                feedback.getCategory(),
                feedback.getContent(),
                feedback.getStatus(),
                feedback.getReply(),
                feedback.getCreatedAt()
        );
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
