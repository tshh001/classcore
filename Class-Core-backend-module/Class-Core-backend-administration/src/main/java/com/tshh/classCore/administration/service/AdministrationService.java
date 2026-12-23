package com.tshh.classCore.administration.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.*;
import com.tshh.auth.entity.SysUser;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.course.entity.CatalogItem;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.discussion.entity.ContentReport;
import com.tshh.classCore.notification.entity.Announcement;
import com.tshh.classCore.notification.entity.Feedback;

/**
 * 平台审核、内容治理和系统参数管理，并记录关键操作。
 * 备份与恢复作为异步系统操作执行，并通过操作记录查询状态。
 */
public interface AdministrationService {
    SaResult users(Long pageNum, Long pageSize, String account, String name, String role, Integer status);

    SaResult createUser(UserCreate request);

    SaResult updateUser(String userId, SysUser request);

    SaResult updateUserStatus(String userId, SysUser request);

    SaResult resetPassword(String userId, PasswordReset request);

    SaResult catalog(String kind, String departmentId);

    SaResult majorClasses(String majorId);

    SaResult createMajorClass(MajorClassRequest request);

    SaResult updateMajorClass(String classId, MajorClassRequest request);

    SaResult createCatalogItem(String kind, CatalogItem request);

    SaResult updateCatalogItem(String kind, String itemId, CatalogItem request);

    SaResult courseReviews(Long pageNum, Long pageSize, String status);

    SaResult reviewCourse(String courseId, Course request);

    SaResult questionReviews(Long pageNum, Long pageSize, String status);

    SaResult reviewQuestion(String questionId, Question request);

    SaResult announcements(Long pageNum, Long pageSize);

    SaResult createAnnouncement(Announcement request);

    SaResult updateAnnouncement(String announcementId, Announcement request);

    SaResult deleteAnnouncement(String announcementId);

    SaResult feedback(Long pageNum, Long pageSize, String status, String category);

    SaResult updateFeedback(String feedbackId, Feedback request);

    SaResult activities(Long pageNum, Long pageSize, String courseId, String type, String status);

    SaResult closeActivity(String type, String activityId, Reason request);

    SaResult reports(Long pageNum, Long pageSize, String status);

    SaResult report(String reportId);

    SaResult resolveReport(String reportId, ContentReport request);

    SaResult storagePolicy();

    SaResult updateStoragePolicy(StoragePolicy request);

    SaResult backupPolicy();

    SaResult updateBackupPolicy(BackupPolicy request);

    SaResult backups(Long pageNum, Long pageSize);

    SaResult createBackup();

    SaResult restore(String backupId, RestoreRequest request);

    SaResult operation(String operationId);

    SaResult auditLogs(Long pageNum, Long pageSize, String userId, String type, String from, String to);

    SaResult settings();

    SaResult activityDefaults();

    SaResult updateSettings(Settings request);
}
