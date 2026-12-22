package com.tshh.classCore.notification.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.entity.Notification;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.CourseNotice;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.HeartbeatResult;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.NotificationDispatch;
import com.tshh.classCore.notification.mapper.AnnouncementMapper;
import com.tshh.classCore.notification.mapper.FeedbackMapper;
import com.tshh.classCore.notification.mapper.NotificationMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {
    @Mock
    private NotificationMapper notificationMapper;
    @Mock
    private AnnouncementMapper announcementMapper;
    @Mock
    private FeedbackMapper feedbackMapper;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private CourseMemberMapper courseMemberMapper;

    @Test
    void teacherNoticeCreatesUnreadMessagesForActiveCourseMembers() {
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        CourseMember first = member("student-one");
        CourseMember second = member("student-two");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(courseMemberMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(first, second));
        when(notificationMapper.insert(any(Notification.class))).thenReturn(1);
        NotificationServiceImpl service = new NotificationServiceImpl(
                notificationMapper, announcementMapper, feedbackMapper, courseMapper, courseMemberMapper);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            var result = service.createCourseNotice("course-id", new CourseNotice("课程安排", "周五进行随堂测验"));

            assertEquals(200, result.getCode());
            assertEquals(2, ((NotificationDispatch) result.getData()).recipientCount());
        }

        ArgumentCaptor<Notification> notifications = ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper, org.mockito.Mockito.times(2)).insert(notifications.capture());
        assertEquals(List.of("student-one", "student-two"),
                notifications.getAllValues().stream().map(Notification::getUserId).toList());
        assertEquals("课程安排", notifications.getAllValues().get(0).getTitle());
        assertEquals(false, notifications.getAllValues().get(0).getIsRead());
        assertEquals("/pages/course-detail?courseId=course-id",
                notifications.getAllValues().get(0).getTargetUrl());
    }

    @Test
    void nonOwnerCannotSendCourseNotice() {
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("another-teacher");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        NotificationServiceImpl service = new NotificationServiceImpl(
                notificationMapper, announcementMapper, feedbackMapper, courseMapper, courseMemberMapper);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            var result = service.createCourseNotice("course-id", new CourseNotice("课程安排", "通知正文"));

            assertEquals(7100, result.getCode());
        }

        verify(courseMemberMapper, never()).selectList(any(QueryWrapper.class));
        verify(notificationMapper, never()).insert(any(Notification.class));
    }

    @Test
    void userNotificationIsUnreadAndTargetsTheSpecifiedUser() {
        when(notificationMapper.insert(any(Notification.class))).thenReturn(1);
        NotificationServiceImpl service = new NotificationServiceImpl(
                notificationMapper, announcementMapper, feedbackMapper, courseMapper, courseMemberMapper);

        service.notifyUser("student-id", "COURSE_APPLICATION", "审核结果", "申请未通过", "/pages/courses");

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper).insert(notification.capture());
        assertEquals("student-id", notification.getValue().getUserId());
        assertEquals("COURSE_APPLICATION", notification.getValue().getType());
        assertEquals(false, notification.getValue().getIsRead());
        assertEquals("/pages/courses", notification.getValue().getTargetUrl());
    }

    @Test
    void heartbeatReturnsTotalUnreadCountAndAllowsMarkingAllRead() {
        when(notificationMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of());
        when(notificationMapper.selectCount(any(QueryWrapper.class))).thenReturn(37L);
        NotificationServiceImpl service = new NotificationServiceImpl(
                notificationMapper, announcementMapper, feedbackMapper, courseMapper, courseMemberMapper);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");

            var result = service.heartbeat(5L);

            assertEquals(37L, ((HeartbeatResult) result.getData()).unreadCount());
            service.markAllRead();
        }

        verify(notificationMapper).update(isNull(), any());
    }

    private CourseMember member(String userId) {
        CourseMember member = new CourseMember();
        member.setUserId(userId);
        member.setStatus("ACTIVE");
        return member;
    }
}
