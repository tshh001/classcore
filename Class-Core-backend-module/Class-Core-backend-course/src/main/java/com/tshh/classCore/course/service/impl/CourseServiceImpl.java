package com.tshh.classCore.course.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.course.entity.dto.CourseDtos.*;
import com.tshh.classCore.course.service.CourseService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class CourseServiceImpl implements CourseService {
    @Override
    public SaResult courses(Long pageNum, Long pageSize, String keyword, String semester, String categoryId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult create(CourseInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult detail(String courseId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult update(String courseId, CourseInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult submitReview(String courseId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateJoinCode(String courseId, JoinCode request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult apply(JoinCode request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult myApplications(Long pageNum, Long pageSize) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult applications(String courseId, Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult reviewApplication(String courseId, String applicationId, Review request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult members(String courseId, Long pageNum, Long pageSize, String keyword) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult importMembers(String courseId, MultipartFile file) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult removeMember(String courseId, String userId) {
        throw new FeatureNotImplementedException();
    }
}
