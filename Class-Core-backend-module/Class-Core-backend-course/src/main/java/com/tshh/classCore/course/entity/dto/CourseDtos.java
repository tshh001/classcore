package com.tshh.classCore.course.entity.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class CourseDtos {
    private CourseDtos() {}

    public record Id(String id) {}
    public record Course(String id,
                         String name,
                         String courseNo,
                         String majorCode,
                         String classId,
                         String classNumber,
                         String semester,
                         String departmentId,
                         String categoryId,
                         String assessmentMethod,
                         String teacherId,
                         String teacherName,
                         String teacherDepartment,
                         String teacherTitle,
                         String teacherContact,
                         String status,
                         String joinCode,
                         LocalDateTime createdAt,
                         String reviewReason) {}
    public record JoinCode(String joinCode) {}
    public record JoinApplication(String id,
                                  String courseId,
                                  String courseName,
                                  String classNumber,
                                  String userId,
                                  String applicantName,
                                  String status,
                                  String reason,
                                  LocalDateTime createdAt,
                                  LocalDateTime reviewedAt) {}
    public record Member(String userId, String name, LocalDateTime joinedAt, String status) {}
    public record ImportError(int row, String account, String reason) {}
    public record ImportResult(int successCount, List<ImportError> failed) {}

}
