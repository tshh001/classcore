package com.tshh.classCore.administration.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.*;

/**
 * 平台审核、内容治理和系统参数管理，并记录关键操作。
 * 备份与恢复作为异步系统操作执行，并通过操作记录查询状态。
 */
public interface AdministrationService {
    SaResult users(Long pageNum, Long pageSize, String account, String name, String role, Integer status);

    SaResult createUser(UserCreate request);

    SaResult updateUser(String userId, UserUpdate request);

    SaResult updateUserStatus(String userId, UserStatus request);

    SaResult resetPassword(String userId, PasswordReset request);

    SaResult catalog(String kind);

    SaResult createCatalogItem(String kind, CatalogInput request);

    SaResult updateCatalogItem(String kind, String itemId, CatalogInput request);

    SaResult courseReviews(Long pageNum, Long pageSize, String status);

    SaResult reviewCourse(String courseId, Review request);

    SaResult questionReviews(Long pageNum, Long pageSize, String status);

    SaResult reviewQuestion(String questionId, Review request);

    SaResult announcements(Long pageNum, Long pageSize);

    SaResult createAnnouncement(AnnouncementInput request);

    SaResult updateAnnouncement(String announcementId, AnnouncementInput request);

    SaResult deleteAnnouncement(String announcementId);

    SaResult feedback(Long pageNum, Long pageSize, String status, String category);

    SaResult updateFeedback(String feedbackId, FeedbackUpdate request);

    SaResult activities(Long pageNum, Long pageSize, String courseId, String type, String status);

    SaResult closeActivity(String type, String activityId, Reason request);

    SaResult reports(Long pageNum, Long pageSize, String status);

    SaResult report(String reportId);

    SaResult resolveReport(String reportId, Resolution request);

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

    SaResult updateSettings(Settings request);
}
