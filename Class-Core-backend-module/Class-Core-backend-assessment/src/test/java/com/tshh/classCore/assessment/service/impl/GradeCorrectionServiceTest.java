package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.GradeCorrectionItem;
import com.tshh.classCore.assessment.entity.GradeCorrectionRequest;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.QuizAttemptAnswer;
import com.tshh.classCore.assessment.entity.QuizQuestion;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Grade;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Grades;
import com.tshh.classCore.assessment.mapper.*;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GradeCorrectionServiceTest {
    @Test
    void teacherCorrectionPersistsBeforeAndAfterValuesAndRecomputesTotal() {
        Fixture fixture = fixture();
        when(fixture.requestMapper.selectOne(any())).thenReturn(fixture.request);
        when(fixture.attemptMapper.selectOne(any())).thenReturn(fixture.attempt);
        when(fixture.quizMapper.selectOne(any())).thenReturn(fixture.quiz);
        when(fixture.courseMapper.selectById("course-id")).thenReturn(fixture.course);
        when(fixture.quizQuestionMapper.selectList(any())).thenReturn(List.of(fixture.question));
        when(fixture.answerMapper.selectList(any())).thenReturn(List.of(fixture.answer));
        when(fixture.answerMapper.update(any(), any())).thenReturn(1);
        when(fixture.attemptMapper.updateById(fixture.attempt)).thenReturn(1);
        when(fixture.requestMapper.updateById(fixture.request)).thenReturn(1);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            var result = fixture.service.apply("request-id",
                    new Grades(List.of(new Grade("source-question", new BigDecimal("8"), "更正后评语"))));

            assertEquals(200, result.getCode());
        }

        assertEquals(new BigDecimal("9"), fixture.attempt.getTotalScore());
        assertEquals("COMPLETED", fixture.request.getStatus());
        assertEquals("teacher-id", fixture.request.getCompletedByTeacherId());
        org.mockito.ArgumentCaptor<GradeCorrectionItem> itemCaptor =
                org.mockito.ArgumentCaptor.forClass(GradeCorrectionItem.class);
        verify(fixture.itemMapper).insert(itemCaptor.capture());
        GradeCorrectionItem item = itemCaptor.getValue();
        assertEquals("request-id", item.getRequestId());
        assertEquals(new BigDecimal("3"), item.getOldScore());
        assertEquals(new BigDecimal("8"), item.getNewScore());
        assertEquals("原评语", item.getOldComment());
        assertEquals("更正后评语", item.getNewComment());
        verify(fixture.answerMapper).update(any(), argThat(wrapper ->
                wrapper.getSqlSet().contains("score")
                        && wrapper.getSqlSet().contains("comment")));
        verify(fixture.notificationService).notifyUser(
                "student-id", "GRADE_CORRECTION", "测验成绩已更正",
                "教师已完成成绩更正，请查看更新后的测验成绩。", "/pages/quiz-list?courseId=course-id");
    }

    @Test
    void nonAssignedTeacherCannotApplyCorrection() {
        Fixture fixture = fixture();
        when(fixture.requestMapper.selectOne(any())).thenReturn(fixture.request);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("other-teacher");

            var result = fixture.service.apply("request-id",
                    new Grades(List.of(new Grade("source-question", new BigDecimal("8"), null))));

            assertNotEquals(200, result.getCode());
        }

        verify(fixture.answerMapper, never()).update(any(), any());
        verify(fixture.itemMapper, never()).insert(any(GradeCorrectionItem.class));
    }

    private Fixture fixture() {
        GradeCorrectionRequestMapper requestMapper = mock(GradeCorrectionRequestMapper.class);
        GradeCorrectionItemMapper itemMapper = mock(GradeCorrectionItemMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizQuestionMapper quizQuestionMapper = mock(QuizQuestionMapper.class);
        QuizAttemptAnswerMapper answerMapper = mock(QuizAttemptAnswerMapper.class);
        CourseMapper courseMapper = mock(CourseMapper.class);
        NotificationService notificationService = mock(NotificationService.class);

        GradeCorrectionRequest request = new GradeCorrectionRequest();
        request.setId("request-id");
        request.setAttemptId("attempt-id");
        request.setQuizId("quiz-id");
        request.setTeacherId("teacher-id");
        request.setStatus("PENDING");

        QuizAttempt attempt = new QuizAttempt();
        attempt.setId("attempt-id");
        attempt.setQuizId("quiz-id");
        attempt.setUserId("student-id");
        attempt.setStatus("GRADED");
        attempt.setObjectiveScore(new BigDecimal("1"));
        attempt.setTotalScore(new BigDecimal("4"));

        Quiz quiz = new Quiz();
        quiz.setId("quiz-id");
        quiz.setCourseId("course-id");
        quiz.setTitle("随堂测验");
        quiz.setResultsPublished(true);

        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");

        QuizQuestion question = new QuizQuestion();
        question.setId("snapshot-question");
        question.setQuestionId("source-question");
        question.setQuizId("quiz-id");
        question.setType("SUBJECTIVE");
        question.setScore(new BigDecimal("10"));

        QuizAttemptAnswer answer = new QuizAttemptAnswer();
        answer.setAttemptId("attempt-id");
        answer.setQuizQuestionId("snapshot-question");
        answer.setScore(new BigDecimal("3"));
        answer.setComment("原评语");
        answer.setGradingStatus("TEACHER_GRADED");

        GradeCorrectionService service = new GradeCorrectionService(requestMapper, itemMapper, attemptMapper,
                quizMapper, quizQuestionMapper, answerMapper, courseMapper, mock(SysUserMapper.class),
                notificationService);
        return new Fixture(service, requestMapper, itemMapper, attemptMapper, quizMapper, quizQuestionMapper,
                answerMapper, courseMapper, notificationService, request, attempt, quiz, course, question, answer);
    }

    private record Fixture(
            GradeCorrectionService service,
            GradeCorrectionRequestMapper requestMapper,
            GradeCorrectionItemMapper itemMapper,
            QuizAttemptMapper attemptMapper,
            QuizMapper quizMapper,
            QuizQuestionMapper quizQuestionMapper,
            QuizAttemptAnswerMapper answerMapper,
            CourseMapper courseMapper,
            NotificationService notificationService,
            GradeCorrectionRequest request,
            QuizAttempt attempt,
            Quiz quiz,
            Course course,
            QuizQuestion question,
            QuizAttemptAnswer answer) {}
}
