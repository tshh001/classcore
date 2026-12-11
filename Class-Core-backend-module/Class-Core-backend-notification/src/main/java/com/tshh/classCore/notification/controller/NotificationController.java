package com.tshh.classCore.notification.controller;


import org.springframework.http.MediaType;
import com.tshh.classCore.notification.entity.dto.NotificationDtos.*;
import com.tshh.classCore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;

/**
 * 消息、公告和反馈接口契约；消息和反馈只允许本人访问。
 */
@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;


    @GetMapping("/notifications")
    public SaResult notifications(@RequestParam("pageNum") Long pageNum,
                                                    @RequestParam("pageSize") Long pageSize,
                                                    @RequestParam(value = "read", required = false) Boolean read) {
        return notificationService.notifications(pageNum, pageSize, read);
    }

    @PutMapping("/notifications/{notificationId}/read")
    public SaResult markRead(@PathVariable("notificationId") String notificationId) {
        return notificationService.markRead(notificationId);
    }

    @GetMapping("/heartbeat")
    public SaResult heartbeat(@RequestParam(value = "limit", defaultValue = "20") Long limit) {
        return notificationService.heartbeat(limit);
    }

    @GetMapping("/announcements")
    public SaResult announcements(@RequestParam("pageNum") Long pageNum,
                                                    @RequestParam("pageSize") Long pageSize) {
        return notificationService.announcements(pageNum, pageSize);
    }

    @PostMapping(value = "/feedback", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult submitFeedback(@RequestBody FeedbackInput request) {
        return notificationService.submitFeedback(request);
    }

    @GetMapping("/feedback/mine")
    public SaResult myFeedback(@RequestParam("pageNum") Long pageNum,
                                            @RequestParam("pageSize") Long pageSize) {
        return notificationService.myFeedback(pageNum, pageSize);
    }
}
