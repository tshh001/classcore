package com.tshh.classCore.ai.entity.dto;

import java.util.List;

public final class AiDtos {
    private AiDtos() {}

    public record AnswerRequest(String courseId,
                                String question,
                                String imageBase64,
                                String imageMimeType,
                                Boolean includeMaterials) {}
    public record QuizAnswerRequest(String attemptId,
                                    String questionId,
                                    String question,
                                    String imageBase64,
                                    String imageMimeType) {}
    public record GenerateQuestionsRequest(String topic,
                                           String type,
                                           Integer count,
                                           String difficulty,
                                           Boolean includeMaterials) {}
    public record QuestionGenerationTaskStatus(String id,
                                               String status,
                                               int requestedCount,
                                               int generatedCount,
                                               String answer,
                                               String provider,
                                               List<String> materialSources,
                                               String errorMessage) {}
    public record WeaknessRequest(Boolean generatePractice) {}
    public record Answer(String answer, String provider, List<String> materialSources) {}
    public record WeakPoint(String knowledgePointId, int wrongCount, List<String> exampleQuestions) {}
    public record WeaknessAnalysis(List<WeakPoint> weakPoints,
                                   String analysis,
                                   String practice,
                                   String provider) {}
}
