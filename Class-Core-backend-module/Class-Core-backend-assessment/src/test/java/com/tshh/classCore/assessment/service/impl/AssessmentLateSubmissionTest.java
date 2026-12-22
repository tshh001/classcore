package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.LateSubmission;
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
import static org.mockito.Mockito.*;

class AssessmentLateSubmissionTest {
    @Test
    void activeAttemptRemainsAvailableIfTeacherClosesLateSubmission() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("ENDED");
        quiz.setResultsPublished(false);
        quiz.setAllowLateSubmission(false);

        Course course = new Course();
        course.setId("course");

        QuizAttempt active = new QuizAttempt();
        active.setId("attempt");
        active.setQuizId("quiz");
        active.setUserId("student");
        active.setAttemptNo(1);
        active.setStartedAt(java.time.LocalDateTime.now());
        active.setDeadlineAt(java.time.LocalDateTime.now().plusMinutes(20));
        active.setStatus("IN_PROGRESS");

        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        QuizQuestionMapper questionMapper = mock(QuizQuestionMapper.class);
        AssessmentServiceImpl service = service(quizMapper, attemptMapper, memberMapper, questionMapper);
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(memberMapper.selectCount(any())).thenReturn(1L);
        when(attemptMapper.selectList(any())).thenReturn(List.of(active));
        when(questionMapper.selectList(any())).thenReturn(List.of());

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(() -> StpUtil.getLoginIdAsString()).thenReturn("student");
            var result = service.startAttempt("quiz");
            assertEquals(200, result.getCode());
        }

        verify(attemptMapper, never()).insert(any(QuizAttempt.class));
    }

    @Test
    void studentCanStartAttemptForEndedQuizWhenLateSubmissionIsEnabled() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("ENDED");
        quiz.setResultsPublished(false);
        quiz.setAllowLateSubmission(true);

        Course course = new Course();
        course.setId("course");

        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        QuizQuestionMapper questionMapper = mock(QuizQuestionMapper.class);
        AssessmentServiceImpl service = service(quizMapper, attemptMapper, memberMapper, questionMapper);
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(memberMapper.selectCount(any())).thenReturn(1L);
        when(attemptMapper.selectList(any())).thenReturn(List.of());
        when(questionMapper.selectList(any())).thenReturn(List.of());
        when(attemptMapper.insert(any(QuizAttempt.class))).thenReturn(1);
        when(quizMapper.updateById(quiz)).thenReturn(1);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(() -> StpUtil.getLoginIdAsString()).thenReturn("student");

            var result = service.startAttempt("quiz");

            assertEquals(200, result.getCode());
        }

        verify(attemptMapper).insert(any(QuizAttempt.class));
        verify(quizMapper, never()).updateById(any(Quiz.class));
    }

    @Test
    void lateSubmissionAllowsOneAdditionalAttemptBeyondConfiguredLimit() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("ENDED");
        quiz.setResultsPublished(false);
        quiz.setAllowLateSubmission(true);
        quiz.setMaxAttempts(1);
        Course course = new Course();
        course.setId("course");
        QuizAttempt prior = new QuizAttempt();
        prior.setId("prior");
        prior.setQuizId("quiz");
        prior.setUserId("student");
        prior.setAttemptNo(1);
        prior.setStatus("SUBMITTED");

        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        QuizQuestionMapper questionMapper = mock(QuizQuestionMapper.class);
        AssessmentServiceImpl service = service(quizMapper, attemptMapper, memberMapper, questionMapper);
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(memberMapper.selectCount(any())).thenReturn(1L);
        when(attemptMapper.selectList(any())).thenReturn(List.of(prior));
        when(questionMapper.selectList(any())).thenReturn(List.of());
        when(attemptMapper.insert(any(QuizAttempt.class))).thenReturn(1);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(() -> StpUtil.getLoginIdAsString()).thenReturn("student");
            var result = service.startAttempt("quiz");
            assertEquals(200, result.getCode());
        }

        org.mockito.ArgumentCaptor<QuizAttempt> attemptCaptor =
                org.mockito.ArgumentCaptor.forClass(QuizAttempt.class);
        verify(attemptMapper).insert(attemptCaptor.capture());
        assertEquals(2, attemptCaptor.getValue().getAttemptNo());
    }

    @Test
    void endedQuizDoesNotAcceptAttemptWhenLateSubmissionIsDisabled() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("ENDED");
        quiz.setResultsPublished(false);
        quiz.setAllowLateSubmission(false);

        Course course = new Course();
        course.setId("course");

        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        AssessmentServiceImpl service = service(quizMapper, attemptMapper, memberMapper, mock(QuizQuestionMapper.class));
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(memberMapper.selectCount(any())).thenReturn(1L);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(() -> StpUtil.getLoginIdAsString()).thenReturn("student");
            var result = service.startAttempt("quiz");
            assertNotEquals(200, result.getCode());
        }

        verify(attemptMapper, never()).insert(any(QuizAttempt.class));
    }

    @Test
    void teacherCanFinalizeLingeringAttemptAfterEndedQuiz() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("ENDED");
        quiz.setResultsPublished(false);
        Course course = new Course();
        course.setId("course");
        course.setTeacherId("teacher");
        QuizAttempt active = new QuizAttempt();
        active.setId("attempt");
        active.setQuizId("quiz");
        active.setUserId("student");
        active.setAttemptNo(1);
        active.setStartedAt(java.time.LocalDateTime.now());
        active.setDeadlineAt(java.time.LocalDateTime.now().plusYears(100));
        active.setStatus("IN_PROGRESS");

        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        QuizQuestionMapper questionMapper = mock(QuizQuestionMapper.class);
        AssessmentServiceImpl service = service(quizMapper, attemptMapper, mock(CourseMemberMapper.class), questionMapper);
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(attemptMapper.selectList(any())).thenReturn(List.of(active));
        when(attemptMapper.update(isNull(), any())).thenReturn(1);
        when(questionMapper.selectList(any())).thenReturn(List.of());

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.getLoginIdAsString()).thenReturn("teacher");

            var result = service.endQuiz("quiz");

            assertEquals(200, result.getCode());
        }

        assertEquals("SUBMITTED", active.getStatus());
        verify(attemptMapper).update(isNull(), any());
        verify(quizMapper, never()).updateById(quiz);
    }

    @Test
    void lateSubmissionCannotBeChangedWhileQuizIsDraft() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("DRAFT");
        Course course = new Course();
        course.setId("course");
        course.setTeacherId("teacher");
        QuizMapper quizMapper = mock(QuizMapper.class);
        AssessmentServiceImpl service = service(
                quizMapper, mock(QuizAttemptMapper.class), mock(CourseMemberMapper.class),
                mock(QuizQuestionMapper.class));
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.getLoginIdAsString()).thenReturn("teacher");

            var result = service.updateLateSubmission("quiz", new LateSubmission(true));

            assertNotEquals(200, result.getCode());
        }

        verify(quizMapper, never()).updateById(any(Quiz.class));
    }

    @Test
    void removedStudentCannotResumeOrStartAnAttempt() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setStatus("IN_PROGRESS");
        Course course = new Course();
        course.setId("course");
        QuizAttempt active = new QuizAttempt();
        active.setId("attempt");
        active.setQuizId("quiz");
        active.setUserId("student");
        active.setAttemptNo(1);
        active.setStatus("IN_PROGRESS");
        active.setDeadlineAt(java.time.LocalDateTime.now().plusMinutes(20));
        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        AssessmentServiceImpl service = service(
                quizMapper, attemptMapper, memberMapper, mock(QuizQuestionMapper.class));
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(attemptMapper.selectList(any())).thenReturn(List.of(active), List.of());

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student");

            var result = service.startAttempt("quiz");
            var nextResult = service.startAttempt("quiz");

            assertNotEquals(200, result.getCode());
            assertNotEquals(200, nextResult.getCode());
        }

        verify(memberMapper, times(2)).selectCount(any());
        verify(attemptMapper, never()).selectList(any());
        verify(attemptMapper, never()).insert(any(QuizAttempt.class));
    }

    private final CourseMapper courseMapper = mock(CourseMapper.class);

    private AssessmentServiceImpl service(QuizMapper quizMapper, QuizAttemptMapper attemptMapper,
                                          CourseMemberMapper memberMapper, QuizQuestionMapper questionMapper) {
        return new AssessmentServiceImpl(
                mock(KnowledgePointMapper.class), mock(QuestionMapper.class), mock(QuestionOptionMapper.class),
                mock(QuestionKnowledgePointMapper.class), mock(PaperMapper.class), mock(PaperQuestionMapper.class),
                quizMapper, questionMapper, attemptMapper, mock(QuizAttemptAnswerMapper.class),
                courseMapper, memberMapper, mock(NotificationService.class), mock(SysUserMapper.class),
                new ObjectMapper(), mock(JdbcTemplate.class));
    }
}
