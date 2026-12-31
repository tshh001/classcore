package com.tshh.classCore.ai.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.ai.entity.dto.AiDtos;
import com.tshh.classCore.ai.provider.AiGateway;
import com.tshh.classCore.ai.provider.AiPrompt;
import com.tshh.classCore.ai.provider.AiResult;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LearningAiImageQuestionTest {
    @Test
    void imageAloneIsSentForQuestionRecognitionAndStepByStepSolving() {
        AiGateway gateway = mock(AiGateway.class);
        AiCourseAccessService accessService = mock(AiCourseAccessService.class);
        Course course = mock(Course.class);
        when(accessService.requireAccess("course-1")).thenReturn(course);
        when(course.getId()).thenReturn("course-1");
        when(gateway.complete(any(AiPrompt.class))).thenReturn(new AiResult("识别结果与解题过程", "test"));
        LearningAiService service = createService(gateway, accessService);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            SaResult response = service.answer(new AiDtos.AnswerRequest(
                    "course-1", "", "AQID", "image/png", false));

            assertThat(response.getCode()).isEqualTo(200);
            ArgumentCaptor<AiPrompt> prompt = ArgumentCaptor.forClass(AiPrompt.class);
            verify(gateway).complete(prompt.capture());
            assertThat(prompt.getValue().userPrompt())
                    .contains("识别图片中的题目")
                    .contains("分步解题过程");
            assertThat(prompt.getValue().imageBase64()).isEqualTo("AQID");
            assertThat(prompt.getValue().imageMimeType()).isEqualTo("image/png");
        }
    }

    @Test
    void emptyTextWithoutImageIsRejected() {
        AiGateway gateway = mock(AiGateway.class);
        LearningAiService service = createService(gateway, mock(AiCourseAccessService.class));

        SaResult response = service.answer(new AiDtos.AnswerRequest(
                "course-1", "  ", null, null, false));

        assertThat(response.getCode()).isEqualTo(2600);
        assertThat(response.getMsg()).isEqualTo("请输入问题或上传题目图片");
        verify(gateway, never()).complete(any(AiPrompt.class));
    }

    private LearningAiService createService(AiGateway gateway, AiCourseAccessService accessService) {
        return new LearningAiService(
                gateway,
                new AiProperties(),
                accessService,
                mock(CourseMaterialContextService.class),
                mock(QuizMapper.class),
                mock(QuizAttemptMapper.class),
                mock(QuizQuestionMapper.class),
                mock(JdbcTemplate.class),
                new ObjectMapper());
    }
}
