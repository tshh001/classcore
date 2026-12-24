package com.tshh.classCore.course.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.course.entity.dto.CourseDtos.*;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseJoinApplication;
import com.tshh.classCore.course.service.CourseService;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 课程接口契约；实现时必须校验课程负责人或已审核的成员身份。
 */
@Tag(name = "课程与成员", description = "课程创建、审核、加入申请与成员管理")
@RestController
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;


    @GetMapping("/courses")
    public SaResult courses(@Valid @ModelAttribute PageEntity<?> pageBean,
                                     @RequestParam(value = "keyword", required = false) String keyword,
                                     @RequestParam(value = "semester", required = false) String semester,
                                     @RequestParam(value = "categoryId", required = false) String categoryId,
                                     @RequestParam(value = "courseCode", required = false) String courseCode) {
        return courseService.courses(pageBean.getPageNum(), pageBean.getPageSize(), keyword, semester, categoryId,
                courseCode);
    }

    @PostMapping(value = "/courses", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult create(@RequestBody Course request) {
        return courseService.create(request);
    }

    @GetMapping("/courses/{courseId}")
    public SaResult detail(@PathVariable("courseId") String courseId,
                           @RequestParam(value = "courseCode", required = false) String courseCode) {
        return courseService.detail(courseId, courseCode);
    }

    @PutMapping(value = "/courses/{courseId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult update(@PathVariable("courseId") String courseId, @RequestBody Course request) {
        return courseService.update(courseId, request);
    }

    @PostMapping("/courses/{courseId}/submit-review")
    public SaResult submitReview(@PathVariable("courseId") String courseId) {
        return courseService.submitReview(courseId);
    }

    @PostMapping("/courses/{courseId}/archive")
    public SaResult archive(@PathVariable("courseId") String courseId) {
        return courseService.archive(courseId);
    }

    @PostMapping("/courses/{courseId}/restore")
    public SaResult restore(@PathVariable("courseId") String courseId) {
        return courseService.restore(courseId);
    }

    @PutMapping("/courses/{courseId}/join-code")
    public SaResult refreshJoinCode(@PathVariable("courseId") String courseId) {
        return courseService.refreshJoinCode(courseId);
    }

    @PostMapping(value = "/course-join-applications", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult apply(@RequestBody JoinCode request) {
        return courseService.apply(request);
    }

    @GetMapping("/course-join-applications/mine")
    public SaResult myApplications(@Valid @ModelAttribute PageEntity<?> pageBean) {
        return courseService.myApplications(pageBean.getPageNum(), pageBean.getPageSize());
    }

    @DeleteMapping("/course-join-applications/{applicationId}")
    public SaResult withdrawApplication(@PathVariable("applicationId") String applicationId) {
        return courseService.withdrawApplication(applicationId);
    }

    @GetMapping("/courses/{courseId}/join-applications")
    public SaResult applications(@PathVariable("courseId") String courseId,
                                                      @Valid @ModelAttribute PageEntity<?> pageBean,
                                                      @RequestParam(value = "status", required = false) String status) {
        return courseService.applications(courseId, pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @PostMapping(value = "/courses/{courseId}/join-applications/{applicationId}/review", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult reviewApplication(@PathVariable("courseId") String courseId,
                                   @PathVariable("applicationId") String applicationId,
                                   @RequestBody CourseJoinApplication request) {
        return courseService.reviewApplication(courseId, applicationId, request);
    }

    @GetMapping("/courses/{courseId}/members")
    public SaResult members(@PathVariable("courseId") String courseId,
                                       @Valid @ModelAttribute PageEntity<?> pageBean,
                                       @RequestParam(value = "keyword", required = false) String keyword) {
        return courseService.members(courseId, pageBean.getPageNum(), pageBean.getPageSize(), keyword);
    }

    @PostMapping(value = "/courses/{courseId}/members/import", consumes = "multipart/form-data")
    public SaResult importMembers(@PathVariable("courseId") String courseId,
                                       @RequestPart("file") MultipartFile file) {
        return courseService.importMembers(courseId, file);
    }

    @DeleteMapping("/courses/{courseId}/members/{userId}")
    public SaResult removeMember(@PathVariable("courseId") String courseId, @PathVariable("userId") String userId) {
        return courseService.removeMember(courseId, userId);
    }

    @DeleteMapping("/courses/{courseId}/members/me")
    public SaResult leaveCourse(@PathVariable("courseId") String courseId) {
        return courseService.leaveCourse(courseId);
    }
}
