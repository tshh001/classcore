package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Answers;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Grades;
import com.tshh.classCore.assessment.mapper.*;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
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

class AssessmentIntegrityTest {
    @Test
    void answerSaveLocksAttemptRowBeforeCheckingAndWriting() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        Course course = new Course();
        course.setId("course");
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId("attempt");
        attempt.setQuizId("quiz");
        attempt.setUserId("student");
        attempt.setStatus("IN_PROGRESS");
        attempt.setDeadlineAt(LocalDateTime.now().plusMinutes(10));
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizQuestionMapper questionMapper = mock(QuizQuestionMapper.class);
        CourseMapper courseMapper = mock(CourseMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        AssessmentServiceImpl service = service(
                quizMapper, attemptMapper, mock(QuizAttemptAnswerMapper.class),
                courseMapper, questionMapper, memberMapper);
        when(attemptMapper.selectOne(any())).thenReturn(attempt);
        when(quizMapper.selectById("quiz")).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);
        when(memberMapper.selectCount(any())).thenReturn(1L);
        when(questionMapper.selectList(any())).thenReturn(List.of());

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student");
            var result = service.saveAnswers("attempt", new Answers(List.of()));
            assertEquals(200, result.getCode());
        }

        verify(attemptMapper).selectOne(argThat(wrapper -> wrapper.getSqlSegment().contains("FOR UPDATE")));
    }

    @Test
    void teacherCannotChangeGradesAfterPublication() {
        Quiz quiz = new Quiz();
        quiz.setId("quiz");
        quiz.setCourseId("course");
        quiz.setResultsPublished(true);
        Course course = new Course();
        course.setId("course");
        course.setTeacherId("teacher");
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId("attempt");
        attempt.setQuizId("quiz");
        attempt.setStatus("GRADED");
        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        QuizAttemptAnswerMapper answerMapper = mock(QuizAttemptAnswerMapper.class);
        CourseMapper courseMapper = mock(CourseMapper.class);
        AssessmentServiceImpl service = service(
                quizMapper, attemptMapper, answerMapper, courseMapper, mock(QuizQuestionMapper.class));
        when(attemptMapper.selectOne(any())).thenReturn(attempt);
        when(quizMapper.selectOne(any())).thenReturn(quiz);
        when(courseMapper.selectById("course")).thenReturn(course);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher");
            var result = service.grade("attempt", new Grades(List.of()));
            assertNotEquals(200, result.getCode());
        }

        verify(answerMapper, never()).update(any(), any());
    }

    private AssessmentServiceImpl service(QuizMapper quizMapper, QuizAttemptMapper attemptMapper,
                                          QuizAttemptAnswerMapper answerMapper) {
        return service(quizMapper, attemptMapper, answerMapper,
                mock(CourseMapper.class), mock(QuizQuestionMapper.class));
    }

    private AssessmentServiceImpl service(QuizMapper quizMapper, QuizAttemptMapper attemptMapper,
                                          QuizAttemptAnswerMapper answerMapper, CourseMapper courseMapper) {
        return service(quizMapper, attemptMapper, answerMapper, courseMapper, mock(QuizQuestionMapper.class));
    }

    private AssessmentServiceImpl service(QuizMapper quizMapper, QuizAttemptMapper attemptMapper,
                                          QuizAttemptAnswerMapper answerMapper, CourseMapper courseMapper,
                                          QuizQuestionMapper questionMapper) {
        return service(quizMapper, attemptMapper, answerMapper, courseMapper, questionMapper,
                mock(CourseMemberMapper.class));
    }

    private AssessmentServiceImpl service(QuizMapper quizMapper, QuizAttemptMapper attemptMapper,
                                          QuizAttemptAnswerMapper answerMapper, CourseMapper courseMapper,
                                          QuizQuestionMapper questionMapper, CourseMemberMapper memberMapper) {
        return new AssessmentServiceImpl(
                mock(KnowledgePointMapper.class), mock(QuestionMapper.class), mock(QuestionOptionMapper.class),
                mock(QuestionKnowledgePointMapper.class), mock(PaperMapper.class), mock(PaperQuestionMapper.class),
                quizMapper, questionMapper, attemptMapper, answerMapper, courseMapper,
                memberMapper, mock(NotificationService.class), mock(SysUserMapper.class),
                new ObjectMapper(), mock(JdbcTemplate.class));
    }
}
