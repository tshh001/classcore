package com.tshh.classCore.ai.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiQuestionGenerationTaskScheduler {
    private final AiQuestionGenerationTaskService taskService;
    private final AiQuestionGenerationTaskWorker worker;

    @Scheduled(fixedDelayString = "30000", initialDelayString = "10000")
    public void dispatchPendingTasks() {
        taskService.requeueStaleTasks();
        for (String taskId : taskService.pendingTaskIds()) {
            try {
                worker.execute(taskId);
            } catch (RuntimeException exception) {
                log.warn("Could not queue AI question generation task, taskId={}", taskId, exception);
            }
        }
    }
}
