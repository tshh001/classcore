package com.tshh.classCore.ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.ai.entity.dto.AiDtos.GenerateQuestionsRequest;
import com.tshh.classCore.ai.entity.dto.AiDtos.QuestionGenerationTaskStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AiQuestionGenerationTaskService {
    private static final String TASK_COLUMNS = """
            id, course_id, user_id, topic, question_type, difficulty, include_materials,
            material_context, material_sources, requested_count, generated_count, answer,
            provider, status, error_message
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final AiCourseAccessService accessService;

    public QuestionGenerationTaskStatus create(String courseId, String userId, GenerateQuestionsRequest request) {
        accessService.requireTeacher(courseId);
        if (request == null || request.topic() == null || request.topic().isBlank()) {
            throw new IllegalArgumentException("请填写出题主题");
        }
        if (request.topic().length() > 500) {
            throw new IllegalArgumentException("出题主题内容过长");
        }
        int count = request.count() == null ? 3 : Math.max(1, Math.min(10, request.count()));
        String id = UUID.randomUUID().toString();
        jdbcTemplate.update("""
                INSERT INTO ai_question_generation_task
                    (id, course_id, user_id, topic, question_type, difficulty, include_materials,
                     material_context, material_sources, requested_count, generated_count, answer, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, '', '[]', ?, 0, '[]', 'PENDING')
                """,
                id,
                courseId,
                userId,
                request.topic().trim(),
                normalizeType(request.type()),
                request.difficulty() == null || request.difficulty().isBlank() ? "中等" : request.difficulty().trim(),
                !Boolean.FALSE.equals(request.includeMaterials()),
                count);
        return get(id, userId);
    }

    public QuestionGenerationTaskStatus get(String taskId, String userId) {
        List<QuestionGenerationTaskStatus> tasks = jdbcTemplate.query(
                "SELECT " + TASK_COLUMNS + " FROM ai_question_generation_task WHERE id = ? AND user_id = ?",
                (rs, rowNum) -> new QuestionGenerationTaskStatus(
                        rs.getString("id"),
                        rs.getString("status"),
                        rs.getInt("requested_count"),
                        rs.getInt("generated_count"),
                        rs.getString("answer"),
                        rs.getString("provider"),
                        readSources(rs.getString("material_sources")),
                        rs.getString("error_message")),
                taskId,
                userId);
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("出题任务不存在");
        }
        return tasks.get(0);
    }

    Task getForWorker(String taskId) {
        return jdbcTemplate.queryForObject(
                "SELECT " + TASK_COLUMNS + " FROM ai_question_generation_task WHERE id = ?",
                (rs, rowNum) -> new Task(
                        rs.getString("id"),
                        rs.getString("course_id"),
                        rs.getString("topic"),
                        rs.getString("question_type"),
                        rs.getString("difficulty"),
                        rs.getBoolean("include_materials"),
                        rs.getString("material_context"),
                        readSources(rs.getString("material_sources")),
                        rs.getInt("requested_count"),
                        rs.getInt("generated_count"),
                        rs.getString("answer"),
                        rs.getString("provider")),
                taskId);
    }

    boolean claim(String taskId) {
        return jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET status = 'RUNNING', error_message = NULL, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'PENDING'
                """, taskId) == 1;
    }

    List<String> pendingTaskIds() {
        return jdbcTemplate.queryForList("""
                SELECT id FROM ai_question_generation_task
                WHERE status = 'PENDING'
                ORDER BY created_at
                LIMIT 20
                """, String.class);
    }

    void requeueStaleTasks() {
        jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET status = 'PENDING', updated_at = CURRENT_TIMESTAMP
                WHERE status = 'RUNNING'
                  AND updated_at < DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 10 MINUTE)
                """);
    }

    void heartbeat(String taskId) {
        jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'RUNNING'
                """, taskId);
    }

    void saveMaterialContext(String taskId, String context, List<String> sources) {
        jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET material_context = ?, material_sources = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'RUNNING'
                """, context, writeJson(sources), taskId);
    }

    void saveProgress(String taskId, Task task, int generatedCount, String answer, String provider) {
        jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET generated_count = ?, answer = ?, provider = ?, material_sources = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'RUNNING'
                """, generatedCount, answer, provider, writeJson(task.materialSources()), taskId);
    }

    void complete(String taskId) {
        jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET status = 'COMPLETED', error_message = NULL, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'RUNNING'
                """, taskId);
    }

    void fail(String taskId, String message) {
        String error = message == null || message.isBlank() ? "题目生成失败，请重试" : message;
        if (error.length() > 1000) error = error.substring(0, 1000);
        jdbcTemplate.update("""
                UPDATE ai_question_generation_task
                SET status = 'FAILED', error_message = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND status = 'RUNNING'
                """, error, taskId);
    }

    private List<String> readSources(String json) {
        try {
            return json == null || json.isBlank() ? List.of()
                    : objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception exception) {
            throw new IllegalStateException("出题任务资料来源数据无法读取", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException("无法保存出题任务数据", exception);
        }
    }

    private String normalizeType(String type) {
        return type == null || type.isBlank() ? "混合题型" : type.trim();
    }

    record Task(String id,
                String courseId,
                String topic,
                String type,
                String difficulty,
                boolean includeMaterials,
                String materialContext,
                List<String> materialSources,
                int requestedCount,
                int generatedCount,
                String answer,
                String provider) {}
}
