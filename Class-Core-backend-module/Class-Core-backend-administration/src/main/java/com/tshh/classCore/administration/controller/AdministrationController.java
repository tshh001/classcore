package com.tshh.classCore.administration.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.*;
import com.tshh.auth.entity.SysUser;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.course.entity.CatalogItem;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.discussion.entity.ContentReport;
import com.tshh.classCore.notification.entity.Announcement;
import com.tshh.classCore.notification.entity.Feedback;
import com.tshh.classCore.administration.service.AdministrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "管理后台", description = "用户、目录、审核、活动监管、公告、反馈、策略、备份与审计")
@RestController
@RequiredArgsConstructor
public class AdministrationController {
    private final AdministrationService administrationService;


    @GetMapping("/admin/users")
    public SaResult users(@Valid @ModelAttribute PageEntity<?> pageBean,
                                  @RequestParam(value = "account", required = false) String account,
                                  @RequestParam(value = "name", required = false) String name,
                                  @RequestParam(value = "role", required = false) String role,
                                  @RequestParam(value = "status", required = false) Integer status) {
        return administrationService.users(pageBean.getPageNum(), pageBean.getPageSize(), account, name, role, status);
    }

    @PostMapping(value = "/admin/users", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createUser(@RequestBody UserCreate request) {
        return administrationService.createUser(request);
    }

    @PutMapping(value = "/admin/users/{userId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateUser(@PathVariable("userId") String userId, @RequestBody SysUser request) {
        return administrationService.updateUser(userId, request);
    }

    @PutMapping(value = "/admin/users/{userId}/status", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateUserStatus(@PathVariable("userId") String userId, @RequestBody SysUser request) {
        return administrationService.updateUserStatus(userId, request);
    }

    @PostMapping(value = "/admin/users/{userId}/password-reset", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult resetPassword(@PathVariable("userId") String userId, @RequestBody PasswordReset request) {
        return administrationService.resetPassword(userId, request);
    }

    @GetMapping("/catalog/{kind}")
    public SaResult catalog(@PathVariable("kind") String kind,
                             @RequestParam(value = "departmentId", required = false) String departmentId,
                             @RequestParam(value = "majorId", required = false) String majorId) {
        if ("CLASS".equalsIgnoreCase(kind)) return administrationService.majorClasses(majorId);
        return administrationService.catalog(kind, departmentId);
    }

    @PostMapping(value = "/admin/major-classes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createMajorClass(@RequestBody MajorClassRequest request) {
        return administrationService.createMajorClass(request);
    }

    @PutMapping(value = "/admin/major-classes/{classId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateMajorClass(@PathVariable("classId") String classId,
                                     @RequestBody MajorClassRequest request) {
        return administrationService.updateMajorClass(classId, request);
    }

    @PostMapping(value = "/admin/catalog/{kind}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createCatalogItem(@PathVariable("kind") String kind, @RequestBody CatalogItem request) {
        return administrationService.createCatalogItem(kind, request);
    }

    @PutMapping(value = "/admin/catalog/{kind}/{itemId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateCatalogItem(@PathVariable("kind") String kind, @PathVariable("itemId") String itemId,
                                   @RequestBody CatalogItem request) {
        return administrationService.updateCatalogItem(kind, itemId, request);
    }

    @GetMapping("/admin/courses/reviews")
    public SaResult courseReviews(@Valid @ModelAttribute PageEntity<?> pageBean,
                                              @RequestParam(value = "status", required = false) String status) {
        return administrationService.courseReviews(pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @PostMapping(value = "/admin/courses/{courseId}/review", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult reviewCourse(@PathVariable("courseId") String courseId, @RequestBody Course request) {
        return administrationService.reviewCourse(courseId, request);
    }

    @GetMapping("/admin/question-reviews")
    public SaResult questionReviews(@Valid @ModelAttribute PageEntity<?> pageBean,
                                                  @RequestParam(value = "status", required = false) String status) {
        return administrationService.questionReviews(pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @PostMapping(value = "/admin/questions/{questionId}/review", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult reviewQuestion(@PathVariable("questionId") String questionId, @RequestBody Question request) {
        return administrationService.reviewQuestion(questionId, request);
    }

    @GetMapping("/admin/announcements")
    public SaResult announcements(@Valid @ModelAttribute PageEntity<?> pageBean) {
        return administrationService.announcements(pageBean.getPageNum(), pageBean.getPageSize());
    }

    @PostMapping(value = "/admin/announcements", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createAnnouncement(@RequestBody Announcement request) {
        return administrationService.createAnnouncement(request);
    }

    @PutMapping(value = "/admin/announcements/{announcementId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateAnnouncement(@PathVariable("announcementId") String announcementId,
                                    @RequestBody Announcement request) {
        return administrationService.updateAnnouncement(announcementId, request);
    }

    @DeleteMapping("/admin/announcements/{announcementId}")
    public SaResult deleteAnnouncement(@PathVariable("announcementId") String announcementId) {
        return administrationService.deleteAnnouncement(announcementId);
    }

    @GetMapping("/admin/feedback")
    public SaResult feedback(@Valid @ModelAttribute PageEntity<?> pageBean,
                                         @RequestParam(value = "status", required = false) String status,
                                         @RequestParam(value = "category", required = false) String category) {
        return administrationService.feedback(pageBean.getPageNum(), pageBean.getPageSize(), status, category);
    }

    @PutMapping(value = "/admin/feedback/{feedbackId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateFeedback(@PathVariable("feedbackId") String feedbackId, @RequestBody Feedback request) {
        return administrationService.updateFeedback(feedbackId, request);
    }

    @GetMapping("/admin/activities")
    public SaResult activities(@Valid @ModelAttribute PageEntity<?> pageBean,
                                            @RequestParam(value = "courseId", required = false) String courseId,
                                            @RequestParam(value = "type", required = false) String type,
                                            @RequestParam(value = "status", required = false) String status) {
        return administrationService.activities(pageBean.getPageNum(), pageBean.getPageSize(), courseId, type, status);
    }

    @PostMapping(value = "/admin/activities/{type}/{activityId}/close", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult closeActivity(@PathVariable("type") String type, @PathVariable("activityId") String activityId,
                               @RequestBody Reason request) {
        return administrationService.closeActivity(type, activityId, request);
    }

    @GetMapping("/admin/content-reports")
    public SaResult reports(@Valid @ModelAttribute PageEntity<?> pageBean,
                                               @RequestParam(value = "status", required = false) String status) {
        return administrationService.reports(pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @GetMapping("/admin/content-reports/{reportId}")
    public SaResult report(@PathVariable("reportId") String reportId) {
        return administrationService.report(reportId);
    }

    @PostMapping(value = "/admin/content-reports/{reportId}/resolve", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult resolveReport(@PathVariable("reportId") String reportId, @RequestBody ContentReport request) {
        return administrationService.resolveReport(reportId, request);
    }

    @GetMapping("/admin/storage-policy")
    public SaResult storagePolicy() {
        return administrationService.storagePolicy();
    }

    @PutMapping(value = "/admin/storage-policy", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateStoragePolicy(@RequestBody StoragePolicy request) {
        return administrationService.updateStoragePolicy(request);
    }

    @GetMapping("/admin/backup-policy")
    public SaResult backupPolicy() {
        return administrationService.backupPolicy();
    }

    @PutMapping(value = "/admin/backup-policy", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateBackupPolicy(@RequestBody BackupPolicy request) {
        return administrationService.updateBackupPolicy(request);
    }

    @GetMapping("/admin/backups")
    public SaResult backups(@Valid @ModelAttribute PageEntity<?> pageBean) {
        return administrationService.backups(pageBean.getPageNum(), pageBean.getPageSize());
    }

    @PostMapping("/admin/backups")
    public SaResult createBackup() {
        return administrationService.createBackup();
    }

    @PostMapping(value = "/admin/backups/{backupId}/restore", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult restore(@PathVariable("backupId") String backupId, @RequestBody RestoreRequest request) {
        return administrationService.restore(backupId, request);
    }

    @GetMapping("/admin/operations/{operationId}")
    public SaResult operation(@PathVariable("operationId") String operationId) {
        return administrationService.operation(operationId);
    }

    @GetMapping("/admin/audit-logs")
    public SaResult auditLogs(@Valid @ModelAttribute PageEntity<?> pageBean,
                                           @RequestParam(value = "userId", required = false) String userId,
                                           @RequestParam(value = "type", required = false) String type,
                                           @RequestParam(value = "from", required = false) String from,
                                           @RequestParam(value = "to", required = false) String to) {
        return administrationService.auditLogs(pageBean.getPageNum(), pageBean.getPageSize(), userId, type, from, to);
    }

    @GetMapping("/admin/settings")
    public SaResult settings() {
        return administrationService.settings();
    }

    @GetMapping("/settings/activity-defaults")
    public SaResult activityDefaults() {
        return administrationService.activityDefaults();
    }

    @PutMapping(value = "/admin/settings", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateSettings(@RequestBody Settings request) {
        return administrationService.updateSettings(request);
    }
}
