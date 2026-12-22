package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.KnowledgePoint;
import com.tshh.classCore.assessment.entity.QuestionKnowledgePoint;
import com.tshh.classCore.assessment.mapper.*;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AssessmentKnowledgePointTest {
    @Test
    void filteringByKnowledgePointRestrictsQuestionsToLinkedIds() {
        KnowledgePoint point = new KnowledgePoint();
        point.setId("point-id");
        point.setCourseId("course-id");
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        QuestionKnowledgePoint link = new QuestionKnowledgePoint();
        link.setQuestionId("question-id");
        Page<com.tshh.classCore.assessment.entity.Question> page = new Page<>(1, 20);
        KnowledgePointMapper pointMapper = mock(KnowledgePointMapper.class);
        QuestionKnowledgePointMapper linkMapper = mock(QuestionKnowledgePointMapper.class);
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        when(pointMapper.selectById("point-id")).thenReturn(point);
        when(linkMapper.selectList(any())).thenReturn(List.of(link));
        when(questionMapper.selectPage(any(IPage.class), any())).thenReturn(page);
        AssessmentServiceImpl service = service(pointMapper, questionMapper, linkMapper, course);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            var result = service.questions(1L, 20L, "course-id", null, "point-id", null);

            assertEquals(200, result.getCode());
        }

        verify(questionMapper).selectPage(any(IPage.class),
                org.mockito.ArgumentMatchers.argThat(wrapper -> wrapper.getSqlSegment().contains("IN")));
    }

    @Test
    void knowledgePointWithChildrenCannotBeDeleted() {
        KnowledgePoint point = new KnowledgePoint();
        point.setId("point-id");
        point.setCourseId("course-id");
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        KnowledgePointMapper pointMapper = mock(KnowledgePointMapper.class);
        when(pointMapper.selectById("point-id")).thenReturn(point);
        when(pointMapper.selectCount(any())).thenReturn(1L);
        AssessmentServiceImpl service = service(pointMapper, mock(QuestionMapper.class),
                mock(QuestionKnowledgePointMapper.class), course);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            var result = service.deleteKnowledgePoint("point-id");

            assertNotEquals(200, result.getCode());
        }

        verify(pointMapper, never()).deleteById("point-id");
    }

    private AssessmentServiceImpl service(KnowledgePointMapper pointMapper, QuestionMapper questionMapper,
                                          QuestionKnowledgePointMapper linkMapper, Course course) {
        CourseMapper courseMapper = mock(CourseMapper.class);
        when(courseMapper.selectById("course-id")).thenReturn(course);
        return new AssessmentServiceImpl(
                pointMapper, questionMapper, mock(QuestionOptionMapper.class), linkMapper,
                mock(PaperMapper.class), mock(PaperQuestionMapper.class), mock(QuizMapper.class),
                mock(QuizQuestionMapper.class), mock(QuizAttemptMapper.class),
                mock(QuizAttemptAnswerMapper.class), courseMapper, mock(CourseMemberMapper.class),
                mock(NotificationService.class), mock(SysUserMapper.class), new ObjectMapper(),
                mock(JdbcTemplate.class));
    }
}
