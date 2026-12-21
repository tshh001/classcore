package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.mapper.KnowledgePointMapper;
import com.tshh.classCore.assessment.mapper.PaperMapper;
import com.tshh.classCore.assessment.mapper.PaperQuestionMapper;
import com.tshh.classCore.assessment.mapper.QuestionKnowledgePointMapper;
import com.tshh.classCore.assessment.mapper.QuestionMapper;
import com.tshh.classCore.assessment.mapper.QuestionOptionMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptAnswerMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Option;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.QuestionInput;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class AssessmentServiceImplAuthorizationTest {
    @Test
    void studentCannotListQuestionBank() {
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        AssessmentServiceImpl service = new AssessmentServiceImpl(
                mock(KnowledgePointMapper.class),
                questionMapper,
                mock(QuestionOptionMapper.class),
                mock(QuestionKnowledgePointMapper.class),
                mock(PaperMapper.class),
                mock(PaperQuestionMapper.class),
                mock(QuizMapper.class),
                mock(QuizQuestionMapper.class),
                mock(QuizAttemptMapper.class),
                mock(QuizAttemptAnswerMapper.class),
                mock(CourseMapper.class),
                mock(CourseMemberMapper.class),
                mock(NotificationService.class),
                mock(SysUserMapper.class),
                new ObjectMapper(),
                mock(JdbcTemplate.class));

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            var result = service.questions(1L, 20L, null, null, null, null);

            assertNotEquals(200, result.getCode());
        }

        verify(questionMapper, never()).selectPage(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void editingSharedQuestionReturnsItToPendingReview() {
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        QuestionOptionMapper optionMapper = mock(QuestionOptionMapper.class);
        QuestionKnowledgePointMapper knowledgePointMapper = mock(QuestionKnowledgePointMapper.class);
        Question question = new Question();
        question.setId("question-id");
        question.setOwnerId("teacher");
        question.setScope("SHARED");
        question.setReviewStatus("APPROVED");
        org.mockito.Mockito.when(questionMapper.selectById("question-id")).thenReturn(question);
        org.mockito.Mockito.when(questionMapper.updateById(question)).thenReturn(1);
        AssessmentServiceImpl service = new AssessmentServiceImpl(
                mock(KnowledgePointMapper.class), questionMapper, optionMapper, knowledgePointMapper,
                mock(PaperMapper.class), mock(PaperQuestionMapper.class), mock(QuizMapper.class),
                mock(QuizQuestionMapper.class), mock(QuizAttemptMapper.class),
                mock(QuizAttemptAnswerMapper.class), mock(CourseMapper.class), mock(CourseMemberMapper.class),
                mock(NotificationService.class), mock(SysUserMapper.class), new ObjectMapper(),
                mock(JdbcTemplate.class));
        QuestionInput request = new QuestionInput(null, "SINGLE", "Updated stem",
                java.util.List.of(new Option("A", "A"), new Option("B", "B")),
                java.util.List.of("A"), null, java.util.List.of());

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher");

            var result = service.updateQuestion("question-id", request);

            assertEquals(200, result.getCode());
        }

        assertEquals("PENDING", question.getReviewStatus());
        org.mockito.Mockito.verify(questionMapper).updateById(question);
    }

    @Test
    void approvedSharedQuestionCannotBeResubmittedForReview() {
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        Question question = new Question();
        question.setId("question-id");
        question.setOwnerId("teacher");
        question.setScope("SHARED");
        question.setReviewStatus("APPROVED");
        org.mockito.Mockito.when(questionMapper.selectById("question-id")).thenReturn(question);
        AssessmentServiceImpl service = new AssessmentServiceImpl(
                mock(KnowledgePointMapper.class), questionMapper, mock(QuestionOptionMapper.class),
                mock(QuestionKnowledgePointMapper.class), mock(PaperMapper.class), mock(PaperQuestionMapper.class),
                mock(QuizMapper.class), mock(QuizQuestionMapper.class), mock(QuizAttemptMapper.class),
                mock(QuizAttemptAnswerMapper.class), mock(CourseMapper.class), mock(CourseMemberMapper.class),
                mock(NotificationService.class), mock(SysUserMapper.class), new ObjectMapper(),
                mock(JdbcTemplate.class));

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher");

            var result = service.submitShareReview("question-id");

            assertNotEquals(200, result.getCode());
        }

        verify(questionMapper, never()).updateById(question);
    }
}
