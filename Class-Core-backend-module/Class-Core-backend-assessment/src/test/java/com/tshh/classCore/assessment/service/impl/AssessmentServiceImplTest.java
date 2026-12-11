package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.AttemptDetail;
import com.tshh.classCore.assessment.mapper.*;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.auth.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class AssessmentServiceImplTest {
    @Test
    void myAttemptHidesScoresUntilResultsArePublished() {
        QuizAttemptMapper attemptMapper = mock(QuizAttemptMapper.class);
        QuizAttemptAnswerMapper answerMapper = mock(QuizAttemptAnswerMapper.class);
        QuizMapper quizMapper = mock(QuizMapper.class);
        QuizQuestionMapper quizQuestionMapper = mock(QuizQuestionMapper.class);
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId("attempt-1");
        attempt.setQuizId("quiz-1");
        attempt.setUserId("student-1");
        attempt.setObjectiveScore(new BigDecimal("8"));
        attempt.setTotalScore(new BigDecimal("10"));
        Quiz quiz = new Quiz();
        quiz.setId("quiz-1");
        quiz.setResultsPublished(false);
        when(attemptMapper.selectById("attempt-1")).thenReturn(attempt);
        when(answerMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of());
        when(quizMapper.selectById("quiz-1")).thenReturn(quiz);
        when(quizQuestionMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of());
        AssessmentServiceImpl service = new AssessmentServiceImpl(
                mock(KnowledgePointMapper.class), mock(QuestionMapper.class),
                mock(QuestionOptionMapper.class), mock(QuestionKnowledgePointMapper.class),
                mock(PaperMapper.class), mock(PaperQuestionMapper.class), quizMapper,
                quizQuestionMapper, attemptMapper, answerMapper,
                mock(CourseMapper.class), mock(CourseMemberMapper.class),
                mock(SysUserMapper.class), new ObjectMapper(), mock(org.springframework.jdbc.core.JdbcTemplate.class));

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-1");

            SaResult response = service.myAttempt("attempt-1");

            AttemptDetail detail = assertInstanceOf(AttemptDetail.class, response.get("data"));
            assertNull(detail.attempt().objectiveScore());
            assertNull(detail.attempt().totalScore());
        }
    }
}
