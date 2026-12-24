package com.tshh.classCore.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.ai.entity.dto.AiDtos.Answer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiQuestionGenerationTaskWorkerTest {
    @Test
    void reducesIncompleteBatchesAndContinuesUntilRequestedCountIsReached() {
        AiQuestionGenerationTaskService tasks = mock(AiQuestionGenerationTaskService.class);
        LearningAiService aiService = mock(LearningAiService.class);
        when(tasks.claim("task-1")).thenReturn(true);
        when(tasks.getForWorker("task-1")).thenReturn(new AiQuestionGenerationTaskService.Task(
                "task-1", "course-1", "分数", "SINGLE", "中等", false, "",
                List.of(), 5, 0, "[]", null));
        when(aiService.generateQuestionBatch("分数", "SINGLE", "中等", 4, ""))
                .thenThrow(new IllegalStateException("AI 输出达到 token 上限，内容不完整"));
        when(aiService.generateQuestionBatch("分数", "SINGLE", "中等", 2, ""))
                .thenReturn(new Answer("[{},{}]", "deepseek", List.of()));
        when(aiService.generateQuestionBatch("分数", "SINGLE", "中等", 3, ""))
                .thenReturn(new Answer("[{},{},{}]", "deepseek", List.of()));

        AiQuestionGenerationTaskWorker worker = new AiQuestionGenerationTaskWorker(
                tasks, aiService, mock(CourseMaterialContextService.class), new ObjectMapper());
        worker.execute("task-1");

        verify(aiService).generateQuestionBatch("分数", "SINGLE", "中等", 4, "");
        verify(aiService).generateQuestionBatch("分数", "SINGLE", "中等", 2, "");
        verify(aiService).generateQuestionBatch("分数", "SINGLE", "中等", 3, "");
        verify(tasks).saveProgress(eq("task-1"), any(AiQuestionGenerationTaskService.Task.class),
                eq(2), eq("[{},{}]"), eq("deepseek"));
        verify(tasks).saveProgress(eq("task-1"), any(AiQuestionGenerationTaskService.Task.class),
                eq(5), eq("[{},{},{},{},{}]"), eq("deepseek"));
        verify(tasks).complete("task-1");
    }
}
