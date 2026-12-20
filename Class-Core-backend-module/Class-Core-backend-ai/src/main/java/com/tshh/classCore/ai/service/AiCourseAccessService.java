package com.tshh.classCore.ai.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiCourseAccessService {
    private static final String ACTIVE_MEMBER = "ACTIVE";

    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;

    public Course requireAccess(String courseId) {
        requireSupportedRole();
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("课程不存在");
        }
        String userId = StpUtil.getLoginIdAsString();
        if (StpUtil.hasRole("teacher") && userId.equals(course.getTeacherId())) {
            return course;
        }
        if (StpUtil.hasRole("student") && memberMapper.selectOne(new QueryWrapper<CourseMember>()
                .eq("course_id", courseId)
                .eq("user_id", userId)
                .eq("status", ACTIVE_MEMBER)
                .last("LIMIT 1")) != null) {
            return course;
        }
        throw new SecurityException("无权使用该课程的 AI 功能");
    }

    public Course requireTeacher(String courseId) {
        requireSupportedRole();
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("课程不存在");
        }
        if (!StpUtil.hasRole("teacher")
                || !StpUtil.getLoginIdAsString().equals(course.getTeacherId())) {
            throw new SecurityException("只有课程负责人可以使用此 AI 功能");
        }
        return course;
    }

    public void requireStudent() {
        requireSupportedRole();
        if (!StpUtil.hasRole("student")) {
            throw new SecurityException("只有学生可以使用测验 AI 辅助");
        }
    }

    private void requireSupportedRole() {
        if (StpUtil.hasRole("admin") || !StpUtil.hasRole("teacher") && !StpUtil.hasRole("student")) {
            throw new SecurityException("管理员不开放 AI 学习功能");
        }
    }
}
