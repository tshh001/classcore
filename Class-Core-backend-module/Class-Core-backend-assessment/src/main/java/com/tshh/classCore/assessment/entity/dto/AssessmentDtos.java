package com.tshh.classCore.assessment.entity.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class AssessmentDtos {
    private AssessmentDtos() {}

    public record Id(String id) {}
    public record KnowledgePoint(String id, String name, String parentId) {}
    public record Option(String id, String content) {}
    public record QuestionInput(String courseId,
                                String type,
                                String stem,
                                List<Option> options,
                                List<String> answer,
                                String analysis,
                                List<String> knowledgePointIds) {}
    public record Question(String id,
                           String ownerId,
                           String scope,
                           String type,
                           String stem,
                           List<Option> options,
                           List<String> answer,
                           String analysis,
                           List<String> knowledgePointIds,
                           String reviewStatus,
                           String reviewReason) {}
    public record PaperQuestion(String questionId, BigDecimal score) {}
    public record PaperInput(String name, List<PaperQuestion> questions) {}
    public record Paper(String id, String name, List<PaperQuestion> questions, BigDecimal totalScore, String status) {}
    public record PaperCreated(String id, BigDecimal totalScore) {}
    public record PaperTotal(BigDecimal totalScore) {}
    public record Quiz(String id,
                       String courseId,
                       String paperId,
                       String title,
                       LocalDateTime startsAt,
                       LocalDateTime endsAt,
                       Integer durationMinutes,
                       Integer maxAttempts,
                       String status,
                       Boolean resultsPublished,
                       Boolean aiEnabled,
                       Boolean allowLateSubmission) {}
    public record LateSubmission(Boolean enabled) {}
    public record StudentQuestion(String questionId,
                                  String type,
                                  String stem,
                                  List<Option> options,
                                  BigDecimal score) {}
    public record Answer(String questionId, List<String> answer) {}
    public record Answers(List<Answer> answers) {}
    public record Attempt(String id,
                          String quizId,
                          Integer attemptNo,
                          LocalDateTime startedAt,
                          LocalDateTime deadlineAt,
                          String status,
                          LocalDateTime submittedAt,
                          BigDecimal objectiveScore,
                          BigDecimal totalScore,
                          String studentName) {}
    public record StartResult(Attempt attempt,
                              List<StudentQuestion> questions,
                              LocalDateTime serverTime,
                              Boolean aiEnabled,
                              Boolean timed) {}
    public record AttemptDetail(Attempt attempt, List<Answer> answers) {}
    public record Saved(LocalDateTime savedAt, LocalDateTime deadlineAt) {}
    public record Submitted(String attemptId, String status, LocalDateTime submittedAt) {}
    public record Student(String id, String name) {}
    public record TeacherQuestion(String questionId,
                                  String type,
                                  String stem,
                                  List<String> answer,
                                  List<String> standardAnswer,
                                  BigDecimal score,
                                  BigDecimal maxScore,
                                  String comment) {}
    public record TeacherAttempt(Attempt attempt, Student student, List<TeacherQuestion> questions) {}
    public record Grade(String questionId, BigDecimal score, String comment) {}
    public record Grades(List<Grade> grades) {}
    public record GradeCorrectionInput(String attemptId, String reason) {}
    public record GradeCorrectionCandidate(String attemptId, String quizId, String quizTitle, String courseId,
                                           String studentId, String studentName, Integer attemptNo,
                                           BigDecimal totalScore) {}
    public record GradeCorrectionRequestView(String id, String attemptId, String quizId, String courseId,
                                             String quizTitle, String studentId, String studentName,
                                             String requestedByAdminId, String reason, String status,
                                             LocalDateTime createdAt, String completedByTeacherId,
                                             LocalDateTime completedAt) {}
    public record GradeCorrectionItemView(String questionId, BigDecimal oldScore, String oldComment,
                                          BigDecimal newScore, String newComment, LocalDateTime createdAt) {}
    public record GradeResult(String attemptId, String status, BigDecimal totalScore) {}
    public record ResultQuestion(String questionId,
                                 String stem,
                                 BigDecimal score,
                                 BigDecimal maxScore,
                                 String gradingStatus,
                                 List<String> standardAnswer,
                                 String analysis) {}
    public record StudentResult(Attempt attempt, List<ResultQuestion> questions) {}
    public record WrongQuestion(String questionId,
                                String quizId,
                                String stem,
                                List<String> answer,
                                String analysis,
                                List<String> knowledgePointIds) {}
    public record QuizOption(String id, String title) {}
    public record WrongQuestionFilters(List<KnowledgePoint> knowledgePoints, List<QuizOption> quizzes) {}

}
