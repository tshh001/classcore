package com.tshh.classCore.administration.controller;

import com.tshh.classCore.administration.entity.dto.AdministrationDtos.*;
import com.tshh.classCore.administration.service.AdministrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 平台管理接口契约；实现时需要管理员权限、资源权限和关键操作审计。
 */
@RestController
@RequiredArgsConstructor
public class AdministrationController {
    private final AdministrationService administrationService;


    @GetMapping("/admin/users")
    public SaResult users(@RequestParam("pageNum") Long pageNum, @RequestParam("pageSize") Long pageSize,
                                  @RequestParam(value = "account", required = false) String account,
                                  @RequestParam(value = "name", required = false) String name,
                                  @RequestParam(value = "role", required = false) String role,
                                  @RequestParam(value = "status", required = false) Integer status) {
        return administrationService.users(pageNum, pageSize, account, name, role, status);
    }

    @PostMapping("/admin/users")
    public SaResult createUser(@RequestBody UserCreate request) {
        return administrationService.createUser(request);
    }

    @PutMapping("/admin/users/{userId}")
    public SaResult updateUser(@PathVariable("userId") String userId, @RequestBody UserUpdate request) {
        return administrationService.updateUser(userId, request);
    }

    @PutMapping("/admin/users/{userId}/status")
    public SaResult updateUserStatus(@PathVariable("userId") String userId, @RequestBody UserStatus request) {
        return administrationService.updateUserStatus(userId, request);
    }

    @PostMapping("/admin/users/{userId}/password-reset")
    public SaResult resetPassword(@PathVariable("userId") String userId, @RequestBody PasswordReset request) {
        return administrationService.resetPassword(userId, request);
    }

    @GetMapping("/catalog/{kind}")
    public SaResult catalog(@PathVariable("kind") String kind) {
        return administrationService.catalog(kind);
    }

    @PostMapping("/admin/catalog/{kind}")
    public SaResult createCatalogItem(@PathVariable("kind") String kind, @RequestBody CatalogInput request) {
        return administrationService.createCatalogItem(kind, request);
    }

    @PutMapping("/admin/catalog/{kind}/{itemId}")
    public SaResult updateCatalogItem(@PathVariable("kind") String kind, @PathVariable("itemId") String itemId,
                                   @RequestBody CatalogInput request) {
        return administrationService.updateCatalogItem(kind, itemId, request);
    }

    @GetMapping("/admin/courses/reviews")
    public SaResult courseReviews(@RequestParam("pageNum") Long pageNum,
                                              @RequestParam("pageSize") Long pageSize,
                                              @RequestParam(value = "status", required = false) String status) {
        return administrationService.courseReviews(pageNum, pageSize, status);
    }

    @PostMapping("/admin/courses/{courseId}/review")
    public SaResult reviewCourse(@PathVariable("courseId") String courseId, @RequestBody Review request) {
        return administrationService.reviewCourse(courseId, request);
    }

    @GetMapping("/admin/question-reviews")
    public SaResult questionReviews(@RequestParam("pageNum") Long pageNum,
                                                  @RequestParam("pageSize") Long pageSize,
                                                  @RequestParam(value = "status", required = false) String status) {
        return administrationService.questionReviews(pageNum, pageSize, status);
    }

    @PostMapping("/admin/questions/{questionId}/review")
    public SaResult reviewQuestion(@PathVariable("questionId") String questionId, @RequestBody Review request) {
        return administrationService.reviewQuestion(questionId, request);
    }

    @GetMapping("/admin/announcements")
    public SaResult announcements(@RequestParam("pageNum") Long pageNum,
                                                    @RequestParam("pageSize") Long pageSize) {
        return administrationService.announcements(pageNum, pageSize);
    }

    @PostMapping("/admin/announcements")
    public SaResult createAnnouncement(@RequestBody AnnouncementInput request) {
        return administrationService.createAnnouncement(request);
    }

    @PutMapping("/admin/announcements/{announcementId}")
    public SaResult updateAnnouncement(@PathVariable("announcementId") String announcementId,
                                    @RequestBody AnnouncementInput request) {
        return administrationService.updateAnnouncement(announcementId, request);
    }

    @DeleteMapping("/admin/announcements/{announcementId}")
    public SaResult deleteAnnouncement(@PathVariable("announcementId") String announcementId) {
        return administrationService.deleteAnnouncement(announcementId);
    }

    @GetMapping("/admin/feedback")
    public SaResult feedback(@RequestParam("pageNum") Long pageNum,
                                         @RequestParam("pageSize") Long pageSize,
                                         @RequestParam(value = "status", required = false) String status,
                                         @RequestParam(value = "category", required = false) String category) {
        return administrationService.feedback(pageNum, pageSize, status, category);
    }

    @PutMapping("/admin/feedback/{feedbackId}")
    public SaResult updateFeedback(@PathVariable("feedbackId") String feedbackId, @RequestBody FeedbackUpdate request) {
        return administrationService.updateFeedback(feedbackId, request);
    }

    @GetMapping("/admin/activities")
    public SaResult activities(@RequestParam("pageNum") Long pageNum,
                                            @RequestParam("pageSize") Long pageSize,
                                            @RequestParam(value = "courseId", required = false) String courseId,
                                            @RequestParam(value = "type", required = false) String type,
                                            @RequestParam(value = "status", required = false) String status) {
        return administrationService.activities(pageNum, pageSize, courseId, type, status);
    }

    @PostMapping("/admin/activities/{type}/{activityId}/close")
    public SaResult closeActivity(@PathVariable("type") String type, @PathVariable("activityId") String activityId,
                               @RequestBody Reason request) {
        return administrationService.closeActivity(type, activityId, request);
    }

    @GetMapping("/admin/content-reports")
    public SaResult reports(@RequestParam("pageNum") Long pageNum,
                                               @RequestParam("pageSize") Long pageSize,
                                               @RequestParam(value = "status", required = false) String status) {
        return administrationService.reports(pageNum, pageSize, status);
    }

    @GetMapping("/admin/content-reports/{reportId}")
    public SaResult report(@PathVariable("reportId") String reportId) {
        return administrationService.report(reportId);
    }

    @PostMapping("/admin/content-reports/{reportId}/resolve")
    public SaResult resolveReport(@PathVariable("reportId") String reportId, @RequestBody Resolution request) {
        return administrationService.resolveReport(reportId, request);
    }

    @GetMapping("/admin/storage-policy")
    public SaResult storagePolicy() {
        return administrationService.storagePolicy();
    }

    @PutMapping("/admin/storage-policy")
    public SaResult updateStoragePolicy(@RequestBody StoragePolicy request) {
        return administrationService.updateStoragePolicy(request);
    }

    @GetMapping("/admin/backup-policy")
    public SaResult backupPolicy() {
        return administrationService.backupPolicy();
    }

    @PutMapping("/admin/backup-policy")
    public SaResult updateBackupPolicy(@RequestBody BackupPolicy request) {
        return administrationService.updateBackupPolicy(request);
    }

    @GetMapping("/admin/backups")
    public SaResult backups(@RequestParam("pageNum") Long pageNum,
                                      @RequestParam("pageSize") Long pageSize) {
        return administrationService.backups(pageNum, pageSize);
    }

    @PostMapping("/admin/backups")
    public SaResult createBackup() {
        return administrationService.createBackup();
    }

    @PostMapping("/admin/backups/{backupId}/restore")
    public SaResult restore(@PathVariable("backupId") String backupId, @RequestBody RestoreRequest request) {
        return administrationService.restore(backupId, request);
    }

    @GetMapping("/admin/operations/{operationId}")
    public SaResult operation(@PathVariable("operationId") String operationId) {
        return administrationService.operation(operationId);
    }

    @GetMapping("/admin/audit-logs")
    public SaResult auditLogs(@RequestParam("pageNum") Long pageNum,
                                           @RequestParam("pageSize") Long pageSize,
                                           @RequestParam(value = "userId", required = false) String userId,
                                           @RequestParam(value = "type", required = false) String type,
                                           @RequestParam(value = "from", required = false) String from,
                                           @RequestParam(value = "to", required = false) String to) {
        return administrationService.auditLogs(pageNum, pageSize, userId, type, from, to);
    }

    @GetMapping("/admin/settings")
    public SaResult settings() {
        return administrationService.settings();
    }

    @PutMapping("/admin/settings")
    public SaResult updateSettings(@RequestBody Settings request) {
        return administrationService.updateSettings(request);
    }
}
