package com.tshh.classCore.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.ai.provider.AiGateway;
import com.tshh.classCore.ai.provider.AiPrompt;
import com.tshh.classCore.ai.provider.AiResult;
import com.tshh.classCore.ai.entity.dto.AiDtos.GenerateQuestionsRequest;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LearningAiQuestionGenerationTest {
    @Test
    void promptRequiresCompleteOptionsAndAnswerIdsForChoiceQuestions() {
        AiGateway gateway = mock(AiGateway.class);
        AiCourseAccessService accessService = mock(AiCourseAccessService.class);
        CourseMaterialContextService materialContextService = mock(CourseMaterialContextService.class);
        when(materialContextService.load("course-1", "分数", true))
                .thenReturn(new CourseMaterialContextService.MaterialContext("", List.of()));
        when(gateway.complete(any(AiPrompt.class))).thenReturn(new AiResult("[]", "test"));

        LearningAiService service = new LearningAiService(
                gateway,
                new AiProperties(),
                accessService,
                materialContextService,
                mock(QuizMapper.class),
                mock(QuizAttemptMapper.class),
                mock(QuizQuestionMapper.class),
                mock(JdbcTemplate.class),
                new ObjectMapper());

        service.generateQuestions("course-1",
                new GenerateQuestionsRequest("分数", "SINGLE", 2, "中等", true));

        ArgumentCaptor<AiPrompt> promptCaptor = ArgumentCaptor.forClass(AiPrompt.class);
        verify(gateway).complete(promptCaptor.capture());
        String prompt = promptCaptor.getValue().userPrompt();
        assertThat(prompt)
                .contains("必须提供 4 个完整且有区分度的选项")
                .contains("\"options\":[{\"id\":\"A\",\"content\":\"选项甲\"")
                .contains("\"answer\":[\"B\"]")
                .contains("不能省略、留空或只输出选项编号");
    }
}
