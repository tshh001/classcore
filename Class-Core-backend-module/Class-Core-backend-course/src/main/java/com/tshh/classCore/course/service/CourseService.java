package com.tshh.classCore.course.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.course.entity.dto.CourseDtos.*;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseJoinApplication;

/**
 * 课程、审核、邀请码、加入申请和成员关系业务。
 * 教师只能管理本人课程；学生审核通过后才能访问课程内部内容。
 */
public interface CourseService {
    SaResult courses(Long pageNum, Long pageSize, String keyword, String semester, String categoryId, String courseCode);

    SaResult create(Course request);

    SaResult detail(String courseId);

    SaResult detail(String courseId, String courseCode);

    SaResult update(String courseId, Course request);

    SaResult submitReview(String courseId);

    SaResult archive(String courseId);

    SaResult restore(String courseId);

    SaResult refreshJoinCode(String courseId);

    SaResult apply(JoinCode request);

    SaResult myApplications(Long pageNum, Long pageSize);

    SaResult withdrawApplication(String applicationId);

    SaResult applications(String courseId, Long pageNum, Long pageSize, String status);

    SaResult reviewApplication(String courseId, String applicationId, CourseJoinApplication request);

    SaResult members(String courseId, Long pageNum, Long pageSize, String keyword);

    SaResult importMembers(String courseId, MultipartFile file);

    SaResult removeMember(String courseId, String userId);

    SaResult leaveCourse(String courseId);
}
