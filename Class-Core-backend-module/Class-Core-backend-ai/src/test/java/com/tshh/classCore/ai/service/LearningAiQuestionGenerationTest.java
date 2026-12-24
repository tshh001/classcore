package com.tshh.classCore.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.ai.provider.AiGateway;
import com.tshh.classCore.ai.provider.AiPrompt;
import com.tshh.classCore.ai.provider.AiResult;
import com.tshh.classCore.ai.entity.dto.AiDtos.Answer;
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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LearningAiQuestionGenerationTest {
    @Test
    void promptRequestsCompleteQuestionsAndNormalizesThinkWrappedJson() throws Exception {
        AiGateway gateway = mock(AiGateway.class);
        AiCourseAccessService accessService = mock(AiCourseAccessService.class);
        CourseMaterialContextService materialContextService = mock(CourseMaterialContextService.class);
        when(materialContextService.load("course-1", "分数", true))
                .thenReturn(new CourseMaterialContextService.MaterialContext("", List.of()));
        String question = """
                {"type":"SINGLE","stem":"1/2 与 2/4 的关系？","options":[
                {"id":"A","content":"相等"},{"id":"B","content":"不同"},
                {"id":"C","content":"互为倒数"},{"id":"D","content":"无法比较"}],
                "answer":["A"],"analysis":"等值分数"}
                """;
        when(gateway.complete(any(AiPrompt.class))).thenReturn(
                        new AiResult("<think>内部推理</think>\n[" + question + "," + question + "]", "test"));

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

        var result = service.generateQuestions("course-1",
                new GenerateQuestionsRequest("分数", "SINGLE", 2, "中等", true));

        ArgumentCaptor<AiPrompt> promptCaptor = ArgumentCaptor.forClass(AiPrompt.class);
        verify(gateway).complete(promptCaptor.capture());
        String prompt = promptCaptor.getValue().userPrompt();
        List<?> generated = new ObjectMapper().readValue(
                ((Answer) result.get("data")).answer(),
                new com.fasterxml.jackson.core.type.TypeReference<>() {});
        assertThat(prompt)
                .contains("必须提供 4 个完整且有区分度的选项")
                .contains("\"options\":[{\"id\":\"A\",\"content\":\"选项甲\"")
                .contains("\"answer\":[\"B\"]")
                .contains("不能省略、留空或只输出选项编号")
                .contains("不要输出思考过程");
        assertThat(promptCaptor.getValue().maxTokens()).isEqualTo(3000);
        assertThat(generated).hasSize(2);
        assertThat(generated.get(0).toString()).doesNotContain("内部推理");
    }

    @Test
    void incompleteChoiceOptionsAreRejected() {
        AiGateway gateway = mock(AiGateway.class);
        when(gateway.complete(any(AiPrompt.class))).thenReturn(new AiResult("""
                [{"type":"SINGLE","stem":"题干","options":[{"id":"A","content":"唯一选项"}],
                "answer":["A"],"analysis":"解析"}]
                """, "test"));
        LearningAiService service = createService(gateway);

        var result = service.generateQuestions("course-1",
                new GenerateQuestionsRequest("主题", "SINGLE", 1, "中等", false));

        assertThat(result.get("msg")).isEqualTo("AI 选项不完整，请重新生成");
        verify(gateway).complete(argThat(prompt -> prompt.maxTokens() == 2048));
    }

    private LearningAiService createService(AiGateway gateway) {
        return new LearningAiService(
                gateway,
                new AiProperties(),
                mock(AiCourseAccessService.class),
                mock(CourseMaterialContextService.class),
                mock(QuizMapper.class),
                mock(QuizAttemptMapper.class),
                mock(QuizQuestionMapper.class),
                mock(JdbcTemplate.class),
                new ObjectMapper());
    }
}
