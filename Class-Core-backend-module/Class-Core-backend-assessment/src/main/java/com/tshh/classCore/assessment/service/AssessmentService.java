package com.tshh.classCore.assessment.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.*;
import com.tshh.classCore.assessment.entity.KnowledgePoint;
import com.tshh.classCore.assessment.entity.Quiz;

/**
 * 题目与试卷管理、测验发布快照、作答生命周期、自动判分及教师批改。
 * 学生成绩和解析仅在发布结果后提供。
 */
public interface AssessmentService {
    SaResult knowledgePoints(String courseId);

    SaResult createKnowledgePoint(String courseId, KnowledgePoint request);

    SaResult updateKnowledgePoint(String pointId, KnowledgePoint request);

    SaResult deleteKnowledgePoint(String pointId);

    SaResult questions(Long pageNum, Long pageSize, String courseId, String type, String knowledgePointId, String scope);

    SaResult createQuestion(QuestionInput request);

    SaResult question(String questionId);

    SaResult updateQuestion(String questionId, QuestionInput request);

    SaResult deleteQuestion(String questionId);

    SaResult submitShareReview(String questionId);

    SaResult papers(Long pageNum, Long pageSize, String keyword);

    SaResult createPaper(PaperInput request);

    SaResult paper(String paperId);

    SaResult updatePaper(String paperId, PaperInput request);

    SaResult deletePaper(String paperId);

    SaResult quizzes(String courseId, Long pageNum, Long pageSize, String status);

    SaResult createQuiz(String courseId, Quiz request);

    SaResult quiz(String quizId);

    SaResult updateQuiz(String quizId, Quiz request);

    SaResult updateLateSubmission(String quizId, LateSubmission request);

    SaResult publishQuiz(String quizId);

    SaResult endQuiz(String quizId);

    SaResult startAttempt(String quizId);

    SaResult myAttempt(String attemptId);

    SaResult saveAnswers(String attemptId, Answers request);

    SaResult submit(String attemptId, Answers request);

    SaResult attempts(String quizId, Long pageNum, Long pageSize, String status, String studentId);

    SaResult teacherAttempt(String attemptId);

    SaResult grade(String attemptId, Grades request);

    SaResult publishResults(String quizId);

    SaResult myResults(String quizId);

    SaResult wrongQuestions(String courseId, Long pageNum, Long pageSize, String quizId, String knowledgePointId);

    SaResult wrongQuestionFilters(String courseId);
}
