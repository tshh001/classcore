package com.tshh.classCore.administration.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.*;
import com.tshh.classCore.administration.service.AdministrationService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class AdministrationServiceImpl implements AdministrationService {
    @Override
    public SaResult users(Long pageNum, Long pageSize, String account, String name, String role, Integer status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createUser(UserCreate request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateUser(String userId, UserUpdate request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateUserStatus(String userId, UserStatus request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult resetPassword(String userId, PasswordReset request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult catalog(String kind) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createCatalogItem(String kind, CatalogInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateCatalogItem(String kind, String itemId, CatalogInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult courseReviews(Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult reviewCourse(String courseId, Review request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult questionReviews(Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult reviewQuestion(String questionId, Review request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult announcements(Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createAnnouncement(AnnouncementInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateAnnouncement(String announcementId, AnnouncementInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult deleteAnnouncement(String announcementId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult feedback(Long pageNum, Long pageSize, String status, String category) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateFeedback(String feedbackId, FeedbackUpdate request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult activities(Long pageNum, Long pageSize, String courseId, String type, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult closeActivity(String type, String activityId, Reason request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult reports(Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult report(String reportId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult resolveReport(String reportId, Resolution request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult storagePolicy() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateStoragePolicy(StoragePolicy request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult backupPolicy() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateBackupPolicy(BackupPolicy request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult backups(Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createBackup() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult restore(String backupId, RestoreRequest request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult operation(String operationId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult auditLogs(Long pageNum, Long pageSize, String userId, String type, String from, String to) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult settings() {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateSettings(Settings request) {
        throw new FeatureNotImplementedException();
    }
}
