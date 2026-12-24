package com.tshh.classCore.ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.ai.entity.dto.AiDtos.Answer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiQuestionGenerationTaskWorker {
    private static final int MAX_BATCH_SIZE = 4;

    private final AiQuestionGenerationTaskService taskService;
    private final LearningAiService aiService;
    private final CourseMaterialContextService materialContextService;
    private final ObjectMapper objectMapper;
    private final Set<String> activeTasks = ConcurrentHashMap.newKeySet();

    @Async("aiQuestionTaskExecutor")
    public void execute(String taskId) {
        if (!taskService.claim(taskId)) return;
        activeTasks.add(taskId);
        try {
            runTask(taskService.getForWorker(taskId));
        } catch (Exception exception) {
            log.error("AI question generation task failed, taskId={}", taskId, exception);
            taskService.fail(taskId, usefulErrorMessage(exception));
        } finally {
            activeTasks.remove(taskId);
        }
    }

    @Scheduled(fixedDelayString = "30000", initialDelayString = "30000")
    public void heartbeatActiveTasks() {
        activeTasks.forEach(taskService::heartbeat);
    }

    private void runTask(AiQuestionGenerationTaskService.Task task) throws Exception {
        String context = task.materialContext();
        List<String> sources = task.materialSources();
        if (task.includeMaterials() && (context == null || context.isBlank())) {
            CourseMaterialContextService.MaterialContext materialContext =
                    materialContextService.load(task.courseId(), task.topic(), true);
            context = materialContext.text();
            sources = materialContext.sources();
            taskService.saveMaterialContext(task.id(), context, sources);
            task = taskService.getForWorker(task.id());
        }

        List<Map<String, Object>> questions = objectMapper.readValue(
                task.answer(), new TypeReference<>() {});
        int generatedCount = task.generatedCount();
        if (questions.size() != generatedCount) {
            throw new IllegalStateException("出题任务进度数据不一致，请重新发起任务");
        }
        String provider = task.provider();
        while (generatedCount < task.requestedCount()) {
            int batchSize = Math.min(MAX_BATCH_SIZE, task.requestedCount() - generatedCount);
            Answer batch;
            while (true) {
                try {
                    batch = aiService.generateQuestionBatch(
                            task.topic(), task.type(), task.difficulty(), batchSize, context);
                    break;
                } catch (RuntimeException exception) {
                    if (batchSize == 1 || !isIncompleteOutput(exception)) throw exception;
                    int smallerBatchSize = Math.max(1, batchSize / 2);
                    log.info("Retrying incomplete AI question batch with fewer questions, taskId={}, from={}, to={}",
                            task.id(), batchSize, smallerBatchSize);
                    batchSize = smallerBatchSize;
                }
            }

            List<Map<String, Object>> generatedBatch = objectMapper.readValue(
                    batch.answer(), new TypeReference<>() {});
            if (generatedBatch.size() != batchSize) {
                throw new IllegalStateException("AI 生成的题目数量不完整，请重试");
            }
            questions.addAll(generatedBatch);
            generatedCount += generatedBatch.size();
            provider = appendProvider(provider, batch.provider());
            taskService.saveProgress(task.id(), task, generatedCount,
                    objectMapper.writeValueAsString(questions), provider);
        }
        taskService.complete(task.id());
    }

    private boolean isIncompleteOutput(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message == null) continue;
            String normalized = message.toLowerCase();
            if (normalized.contains("token 上限")
                    || normalized.contains("输出达到")
                    || normalized.contains("内容不完整")
                    || normalized.contains("格式不完整")
                    || normalized.contains("无法解析")
                    || normalized.contains("数量不完整")
                    || normalized.contains("选项不完整")
                    || normalized.contains("答案与选项不匹配")
                    || normalized.contains("AI 未返回")
                    || normalized.contains("题干为空")
                    || normalized.contains("无法识别的题型")) {
                return true;
            }
        }
        return false;
    }

    private String appendProvider(String existing, String next) {
        if (next == null || next.isBlank()) return existing;
        if (existing == null || existing.isBlank()) return next;
        List<String> providers = new ArrayList<>(List.of(existing.split(", ")));
        if (!providers.contains(next)) providers.add(next);
        return String.join(", ", providers);
    }

    private String usefulErrorMessage(Throwable exception) {
        String fallback = exception.getMessage();
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message != null && (message.contains("token") || message.contains("AI 输出")
                    || message.contains("不完整") || message.contains("无法解析"))) {
                return message;
            }
        }
        return fallback == null || fallback.isBlank() ? "题目生成失败，请重试" : fallback;
    }
}
