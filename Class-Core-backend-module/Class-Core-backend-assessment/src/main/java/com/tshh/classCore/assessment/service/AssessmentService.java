package com.tshh.classCore.assessment.service;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.*;

/**
 * TODO: 实现题目和试卷管理，发布测验时保存题目、答案和分值快照。
 * TODO: 校验课程成员、作答次数和截止时间，处理暂存、提交与超时提交。
 * TODO: 客观题自动判分、主观题教师批改，公布后才向学生展示成绩和解析。
 */
public interface AssessmentService {
    SaResult knowledgePoints(String courseId);

    SaResult createKnowledgePoint(String courseId, KnowledgePointInput request);

    SaResult updateKnowledgePoint(String pointId, KnowledgePointInput request);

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

    SaResult createQuiz(String courseId, QuizInput request);

    SaResult quiz(String quizId);

    SaResult updateQuiz(String quizId, QuizInput request);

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
}
