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
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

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
}
