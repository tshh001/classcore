package com.tshh.classCore.assessment.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.*;
import com.tshh.classCore.assessment.entity.KnowledgePoint;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.service.AssessmentService;
import com.tshh.classCore.assessment.service.impl.GradeCorrectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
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
@Tag(name = "题库与测验", description = "知识点、题目、试卷、测验作答、批改与成绩统计")
@RestController
@RequiredArgsConstructor
public class AssessmentController {
    private final AssessmentService assessmentService;
    private final GradeCorrectionService gradeCorrectionService;


    @GetMapping("/courses/{courseId}/knowledge-points")
    public SaResult knowledgePoints(@PathVariable("courseId") String courseId) {
        return assessmentService.knowledgePoints(courseId);
    }

    @PostMapping(value = "/courses/{courseId}/knowledge-points", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createKnowledgePoint(@PathVariable("courseId") String courseId, @RequestBody KnowledgePoint request) {
        return assessmentService.createKnowledgePoint(courseId, request);
    }

    @PutMapping(value = "/knowledge-points/{pointId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateKnowledgePoint(@PathVariable("pointId") String pointId, @RequestBody KnowledgePoint request) {
        return assessmentService.updateKnowledgePoint(pointId, request);
    }

    @DeleteMapping("/knowledge-points/{pointId}")
    public SaResult deleteKnowledgePoint(@PathVariable("pointId") String pointId) {
        return assessmentService.deleteKnowledgePoint(pointId);
    }

    @GetMapping("/questions")
    public SaResult questions(@Valid @ModelAttribute PageEntity<?> pageBean,
                                           @RequestParam(value = "courseId", required = false) String courseId,
                                           @RequestParam(value = "type", required = false) String type,
                                           @RequestParam(value = "knowledgePointId", required = false) String knowledgePointId,
                                           @RequestParam(value = "scope", required = false) String scope) {
        return assessmentService.questions(pageBean.getPageNum(), pageBean.getPageSize(),
                courseId, type, knowledgePointId, scope);
    }

    @PostMapping(value = "/questions", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createQuestion(@RequestBody QuestionInput request) {
        return assessmentService.createQuestion(request);
    }

    @GetMapping("/questions/{questionId}")
    public SaResult question(@PathVariable("questionId") String questionId) {
        return assessmentService.question(questionId);
    }

    @PutMapping(value = "/questions/{questionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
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
    public SaResult papers(@Valid @ModelAttribute PageEntity<?> pageBean,
                                     @RequestParam(value = "keyword", required = false) String keyword) {
        return assessmentService.papers(pageBean.getPageNum(), pageBean.getPageSize(), keyword);
    }

    @PostMapping(value = "/papers", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createPaper(@RequestBody PaperInput request) {
        return assessmentService.createPaper(request);
    }

    @GetMapping("/papers/{paperId}")
    public SaResult paper(@PathVariable("paperId") String paperId) {
        return assessmentService.paper(paperId);
    }

    @PutMapping(value = "/papers/{paperId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updatePaper(@PathVariable("paperId") String paperId, @RequestBody PaperInput request) {
        return assessmentService.updatePaper(paperId, request);
    }

    @DeleteMapping("/papers/{paperId}")
    public SaResult deletePaper(@PathVariable("paperId") String paperId) {
        return assessmentService.deletePaper(paperId);
    }

    @GetMapping("/courses/{courseId}/quizzes")
    public SaResult quizzes(@PathVariable("courseId") String courseId,
                                     @Valid @ModelAttribute PageEntity<?> pageBean,
                                     @RequestParam(value = "status", required = false) String status) {
        return assessmentService.quizzes(courseId, pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @PostMapping(value = "/courses/{courseId}/quizzes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult createQuiz(@PathVariable("courseId") String courseId, @RequestBody Quiz request) {
        return assessmentService.createQuiz(courseId, request);
    }

    @GetMapping("/quizzes/{quizId}")
    public SaResult quiz(@PathVariable("quizId") String quizId) {
        return assessmentService.quiz(quizId);
    }

    @PutMapping(value = "/quizzes/{quizId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateQuiz(@PathVariable("quizId") String quizId, @RequestBody Quiz request) {
        return assessmentService.updateQuiz(quizId, request);
    }

    @PutMapping(value = "/quizzes/{quizId}/late-submission", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult updateLateSubmission(@PathVariable("quizId") String quizId,
                                         @RequestBody LateSubmission request) {
        return assessmentService.updateLateSubmission(quizId, request);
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

    @PutMapping(value = "/quiz-attempts/{attemptId}/answers", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult saveAnswers(@PathVariable("attemptId") String attemptId, @RequestBody Answers request) {
        return assessmentService.saveAnswers(attemptId, request);
    }

    @PostMapping(value = "/quiz-attempts/{attemptId}/submit", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult submit(@PathVariable("attemptId") String attemptId, @RequestBody Answers request) {
        return assessmentService.submit(attemptId, request);
    }

    @GetMapping("/quizzes/{quizId}/attempts")
    public SaResult attempts(@PathVariable("quizId") String quizId,
                                               @Valid @ModelAttribute PageEntity<?> pageBean,
                                               @RequestParam(value = "status", required = false) String status,
                                               @RequestParam(value = "studentId", required = false) String studentId) {
        return assessmentService.attempts(quizId, pageBean.getPageNum(), pageBean.getPageSize(), status, studentId);
    }

    @GetMapping("/teacher/quiz-attempts/{attemptId}")
    public SaResult teacherAttempt(@PathVariable("attemptId") String attemptId) {
        return assessmentService.teacherAttempt(attemptId);
    }

    @PutMapping(value = "/teacher/quiz-attempts/{attemptId}/grades", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult grade(@PathVariable("attemptId") String attemptId, @RequestBody Grades request) {
        return assessmentService.grade(attemptId, request);
    }

    @PostMapping(value = "/admin/grade-corrections", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult requestGradeCorrection(@RequestBody GradeCorrectionInput request) {
        return gradeCorrectionService.createRequest(request);
    }

    @GetMapping("/admin/grade-corrections")
    public SaResult adminGradeCorrections(@Valid @ModelAttribute PageEntity<?> pageBean,
                                          @RequestParam(value = "status", required = false) String status) {
        return gradeCorrectionService.adminRequests(pageBean.getPageNum(), pageBean.getPageSize(), status);
    }

    @GetMapping("/admin/grade-corrections/eligible-attempts")
    public SaResult eligibleGradeCorrectionAttempts(@Valid @ModelAttribute PageEntity<?> pageBean,
                                                     @RequestParam(value = "courseId", required = false) String courseId) {
        return gradeCorrectionService.eligibleAttempts(pageBean.getPageNum(), pageBean.getPageSize(), courseId);
    }

    @GetMapping("/teacher/grade-corrections")
    public SaResult teacherGradeCorrections(@Valid @ModelAttribute PageEntity<?> pageBean,
                                            @RequestParam(value = "courseId", required = false) String courseId,
                                            @RequestParam(value = "status", required = false) String status) {
        return gradeCorrectionService.teacherRequests(
                pageBean.getPageNum(), pageBean.getPageSize(), courseId, status);
    }

    @GetMapping("/teacher/grade-corrections/{requestId}")
    public SaResult teacherGradeCorrection(@PathVariable("requestId") String requestId) {
        return gradeCorrectionService.teacherRequest(requestId);
    }

    @GetMapping("/grade-corrections/{requestId}/items")
    public SaResult gradeCorrectionItems(@PathVariable("requestId") String requestId) {
        return gradeCorrectionService.correctionItems(requestId);
    }

    @PutMapping(value = "/teacher/grade-corrections/{requestId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult applyGradeCorrection(@PathVariable("requestId") String requestId, @RequestBody Grades request) {
        return gradeCorrectionService.apply(requestId, request);
    }

    @PostMapping("/quizzes/{quizId}/publish-results")
    public SaResult publishResults(@PathVariable("quizId") String quizId) {
        return assessmentService.publishResults(quizId);
    }

    @GetMapping("/quizzes/{quizId}/results/mine")
    public SaResult myResults(@PathVariable("quizId") String quizId) {
        return assessmentService.myResults(quizId);
    }

    @GetMapping("/courses/{courseId}/wrong-questions/mine/filters")
    public SaResult wrongQuestionFilters(@PathVariable("courseId") String courseId) {
        return assessmentService.wrongQuestionFilters(courseId);
    }

    @GetMapping("/courses/{courseId}/wrong-questions/mine")
    public SaResult wrongQuestions(@PathVariable("courseId") String courseId,
                                                     @Valid @ModelAttribute PageEntity<?> pageBean,
                                                     @RequestParam(value = "quizId", required = false) String quizId,
                                                     @RequestParam(value = "knowledgePointId", required = false) String knowledgePointId) {
        return assessmentService.wrongQuestions(courseId, pageBean.getPageNum(), pageBean.getPageSize(),
                quizId, knowledgePointId);
    }
}
