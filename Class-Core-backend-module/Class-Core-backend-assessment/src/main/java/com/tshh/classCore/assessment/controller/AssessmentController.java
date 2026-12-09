package com.tshh.classCore.assessment.controller;

import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.*;
import com.tshh.classCore.assessment.service.AssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 题库、试卷和测验接口契约；实现时必须校验课程权限、活动时限及成绩公布状态。
 */
@RestController
@RequiredArgsConstructor
public class AssessmentController {
    private final AssessmentService assessmentService;


    @GetMapping("/courses/{courseId}/knowledge-points")
    public SaResult knowledgePoints(@PathVariable("courseId") String courseId) {
        return assessmentService.knowledgePoints(courseId);
    }

    @PostMapping("/courses/{courseId}/knowledge-points")
    public SaResult createKnowledgePoint(@PathVariable("courseId") String courseId, @RequestBody KnowledgePointInput request) {
        return assessmentService.createKnowledgePoint(courseId, request);
    }

    @PutMapping("/knowledge-points/{pointId}")
    public SaResult updateKnowledgePoint(@PathVariable("pointId") String pointId, @RequestBody KnowledgePointInput request) {
        return assessmentService.updateKnowledgePoint(pointId, request);
    }

    @GetMapping("/questions")
    public SaResult questions(@RequestParam("pageNum") Long pageNum,
                                           @RequestParam("pageSize") Long pageSize,
                                           @RequestParam(value = "courseId", required = false) String courseId,
                                           @RequestParam(value = "type", required = false) String type,
                                           @RequestParam(value = "knowledgePointId", required = false) String knowledgePointId,
                                           @RequestParam(value = "scope", required = false) String scope) {
        return assessmentService.questions(pageNum, pageSize, courseId, type, knowledgePointId, scope);
    }

    @PostMapping("/questions")
    public SaResult createQuestion(@RequestBody QuestionInput request) {
        return assessmentService.createQuestion(request);
    }

    @GetMapping("/questions/{questionId}")
    public SaResult question(@PathVariable("questionId") String questionId) {
        return assessmentService.question(questionId);
    }

    @PutMapping("/questions/{questionId}")
    public SaResult updateQuestion(@PathVariable("questionId") String questionId, @RequestBody QuestionInput request) {
        return assessmentService.updateQuestion(questionId, request);
    }

    @DeleteMapping("/questions/{questionId}")
    public SaResult deleteQuestion(@PathVariable("questionId") String questionId) {
        return assessmentService.deleteQuestion(questionId);
    }

    @PostMapping("/questions/{questionId}/submit-share-review")
    public SaResult submitShareReview(@PathVariable("questionId") String questionId) {
        return assessmentService.submitShareReview(questionId);
    }

    @GetMapping("/papers")
    public SaResult papers(@RequestParam("pageNum") Long pageNum,
                                     @RequestParam("pageSize") Long pageSize,
                                     @RequestParam(value = "keyword", required = false) String keyword) {
        return assessmentService.papers(pageNum, pageSize, keyword);
    }

    @PostMapping("/papers")
    public SaResult createPaper(@RequestBody PaperInput request) {
        return assessmentService.createPaper(request);
    }

    @GetMapping("/papers/{paperId}")
    public SaResult paper(@PathVariable("paperId") String paperId) {
        return assessmentService.paper(paperId);
    }

    @PutMapping("/papers/{paperId}")
    public SaResult updatePaper(@PathVariable("paperId") String paperId, @RequestBody PaperInput request) {
        return assessmentService.updatePaper(paperId, request);
    }

    @DeleteMapping("/papers/{paperId}")
    public SaResult deletePaper(@PathVariable("paperId") String paperId) {
        return assessmentService.deletePaper(paperId);
    }

    @GetMapping("/courses/{courseId}/quizzes")
    public SaResult quizzes(@PathVariable("courseId") String courseId,
                                     @RequestParam("pageNum") Long pageNum,
                                     @RequestParam("pageSize") Long pageSize,
                                     @RequestParam(value = "status", required = false) String status) {
        return assessmentService.quizzes(courseId, pageNum, pageSize, status);
    }

    @PostMapping("/courses/{courseId}/quizzes")
    public SaResult createQuiz(@PathVariable("courseId") String courseId, @RequestBody QuizInput request) {
        return assessmentService.createQuiz(courseId, request);
    }

    @GetMapping("/quizzes/{quizId}")
    public SaResult quiz(@PathVariable("quizId") String quizId) {
        return assessmentService.quiz(quizId);
    }

    @PutMapping("/quizzes/{quizId}")
    public SaResult updateQuiz(@PathVariable("quizId") String quizId, @RequestBody QuizInput request) {
        return assessmentService.updateQuiz(quizId, request);
    }

    @PostMapping("/quizzes/{quizId}/publish")
    public SaResult publishQuiz(@PathVariable("quizId") String quizId) {
        return assessmentService.publishQuiz(quizId);
    }

    @PostMapping("/quizzes/{quizId}/end")
    public SaResult endQuiz(@PathVariable("quizId") String quizId) {
        return assessmentService.endQuiz(quizId);
    }

    @PostMapping("/quizzes/{quizId}/attempts")
    public SaResult startAttempt(@PathVariable("quizId") String quizId) {
        return assessmentService.startAttempt(quizId);
    }

    @GetMapping("/quiz-attempts/{attemptId}")
    public SaResult myAttempt(@PathVariable("attemptId") String attemptId) {
        return assessmentService.myAttempt(attemptId);
    }

    @PutMapping("/quiz-attempts/{attemptId}/answers")
    public SaResult saveAnswers(@PathVariable("attemptId") String attemptId, @RequestBody Answers request) {
        return assessmentService.saveAnswers(attemptId, request);
    }

    @PostMapping("/quiz-attempts/{attemptId}/submit")
    public SaResult submit(@PathVariable("attemptId") String attemptId, @RequestBody Answers request) {
        return assessmentService.submit(attemptId, request);
    }

    @GetMapping("/quizzes/{quizId}/attempts")
    public SaResult attempts(@PathVariable("quizId") String quizId,
                                               @RequestParam("pageNum") Long pageNum,
                                               @RequestParam("pageSize") Long pageSize,
                                               @RequestParam(value = "status", required = false) String status,
                                               @RequestParam(value = "studentId", required = false) String studentId) {
        return assessmentService.attempts(quizId, pageNum, pageSize, status, studentId);
    }

    @GetMapping("/teacher/quiz-attempts/{attemptId}")
    public SaResult teacherAttempt(@PathVariable("attemptId") String attemptId) {
        return assessmentService.teacherAttempt(attemptId);
    }

    @PutMapping("/teacher/quiz-attempts/{attemptId}/grades")
    public SaResult grade(@PathVariable("attemptId") String attemptId, @RequestBody Grades request) {
        return assessmentService.grade(attemptId, request);
    }

    @PostMapping("/quizzes/{quizId}/publish-results")
    public SaResult publishResults(@PathVariable("quizId") String quizId) {
        return assessmentService.publishResults(quizId);
    }

    @GetMapping("/quizzes/{quizId}/results/mine")
    public SaResult myResults(@PathVariable("quizId") String quizId) {
        return assessmentService.myResults(quizId);
    }

    @GetMapping("/courses/{courseId}/wrong-questions/mine")
    public SaResult wrongQuestions(@PathVariable("courseId") String courseId,
                                                     @RequestParam("pageNum") Long pageNum,
                                                     @RequestParam("pageSize") Long pageSize,
                                                     @RequestParam(value = "quizId", required = false) String quizId,
                                                     @RequestParam(value = "knowledgePointId", required = false) String knowledgePointId) {
        return assessmentService.wrongQuestions(courseId, pageNum, pageSize, quizId, knowledgePointId);
    }
}
