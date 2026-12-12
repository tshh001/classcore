package com.tshh.classCore.notification.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.classCore.notification.entity.Notification;
import com.tshh.classCore.notification.entity.Feedback;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.HeartbeatResult;
import com.tshh.classCore.notification.result.NotificationResponseCodes;
import com.tshh.classCore.notification.mapper.AnnouncementMapper;
import com.tshh.classCore.notification.mapper.FeedbackMapper;
import com.tshh.classCore.notification.mapper.NotificationMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

class NotificationServiceImplTest {

    @Test
    void heartbeatReturnsOnlyCurrentUsersUnreadNotifications() {
        NotificationMapper mapper = mock(NotificationMapper.class);
        Notification notification = new Notification();
        notification.setId("notice-1");
        notification.setUserId("user-1");
        notification.setType("COURSE");
        notification.setTitle("Course update");
        notification.setContent("New lesson");
        notification.setTargetUrl("/courses/1");
        notification.setIsRead(false);
        notification.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        when(mapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(notification));
        NotificationServiceImpl service = new NotificationServiceImpl(
                mapper,
                mock(AnnouncementMapper.class),
                mock(FeedbackMapper.class)
        );

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("user-1");

            SaResult response = service.heartbeat(20L);

            HeartbeatResult result = assertInstanceOf(HeartbeatResult.class, response.get("data"));
            assertEquals(1, result.pendingNotifications().size());
            assertEquals("notice-1", result.pendingNotifications().get(0).id());
            ArgumentCaptor<QueryWrapper<Notification>> query = ArgumentCaptor.forClass(QueryWrapper.class);
            verify(mapper).selectList(query.capture());
            assertTrue(query.getValue().getSqlSegment().contains("user_id"));
            assertTrue(query.getValue().getSqlSegment().contains("is_read"));
            stpUtil.verify(StpUtil::updateLastActiveToNow);
        }
    }

    @Test
    void feedbackIsSavedForAuthenticatedUserAndStartsPending() {
        NotificationMapper notificationMapper = mock(NotificationMapper.class);
        FeedbackMapper feedbackMapper = mock(FeedbackMapper.class);
        NotificationServiceImpl service = new NotificationServiceImpl(
                notificationMapper,
                mock(AnnouncementMapper.class),
                feedbackMapper
        );
        when(feedbackMapper.insert(any(com.tshh.classCore.notification.entity.Feedback.class))).thenReturn(1);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("user-2");

            Feedback request = new Feedback();
            request.setCategory("  bug  ");
            request.setContent("  Broken page  ");
            SaResult response = service.submitFeedback(request);

            assertEquals(200, response.getCode());
            ArgumentCaptor<com.tshh.classCore.notification.entity.Feedback> feedback =
                    ArgumentCaptor.forClass(com.tshh.classCore.notification.entity.Feedback.class);
            verify(feedbackMapper).insert(feedback.capture());
            assertEquals("user-2", feedback.getValue().getSubmitterId());
            assertEquals("bug", feedback.getValue().getCategory());
            assertEquals("Broken page", feedback.getValue().getContent());
            assertEquals("PENDING", feedback.getValue().getStatus());
        }
    }

    @Test
    void rejectsInvalidPaginationWithoutQueryingDatabase() {
        NotificationMapper notificationMapper = mock(NotificationMapper.class);
        AnnouncementMapper announcementMapper = mock(AnnouncementMapper.class);
        FeedbackMapper feedbackMapper = mock(FeedbackMapper.class);
        NotificationServiceImpl service =
                new NotificationServiceImpl(notificationMapper, announcementMapper, feedbackMapper);

        assertEquals(NotificationResponseCodes.BUSINESS_ERROR, service.notifications(0L, 20L, null).getCode());
        assertEquals(NotificationResponseCodes.BUSINESS_ERROR, service.announcements(1L, 101L).getCode());
        assertEquals(NotificationResponseCodes.BUSINESS_ERROR, service.myFeedback(1L, 1L).getCode());
        verifyNoInteractions(notificationMapper, announcementMapper, feedbackMapper);
    }
}
