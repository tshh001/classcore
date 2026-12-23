package com.tshh.classCore.administration.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.administration.entity.ActivityReminder;
import com.tshh.classCore.administration.entity.SystemSetting;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.Settings;
import com.tshh.classCore.administration.mapper.ActivityReminderMapper;
import com.tshh.classCore.administration.mapper.SystemSettingMapper;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.common.event.CourseNotificationEvent;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.vote.entity.Vote;
import com.tshh.classCore.vote.mapper.VoteMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Sends one in-app reminder before an activity starts. The reminder window is
 * controlled by the administrator's "reminderMinutesBefore" setting.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityReminderService {
    private static final String SETTINGS_GENERAL = "general";
    private static final int DEFAULT_REMINDER_MINUTES = 10;

    private final SystemSettingMapper settingMapper;
    private final ActivityReminderMapper reminderMapper;
    private final DiscussionMapper discussionMapper;
    private final VoteMapper voteMapper;
    private final QuizMapper quizMapper;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Scheduled(fixedDelayString = "60000", initialDelayString = "45000")
    @Transactional
    public void remindUpcomingActivities() {
        int minutes = reminderMinutesBefore();
        if (minutes <= 0) return;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime until = now.plusMinutes(minutes);

        List<Discussion> discussions = discussionMapper.selectList(new QueryWrapper<Discussion>()
                .eq("status", "PUBLISHED").isNotNull("starts_at")
                .gt("starts_at", now).le("starts_at", until));
        for (Discussion item : discussions) {
            remind("DISCUSSION", item.getId(), item.getCourseId(), item.getTitle(), item.getStartsAt(),
                    "/pages/discussion-detail?discussionId=" + item.getId());
        }
        List<Vote> votes = voteMapper.selectList(new QueryWrapper<Vote>()
                .eq("status", "OPEN").isNotNull("starts_at")
                .gt("starts_at", now).le("starts_at", until));
        for (Vote item : votes) {
            remind("VOTE", item.getId(), item.getCourseId(), item.getTitle(), item.getStartsAt(),
                    "/pages/vote-detail?voteId=" + item.getId());
        }
        List<Quiz> quizzes = quizMapper.selectList(new QueryWrapper<Quiz>()
                .in("status", List.of("PUBLISHED", "IN_PROGRESS")).isNotNull("starts_at")
                .gt("starts_at", now).le("starts_at", until));
        for (Quiz item : quizzes) {
            remind("QUIZ", item.getId(), item.getCourseId(), item.getTitle(), item.getStartsAt(),
                    "/pages/quiz-list?courseId=" + item.getCourseId());
        }
    }

    private void remind(String type, String activityId, String courseId, String title,
                        LocalDateTime startsAt, String targetUrl) {
        ActivityReminder reminder = new ActivityReminder();
        reminder.setId(UUID.randomUUID().toString());
        reminder.setActivityType(type);
        reminder.setActivityId(activityId);
        reminder.setCreatedAt(LocalDateTime.now());
        try {
            if (reminderMapper.insert(reminder) != 1) return;
        } catch (DuplicateKeyException duplicate) {
            return;
        }
        eventPublisher.publishEvent(new CourseNotificationEvent(
                courseId, "ACTIVITY_REMINDER", "活动即将开始",
                "活动「" + title + "」将于 " + startsAt + " 开始，请提前准备。", targetUrl));
    }

    private int reminderMinutesBefore() {
        SystemSetting setting = settingMapper.selectById(SETTINGS_GENERAL);
        if (setting == null || setting.getSettingValue() == null || setting.getSettingValue().isBlank()) {
            return DEFAULT_REMINDER_MINUTES;
        }
        try {
            Settings settings = objectMapper.readValue(setting.getSettingValue(), Settings.class);
            return settings == null || settings.reminderMinutesBefore() == null
                    ? DEFAULT_REMINDER_MINUTES : Math.max(0, settings.reminderMinutesBefore());
        } catch (Exception exception) {
            log.warn("Unable to read reminder setting; using default window", exception);
            return DEFAULT_REMINDER_MINUTES;
        }
    }
}
