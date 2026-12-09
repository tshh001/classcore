package com.tshh.classCore.course.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.course.entity.dto.CourseDtos.*;

/**
 * TODO: 维护课程审核状态、课程码及加入申请和成员关系。
 * 教师只能管理本人课程；学生审核通过后才能访问课程内部内容。
 */
public interface CourseService {
    SaResult courses(Long pageNum, Long pageSize, String keyword, String semester, String categoryId);

    SaResult create(CourseInput request);

    SaResult detail(String courseId);

    SaResult update(String courseId, CourseInput request);

    SaResult submitReview(String courseId);

    SaResult updateJoinCode(String courseId, JoinCode request);

    SaResult apply(JoinCode request);

    SaResult myApplications(Long pageNum, Long pageSize);

    SaResult applications(String courseId, Long pageNum, Long pageSize, String status);

    SaResult reviewApplication(String courseId, String applicationId, Review request);

    SaResult members(String courseId, Long pageNum, Long pageSize, String keyword);

    SaResult importMembers(String courseId, MultipartFile file);

    SaResult removeMember(String courseId, String userId);
}
