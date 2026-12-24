package com.tshh.classCore.ai.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.tshh.auth.service.AuthRateLimitService;
import com.tshh.classCore.ai.entity.dto.AiDtos.*;
import com.tshh.classCore.ai.result.AiResponseCodes;
import com.tshh.classCore.ai.service.AiQuestionGenerationTaskService;
import com.tshh.classCore.ai.service.AiQuestionGenerationTaskWorker;
import com.tshh.classCore.ai.service.LearningAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@Tag(name = "AI 助教", description = "课程问答、出题、测验辅助与学习短板分析")
@RestController
@RequiredArgsConstructor
@Slf4j
public class LearningAiController {
    private final LearningAiService aiService;
    private final AiQuestionGenerationTaskService questionTaskService;
    private final AiQuestionGenerationTaskWorker questionTaskWorker;
    private final AuthRateLimitService rateLimitService;

    @PostMapping(value = "/ai/answer", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult answer(@RequestBody AnswerRequest request) {
        return allowed(40) ? aiService.answer(request) : limited();
    }

    @PostMapping(value = "/ai/courses/{courseId}/questions/generate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult generate(@PathVariable String courseId, @RequestBody GenerateQuestionsRequest request) {
        if (!allowed(30)) return limited();
        try {
            QuestionGenerationTaskStatus task = questionTaskService.create(
                    courseId, StpUtil.getLoginIdAsString(), request);
            try {
                questionTaskWorker.execute(task.id());
            } catch (TaskRejectedException exception) {
                log.warn("AI question generation task left pending for scheduled dispatch, taskId={}",
                        task.id(), exception);
            }
            return SaResult.data(task);
        } catch (IllegalArgumentException | SecurityException exception) {
            return AiResponseCodes.error(exception.getMessage());
        }
    }

    @GetMapping("/ai/question-generation-tasks/{taskId}")
    public SaResult questionGenerationTask(@PathVariable String taskId) {
        try {
            return SaResult.data(questionTaskService.get(taskId, StpUtil.getLoginIdAsString()));
        } catch (IllegalArgumentException exception) {
            return AiResponseCodes.error(exception.getMessage());
        }
    }

    @PostMapping(value = "/ai/quizzes/{quizId}/answer", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult answerQuiz(@PathVariable String quizId, @RequestBody QuizAnswerRequest request) {
        return allowed(30) ? aiService.answerQuiz(quizId, request) : limited();
    }

    @PostMapping(value = "/ai/courses/{courseId}/weaknesses", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult weaknesses(@PathVariable String courseId, @RequestBody WeaknessRequest request) {
        return allowed(10) ? aiService.weaknesses(courseId, request) : limited();
    }

    private boolean allowed(int hourlyLimit) {
        return rateLimitService.allow("learning-ai", StpUtil.getLoginIdAsString(),
                hourlyLimit, Duration.ofHours(1));
    }

    private SaResult limited() {
        return AiResponseCodes.error("AI 请求过于频繁，请稍后重试");
    }
}
