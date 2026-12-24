package com.tshh.classCore.notification.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.*;
import com.tshh.classCore.notification.entity.Feedback;
import com.tshh.classCore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;

/**
 * 消息、公告和反馈接口契约；消息和反馈只允许本人访问。
 */
@Tag(name = "消息与反馈", description = "站内通知、公告、课程通知与意见反馈")
@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;


    @GetMapping("/notifications")
    public SaResult notifications(@Valid @ModelAttribute PageEntity<?> pageBean,
                                                    @RequestParam(value = "read", required = false) Boolean read) {
        return notificationService.notifications(pageBean.getPageNum(), pageBean.getPageSize(), read);
    }

    @PutMapping("/notifications/{notificationId}/read")
    public SaResult markRead(@PathVariable("notificationId") String notificationId) {
        return notificationService.markRead(notificationId);
    }

    @PutMapping("/notifications/read-all")
    public SaResult markAllRead() {
        return notificationService.markAllRead();
    }

    @GetMapping("/heartbeat")
    public SaResult heartbeat(@RequestParam(value = "limit", defaultValue = "20") Long limit) {
        return notificationService.heartbeat(limit);
    }

    @GetMapping("/announcements")
    public SaResult announcements(@Valid @ModelAttribute PageEntity<?> pageBean) {
        return notificationService.announcements(pageBean.getPageNum(), pageBean.getPageSize());
    }

    @PostMapping(value = "/courses/{courseId}/notifications", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createCourseNotice(@PathVariable("courseId") String courseId,
                                       @RequestBody CourseNotice request) {
        return notificationService.createCourseNotice(courseId, request);
    }

    @PostMapping(value = "/feedback", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult submitFeedback(@RequestBody Feedback request) {
        return notificationService.submitFeedback(request);
    }

    @GetMapping("/feedback/mine")
    public SaResult myFeedback(@Valid @ModelAttribute PageEntity<?> pageBean) {
        return notificationService.myFeedback(pageBean.getPageNum(), pageBean.getPageSize());
    }
}
