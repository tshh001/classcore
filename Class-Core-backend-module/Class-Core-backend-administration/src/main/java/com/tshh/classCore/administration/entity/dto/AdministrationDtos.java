package com.tshh.classCore.administration.entity.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class AdministrationDtos {
    private AdministrationDtos() {
    }

    public record Id(String id) {
    }

    public record User(String id,
                       String account,
                       String name,
                       List<String> roles,
                       Integer status,
                       String department,
                       String title,
                       String className,
                       String contact) {
    }

    public record UserCreate(String account, String name, String initialPassword, List<String> roles) {
    }

    public record UserUpdate(String name, String department, String title, String className, String contact) {
    }

    public record UserStatus(Integer status) {
    }

    public record PasswordReset(String newPassword) {
    }

    public record CatalogItem(String id, String name, Integer status, Integer sort) {
    }

    public record CatalogInput(String name, Integer status, Integer sort) {
    }

    public record Course(String id,
                         String name,
                         String semester,
                         String departmentId,
                         String categoryId,
                         String assessmentMethod,
                         String teacherId,
                         String status,
                         LocalDateTime createdAt) {
    }

    public record Review(String decision, String reason) {
    }

    public record Option(String id, String content) {
    }

    public record Question(String id,
                           String ownerId,
                           String scope,
                           String type,
                           String stem,
                           List<Option> options,
                           List<String> answer,
                           String analysis,
                           List<String> knowledgePointIds,
                           String reviewStatus) {
    }

    public record Announcement(String id,
                               String title,
                               String content,
                               String type,
                               Boolean pinned,
                               LocalDateTime startsAt,
                               LocalDateTime endsAt) {
    }

    public record AnnouncementInput(String title,
                                    String content,
                                    String type,
                                    Boolean pinned,
                                    LocalDateTime startsAt,
                                    LocalDateTime endsAt) {
    }

    public record Feedback(String id,
                           String submitterId,
                           String category,
                           String content,
                           String status,
                           String reply,
                           LocalDateTime createdAt) {
    }

    public record FeedbackUpdate(String status, String reply) {
    }

    public record Activity(String id, String courseId, String type, String title, String status) {
    }

    public record Reason(String reason) {
    }

    public record ContentReport(String id,
                                String targetType,
                                String targetId,
                                String reason,
                                String status,
                                LocalDateTime createdAt,
                                String context) {
    }

    public record Resolution(String action, String reason) {
    }

    public record StoragePolicy(Long maxFileBytes, List<String> allowedExtensions, Integer retentionDays) {
    }

    public record BackupPolicy(Boolean enabled, String cron, Integer retentionCount) {
    }

    public record Backup(String id, String status, LocalDateTime createdAt, LocalDateTime completedAt) {
    }

    public record BackupCreated(String id, String status) {
    }

    public record RestoreRequest(String confirmation) {
    }

    public record OperationCreated(String operationId, String status) {
    }

    public record Operation(String id,
                            String type,
                            String status,
                            String message,
                            LocalDateTime createdAt,
                            LocalDateTime completedAt) {
    }

    public record AuditLog(String id,
                           String userId,
                           String type,
                           String targetType,
                           String targetId,
                           String result,
                           LocalDateTime createdAt) {
    }

    public record Settings(Integer defaultActivityMinutes, Integer reminderMinutesBefore) {
    }

}
