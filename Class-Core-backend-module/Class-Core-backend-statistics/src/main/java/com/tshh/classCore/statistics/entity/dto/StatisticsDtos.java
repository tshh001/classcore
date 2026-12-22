package com.tshh.classCore.statistics.entity.dto;

import java.math.BigDecimal;
import java.util.List;

public final class StatisticsDtos {
    private StatisticsDtos() {}

    public record QuestionStat(String questionId, Long answeredCount, Long correctCount, BigDecimal correctRate) {}
    public record QuizStats(Long participantCount,
                            Long submittedCount,
                            Long gradedCount,
                            BigDecimal averageScore,
                            List<QuestionStat> questions) {}
    public record KnowledgeStat(String id,
                                String name,
                                Long answeredCount,
                                Long correctCount,
                                BigDecimal correctRate) {}
    public record CourseStats(Long memberCount,
                              Long discussionParticipants,
                              Long voteParticipants,
                              Long quizParticipants,
                              List<KnowledgeStat> knowledgePoints) {}
    public record LearningRecords(Long discussionPostCount,
                                  Long voteCount,
                                  Long quizSubmittedCount,
                                  Long materialDownloadCount) {}
    public record Overview(Long courseCount,
                           Long activityCount,
                           Long participantCount,
                           BigDecimal participationRate,
                           List<DepartmentSemesterOverview> breakdown) {}
    public record DepartmentSemesterOverview(String departmentId,
                                             String semester,
                                             Long courseCount,
                                             Long activityCount,
                                             Long participantCount,
                                             BigDecimal participationRate) {}

}
