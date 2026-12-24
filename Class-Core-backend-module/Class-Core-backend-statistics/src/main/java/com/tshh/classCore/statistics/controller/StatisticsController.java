package com.tshh.classCore.statistics.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import com.tshh.classCore.statistics.entity.dto.StatisticsDtos.*;
import com.tshh.classCore.statistics.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

/**
 * 统计接口契约；实现时必须限制课程及个人数据范围。
 */
@Tag(name = "统计", description = "测验统计、课程统计、个人学习记录与平台概览")
@RestController
@RequiredArgsConstructor
public class StatisticsController {
    private final StatisticsService statisticsService;


    @GetMapping("/quizzes/{quizId}/statistics")
    public SaResult quiz(@PathVariable("quizId") String quizId) {
        return statisticsService.quiz(quizId);
    }

    @GetMapping("/courses/{courseId}/statistics")
    public SaResult course(@PathVariable("courseId") String courseId) {
        return statisticsService.course(courseId);
    }

    @GetMapping("/courses/{courseId}/learning-records/mine")
    public SaResult learningRecords(@PathVariable("courseId") String courseId) {
        return statisticsService.learningRecords(courseId);
    }

    @GetMapping("/admin/statistics/overview")
    public SaResult overview(@RequestParam(value = "semester", required = false) String semester,
                              @RequestParam(value = "departmentId", required = false) String departmentId) {
        return statisticsService.overview(semester, departmentId);
    }
}
