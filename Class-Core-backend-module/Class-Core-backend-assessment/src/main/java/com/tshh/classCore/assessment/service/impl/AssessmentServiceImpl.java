package com.tshh.classCore.assessment.service.impl;

import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.*;
import com.tshh.classCore.assessment.service.AssessmentService;
import com.tshh.classCore.common.exception.FeatureNotImplementedException;
import org.springframework.stereotype.Service;

@Service
public class AssessmentServiceImpl implements AssessmentService {
    @Override
    public SaResult knowledgePoints(String courseId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createKnowledgePoint(String courseId, KnowledgePointInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateKnowledgePoint(String pointId, KnowledgePointInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult questions(Long pageNum, Long pageSize, String courseId, String type, String knowledgePointId, String scope) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createQuestion(QuestionInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult question(String questionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateQuestion(String questionId, QuestionInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult deleteQuestion(String questionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult submitShareReview(String questionId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult papers(Long pageNum, Long pageSize, String keyword) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createPaper(PaperInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult paper(String paperId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updatePaper(String paperId, PaperInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult deletePaper(String paperId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult quizzes(String courseId, Long pageNum, Long pageSize, String status) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult createQuiz(String courseId, QuizInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult quiz(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult updateQuiz(String quizId, QuizInput request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult publishQuiz(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult endQuiz(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult startAttempt(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult myAttempt(String attemptId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult saveAnswers(String attemptId, Answers request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult submit(String attemptId, Answers request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult attempts(String quizId, Long pageNum, Long pageSize, String status, String studentId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult teacherAttempt(String attemptId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult grade(String attemptId, Grades request) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult publishResults(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult myResults(String quizId) {
        throw new FeatureNotImplementedException();
    }

    @Override
    public SaResult wrongQuestions(String courseId, Long pageNum, Long pageSize, String quizId, String knowledgePointId) {
        throw new FeatureNotImplementedException();
    }
}
