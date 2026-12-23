package com.tshh.classCore.assessment.service.impl;

import com.tshh.classCore.assessment.result.AssessmentResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.KnowledgePoint;
import com.tshh.classCore.assessment.entity.Paper;
import com.tshh.classCore.assessment.entity.PaperQuestion;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.assessment.entity.QuestionKnowledgePoint;
import com.tshh.classCore.assessment.entity.QuestionOption;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.QuizAttemptAnswer;
import com.tshh.classCore.assessment.entity.QuizQuestion;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.*;
import com.tshh.classCore.assessment.mapper.*;
import com.tshh.classCore.assessment.service.AssessmentService;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AssessmentServiceImpl implements AssessmentService {
    private static final String ACTIVE_MEMBER = "ACTIVE";
    private static final String IN_PROGRESS = "IN_PROGRESS";
    private static final String SUBMITTED = "SUBMITTED";
    private static final String PENDING_GRADING = "PENDING_GRADING";
    private static final String GRADED = "GRADED";
    private static final int MAX_PAGE_SIZE = 100;

    private final KnowledgePointMapper knowledgePointMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final QuestionKnowledgePointMapper questionKnowledgePointMapper;
    private final PaperMapper paperMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuizMapper quizMapper;
    private final QuizQuestionMapper quizQuestionMapper;
    private final QuizAttemptMapper attemptMapper;
    private final QuizAttemptAnswerMapper answerMapper;
    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;
    private final NotificationService notificationService;
    private final SysUserMapper userMapper;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    @Scheduled(fixedDelayString = "60000", initialDelayString = "30000")
    @Transactional
    public void submitTimedOutAttempts() {
        jdbcTemplate.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) connection -> {
            try (var statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
                statement.setString(1, "classcore:assessment:timeout");
                try (var result = statement.executeQuery()) {
                    if (!result.next() || result.getInt(1) != 1) {
                        return null;
                    }
                }
            }
            try {
                LocalDateTime now = LocalDateTime.now();
                List<QuizAttempt> overdue = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                        .eq("status", IN_PROGRESS).le("deadline_at", now)
                        .orderByAsc("deadline_at", "id").last("LIMIT 100 FOR UPDATE"));
                overdue.forEach(attempt -> submitAttempt(attempt, now));
                if (!overdue.isEmpty()) {
                    log.info("Timed-out quiz attempts submitted: count={}", overdue.size());
                }
            } catch (RuntimeException exception) {
                log.error("Timed-out quiz attempt processing failed", exception);
                throw exception;
            } finally {
                try (var statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                    statement.setString(1, "classcore:assessment:timeout");
                    statement.execute();
                }
            }
            return null;
        });
    }

    @Override
    public SaResult knowledgePoints(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return AssessmentResponseCodes.error("课程不存在");
        }
        if (!canAccess(course)) {
            return forbidden();
        }
        List<KnowledgePoint> points = knowledgePointMapper.selectList(new QueryWrapper<KnowledgePoint>()
                .eq("course_id", courseId).orderByAsc("parent_id", "name", "id"));
        return SaResult.data(points.stream()
                .map(point -> new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.KnowledgePoint(
                        point.getId(), point.getName(), point.getParentId())).toList());
    }

    @Override
    public SaResult createKnowledgePoint(String courseId, KnowledgePoint request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return AssessmentResponseCodes.error("课程不存在");
        }
        if (!canManageWritable(course)) {
            return forbidden();
        }
        String error = validateKnowledgePoint(request);
        if (error != null) {
            return AssessmentResponseCodes.error(error);
        }
        if (!validParent(courseId, request.getParentId())) {
            return AssessmentResponseCodes.error("父知识点不存在或不属于该课程");
        }
        KnowledgePoint point = new KnowledgePoint();
        point.setId(UUID.randomUUID().toString());
        point.setCourseId(courseId);
        point.setName(request.getName().trim());
        point.setParentId(blankToNull(request.getParentId()));
        if (knowledgePointMapper.insert(point) != 1) {
            throw new IllegalStateException("Failed to create knowledge point");
        }
        return SaResult.data(new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.KnowledgePoint(
                point.getId(), point.getName(), point.getParentId()));
    }

    @Override
    public SaResult updateKnowledgePoint(String pointId, KnowledgePoint request) {
        KnowledgePoint point = knowledgePointMapper.selectById(pointId);
        if (point == null) {
            return AssessmentResponseCodes.error("知识点不存在");
        }
        if (!canManageWritable(courseMapper.selectById(point.getCourseId()))) {
            return forbidden();
        }
        String error = validateKnowledgePoint(request);
        if (error != null) {
            return AssessmentResponseCodes.error(error);
        }
        String parentId = blankToNull(request.getParentId());
        if (!validParent(point.getCourseId(), parentId) || pointId.equals(parentId)) {
            return AssessmentResponseCodes.error("父知识点无效");
        }
        if (parentId != null && isDescendant(pointId, parentId)) {
            return AssessmentResponseCodes.error("不能将子知识点设为父级");
        }
        point.setName(request.getName().trim());
        point.setParentId(parentId);
        return knowledgePointMapper.updateById(point) == 1
                ? SaResult.data(new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.KnowledgePoint(
                point.getId(), point.getName(), point.getParentId()))
                : AssessmentResponseCodes.error("更新知识点失败");
    }

    @Override
    @Transactional
    public SaResult deleteKnowledgePoint(String pointId) {
        KnowledgePoint point = knowledgePointMapper.selectById(pointId);
        if (point == null) return AssessmentResponseCodes.error("知识点不存在");
        if (!canManageWritable(courseMapper.selectById(point.getCourseId()))) return forbidden();
        if (knowledgePointMapper.selectCount(new QueryWrapper<KnowledgePoint>()
                .eq("parent_id", pointId)) > 0
                || questionKnowledgePointMapper.selectCount(new QueryWrapper<QuestionKnowledgePoint>()
                .eq("knowledge_point_id", pointId)) > 0) {
            return AssessmentResponseCodes.error("知识点仍被子知识点或题目引用，不能删除");
        }
        return knowledgePointMapper.deleteById(pointId) == 1
                ? SaResult.ok() : AssessmentResponseCodes.error("删除知识点失败");
    }

    @Override
    public SaResult questions(Long pageNum, Long pageSize, String courseId, String type,
                              String knowledgePointId, String scope) {
        if (!isTeacherOrAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) {
            return AssessmentResponseCodes.error("分页参数无效");
        }
        Course course = courseId == null || courseId.isBlank() ? null : courseMapper.selectById(courseId);
        if (courseId != null && !courseId.isBlank() && (course == null || !canManage(course))) {
            return course == null ? AssessmentResponseCodes.error("课程不存在") : forbidden();
        }
        QueryWrapper<Question> query = new QueryWrapper<Question>().orderByDesc("created_at", "id");
        String userId = StpUtil.getLoginIdAsString();
        if (StpUtil.hasRole("admin")) {
            if (course != null) query.and(w -> w.eq("course_id", courseId).or().isNull("course_id"));
        } else if (course != null) {
            query.and(w -> w.eq("owner_id", userId)
                    .or(q -> q.eq("course_id", courseId))
                    .or(q -> q.eq("scope", "SHARED").eq("review_status", "APPROVED")));
        } else {
            query.and(w -> w.eq("owner_id", userId)
                    .or(q -> q.eq("scope", "SHARED").eq("review_status", "APPROVED")));
        }
        if (type != null && !type.isBlank()) {
            query.eq("type", type.trim().toUpperCase());
        }
        if (knowledgePointId != null && !knowledgePointId.isBlank()) {
            KnowledgePoint point = knowledgePointMapper.selectById(knowledgePointId.trim());
            if (point == null || course != null && !course.getId().equals(point.getCourseId())) {
                return AssessmentResponseCodes.error("知识点不存在或不属于该课程");
            }
            List<String> questionIds = questionKnowledgePointMapper.selectList(
                            new QueryWrapper<QuestionKnowledgePoint>()
                                    .eq("knowledge_point_id", point.getId()).select("question_id"))
                    .stream().map(QuestionKnowledgePoint::getQuestionId).toList();
            if (questionIds.isEmpty()) {
                return SaResult.data(toPage(pageNum, pageSize, 0, List.of()));
            }
            query.in("id", questionIds);
        }
        if (scope != null && !scope.isBlank()) {
            String normalizedScope = scope.trim().toUpperCase();
            if (!List.of("PERSONAL", "COURSE", "SHARED").contains(normalizedScope)) {
                return AssessmentResponseCodes.error("题目范围无效");
            }
            query.eq("scope", normalizedScope);
            if ("SHARED".equals(normalizedScope)) query.eq("review_status", "APPROVED");
        }
        IPage<Question> result = questionMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Question> data = result.getRecords()
                .stream().map(this::toQuestion).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    @Transactional
    public SaResult createQuestion(QuestionInput request) {
        if (!isTeacherOrAdmin()) return forbidden();
        String error = validateQuestion(request);
        if (error != null) return AssessmentResponseCodes.error(error);
        Course course = request.courseId() == null || request.courseId().isBlank()
                ? null : courseMapper.selectById(request.courseId());
        if (request.courseId() != null && !request.courseId().isBlank()
                && (course == null || !canManageWritable(course))) {
            return course == null ? AssessmentResponseCodes.error("课程不存在") : forbidden();
        }
        if (!validKnowledgePointIds(course == null ? null : course.getId(), request.knowledgePointIds())) {
            return AssessmentResponseCodes.error("知识点不存在或不属于该课程");
        }
        Question question = new Question();
        question.setId(UUID.randomUUID().toString());
        question.setCourseId(course == null ? null : course.getId());
        question.setOwnerId(StpUtil.getLoginIdAsString());
        question.setScope(course == null ? "PERSONAL" : "COURSE");
        question.setType(request.type().trim().toUpperCase());
        question.setStem(request.stem().trim());
        question.setAnswer(writeJson(normalizeAnswer(request.type(), request.answer())));
        question.setAnalysis(blankToNull(request.analysis()));
        question.setReviewStatus("NONE");
        question.setCreatedAt(LocalDateTime.now());
        questionMapper.insert(question);
        Map<String, String> optionIds = saveQuestionOptions(question.getId(), request.options());
        question.setAnswer(writeJson(normalizeAnswer(request.type(), mapOptionAnswers(request.answer(), optionIds))));
        questionMapper.updateById(question);
        saveQuestionKnowledgePoints(question.getId(), request.knowledgePointIds());
        return SaResult.data(toQuestion(question));
    }

    @Override
    public SaResult question(String questionId) {
        if (!isTeacherOrAdmin()) return forbidden();
        Question question = questionMapper.selectById(questionId);
        if (question == null) return AssessmentResponseCodes.error("题目不存在");
        if (!canManageQuestion(question)) return forbidden();
        return SaResult.data(toQuestion(question));
    }

    @Override
    @Transactional
    public SaResult updateQuestion(String questionId, QuestionInput request) {
        if (!isTeacherOrAdmin()) return forbidden();
        Question question = questionMapper.selectById(questionId);
        if (question == null) return AssessmentResponseCodes.error("题目不存在");
        if (!canWriteQuestion(question) || !StpUtil.getLoginIdAsString().equals(question.getOwnerId())
                && !StpUtil.hasRole("admin")) return forbidden();
        String requestedCourseId = request == null ? null : blankToNull(request.courseId());
        if (requestedCourseId != null && !Objects.equals(question.getCourseId(), requestedCourseId)) {
            return AssessmentResponseCodes.error("不能将题目移动到其他课程");
        }
        String error = validateQuestion(request);
        if (error != null) return AssessmentResponseCodes.error(error);
        Course course = question.getCourseId() == null ? null : courseMapper.selectById(question.getCourseId());
        if (!validKnowledgePointIds(course == null ? null : course.getId(), request.knowledgePointIds())) {
            return AssessmentResponseCodes.error("知识点不存在或不属于该课程");
        }
        question.setType(request.type().trim().toUpperCase());
        question.setStem(request.stem().trim());
        question.setAnalysis(blankToNull(request.analysis()));
        question.setReviewStatus("SHARED".equals(question.getScope()) ? "PENDING" : "NONE");
        question.setReviewReason(null);
        questionOptionMapper.delete(new QueryWrapper<QuestionOption>().eq("question_id", questionId));
        Map<String, String> optionIds = saveQuestionOptions(questionId, request.options());
        question.setAnswer(writeJson(normalizeAnswer(request.type(), mapOptionAnswers(request.answer(), optionIds))));
        questionKnowledgePointMapper.delete(new QueryWrapper<QuestionKnowledgePoint>().eq("question_id", questionId));
        saveQuestionKnowledgePoints(questionId, request.knowledgePointIds());
        if (questionMapper.updateById(question) != 1) {
            return AssessmentResponseCodes.error("更新题目失败");
        }
        return SaResult.data(toQuestion(question));
    }

    @Override
    @Transactional
    public SaResult deleteQuestion(String questionId) {
        if (!isTeacherOrAdmin()) return forbidden();
        Question question = questionMapper.selectById(questionId);
        if (question == null) return AssessmentResponseCodes.error("题目不存在");
        if (!canWriteQuestion(question)) return forbidden();
        if (paperQuestionMapper.selectCount(new QueryWrapper<PaperQuestion>().eq("question_id", questionId)) > 0
                || quizQuestionMapper.selectCount(new QueryWrapper<QuizQuestion>().eq("question_id", questionId)) > 0) {
            return AssessmentResponseCodes.error("题目已被试卷或测验引用，不能删除");
        }
        questionOptionMapper.delete(new QueryWrapper<QuestionOption>().eq("question_id", questionId));
        questionKnowledgePointMapper.delete(new QueryWrapper<QuestionKnowledgePoint>().eq("question_id", questionId));
        return questionMapper.deleteById(questionId) == 1 ? SaResult.ok() : AssessmentResponseCodes.error("删除题目失败");
    }

    @Override
    public SaResult submitShareReview(String questionId) {
        if (!isTeacherOrAdmin() || StpUtil.hasRole("admin")) return forbidden();
        Question question = questionMapper.selectById(questionId);
        if (question == null) return AssessmentResponseCodes.error("题目不存在");
        if (!canWriteQuestion(question)
                || !StpUtil.getLoginIdAsString().equals(question.getOwnerId())) return forbidden();
        if ("PENDING".equals(question.getReviewStatus())) return AssessmentResponseCodes.error("题目已在审核中");
        if ("APPROVED".equals(question.getReviewStatus())) {
            return AssessmentResponseCodes.error("已通过审核的题目无需重复提交");
        }
        question.setScope("SHARED");
        question.setReviewStatus("PENDING");
        question.setReviewReason(null);
        return questionMapper.updateById(question) == 1 ? SaResult.ok() : AssessmentResponseCodes.error("提交审核失败");
    }

    @Override
    public SaResult papers(Long pageNum, Long pageSize, String keyword) {
        if (!isTeacherOrAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AssessmentResponseCodes.error("分页参数无效");
        QueryWrapper<Paper> query = new QueryWrapper<Paper>()
                .eq(StpUtil.hasRole("admin") ? null : "owner_id",
                        StpUtil.hasRole("admin") ? null : StpUtil.getLoginIdAsString())
                .orderByDesc("created_at", "id");
        if (keyword != null && !keyword.isBlank()) query.like("name", keyword.trim());
        IPage<Paper> result = paperMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Paper> data = result.getRecords()
                .stream().map(this::toPaper).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    @Transactional
    public SaResult createPaper(PaperInput request) {
        if (!isTeacherOrAdmin()) return forbidden();
        String error = validatePaper(request);
        if (error != null) return AssessmentResponseCodes.error(error);
        List<Question> questions = resolveUsableQuestions(request.questions());
        if (questions == null) return AssessmentResponseCodes.error("试卷包含无权使用或不存在的题目");
        Paper paper = new Paper();
        paper.setId(UUID.randomUUID().toString());
        paper.setOwnerId(StpUtil.getLoginIdAsString());
        paper.setName(request.name().trim());
        paper.setStatus("DRAFT");
        paper.setCreatedAt(LocalDateTime.now());
        paperMapper.insert(paper);
        savePaperQuestions(paper.getId(), request.questions());
        return SaResult.data(new PaperCreated(paper.getId(), totalScore(request.questions())));
    }

    @Override
    public SaResult paper(String paperId) {
        if (!isTeacherOrAdmin()) return forbidden();
        Paper paper = paperMapper.selectById(paperId);
        if (paper == null) return AssessmentResponseCodes.error("试卷不存在");
        if (!canManagePaper(paper)) return forbidden();
        return SaResult.data(toPaper(paper));
    }

    @Override
    @Transactional
    public SaResult updatePaper(String paperId, PaperInput request) {
        if (!isTeacherOrAdmin()) return forbidden();
        Paper paper = paperMapper.selectById(paperId);
        if (paper == null) return AssessmentResponseCodes.error("试卷不存在");
        if (!canManagePaper(paper)) return forbidden();
        if (!"DRAFT".equals(paper.getStatus())) return AssessmentResponseCodes.error("只有草稿试卷可以编辑");
        String error = validatePaper(request);
        if (error != null) return AssessmentResponseCodes.error(error);
        if (resolveUsableQuestions(request.questions()) == null) {
            return AssessmentResponseCodes.error("试卷包含无权使用或不存在的题目");
        }
        paper.setName(request.name().trim());
        paperMapper.updateById(paper);
        paperQuestionMapper.delete(new QueryWrapper<PaperQuestion>().eq("paper_id", paperId));
        savePaperQuestions(paperId, request.questions());
        return SaResult.data(new PaperCreated(paperId, totalScore(request.questions())));
    }

    @Override
    @Transactional
    public SaResult deletePaper(String paperId) {
        if (!isTeacherOrAdmin()) return forbidden();
        Paper paper = paperMapper.selectById(paperId);
        if (paper == null) return AssessmentResponseCodes.error("试卷不存在");
        if (!canManagePaper(paper)) return forbidden();
        if (quizMapper.selectCount(new QueryWrapper<Quiz>().eq("paper_id", paperId)) > 0) {
            return AssessmentResponseCodes.error("试卷已被测验引用，不能删除");
        }
        paperQuestionMapper.delete(new QueryWrapper<PaperQuestion>().eq("paper_id", paperId));
        return paperMapper.deleteById(paperId) == 1 ? SaResult.ok() : AssessmentResponseCodes.error("删除试卷失败");
    }

    @Override
    public SaResult quizzes(String courseId, Long pageNum, Long pageSize, String status) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) return AssessmentResponseCodes.error("课程不存在");
        if (!canAccess(course)) return forbidden();
        if (!validPage(pageNum, pageSize)) return AssessmentResponseCodes.error("分页参数无效");
        QueryWrapper<Quiz> query = new QueryWrapper<Quiz>().eq("course_id", courseId)
                .orderByDesc("created_at", "id");
        if (!canManage(course)) query.ne("status", "DRAFT");
        if (status != null && !status.isBlank()) {
            String value = status.trim().toUpperCase();
            if (!List.of("DRAFT", "PUBLISHED", "IN_PROGRESS", "ENDED").contains(value)) {
                return AssessmentResponseCodes.error("测验状态无效");
            }
            if (!canManage(course) && "DRAFT".equals(value)) return forbidden();
            query.eq("status", value);
        }
        IPage<Quiz> result = quizMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Quiz> data = result.getRecords()
                .stream().map(this::toQuiz).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    public SaResult createQuiz(String courseId, Quiz request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) return AssessmentResponseCodes.error("课程不存在");
        if (!canManageWritable(course)) return forbidden();
        String error = validateQuiz(request);
        if (error != null) return AssessmentResponseCodes.error(error);
        Paper paper = paperMapper.selectById(request.getPaperId());
        if (paper == null || !canManagePaper(paper) || !usablePaperForCourse(paper, course)) {
            return AssessmentResponseCodes.error("试卷不存在或包含当前课程不可用的题目");
        }
        Quiz quiz = new Quiz();
        quiz.setId(UUID.randomUUID().toString());
        quiz.setCourseId(courseId);
        quiz.setPaperId(paper.getId());
        quiz.setTitle(request.getTitle().trim());
        quiz.setStartsAt(request.getStartsAt());
        quiz.setEndsAt(request.getEndsAt());
        quiz.setDurationMinutes(request.getDurationMinutes());
        quiz.setMaxAttempts(request.getMaxAttempts());
        quiz.setStatus("DRAFT");
        quiz.setResultsPublished(false);
        quiz.setAiEnabled(Boolean.TRUE.equals(request.getAiEnabled()));
        quiz.setAllowLateSubmission(Boolean.TRUE.equals(request.getAllowLateSubmission()));
        quiz.setCreatedAt(LocalDateTime.now());
        quizMapper.insert(quiz);
        return SaResult.data(toQuiz(quiz));
    }

    @Override
    public SaResult quiz(String quizId) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canAccess(course) || !canManage(course) && "DRAFT".equals(quiz.getStatus())) return forbidden();
        return SaResult.data(toQuiz(quiz));
    }

    @Override
    public SaResult updateQuiz(String quizId, Quiz request) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canManageWritable(course)) return forbidden();
        if (!"DRAFT".equals(quiz.getStatus())) return AssessmentResponseCodes.error("只有草稿测验可以编辑");
        String error = validateQuiz(request);
        if (error != null) return AssessmentResponseCodes.error(error);
        Paper paper = paperMapper.selectById(request.getPaperId());
        if (paper == null || !canManagePaper(paper) || !usablePaperForCourse(paper, course)) {
            return AssessmentResponseCodes.error("试卷不存在或包含当前课程不可用的题目");
        }
        quiz.setPaperId(paper.getId());
        quiz.setTitle(request.getTitle().trim());
        quiz.setStartsAt(request.getStartsAt());
        quiz.setEndsAt(request.getEndsAt());
        quiz.setDurationMinutes(request.getDurationMinutes());
        quiz.setMaxAttempts(request.getMaxAttempts());
        quiz.setAiEnabled(Boolean.TRUE.equals(request.getAiEnabled()));
        quiz.setAllowLateSubmission(Boolean.TRUE.equals(request.getAllowLateSubmission()));
        return quizMapper.updateById(quiz) == 1 ? SaResult.data(toQuiz(quiz)) : AssessmentResponseCodes.error("更新测验失败");
    }

    @Override
    @Transactional
    public SaResult updateLateSubmission(String quizId, LateSubmission request) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canManageWritable(course)) return forbidden();
        if (request == null || request.enabled() == null) {
            return AssessmentResponseCodes.error("补交开关不能为空");
        }
        if (!List.of("PUBLISHED", "IN_PROGRESS", "ENDED").contains(quiz.getStatus())) {
            return AssessmentResponseCodes.error("只有已发布或已结束的测验可以调整补交设置");
        }
        if (Boolean.TRUE.equals(quiz.getResultsPublished()) && request.enabled()) {
            return AssessmentResponseCodes.error("成绩公布后不能再开放补交");
        }
        quiz.setAllowLateSubmission(request.enabled());
        return quizMapper.updateById(quiz) == 1
                ? SaResult.data(toQuiz(quiz))
                : AssessmentResponseCodes.error("补交设置更新失败");
    }

    @Override
    @Transactional
    public SaResult publishQuiz(String quizId) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canManageWritable(course)) return forbidden();
        if (!"DRAFT".equals(quiz.getStatus())) return AssessmentResponseCodes.error("只有草稿测验可以发布");
        List<PaperQuestion> paperQuestions = paperQuestionMapper.selectList(new QueryWrapper<PaperQuestion>()
                .eq("paper_id", quiz.getPaperId()).orderByAsc("sort_order"));
        if (paperQuestions.isEmpty()) return AssessmentResponseCodes.error("试卷没有题目");
        for (PaperQuestion paperQuestion : paperQuestions) {
            Question question = questionMapper.selectById(paperQuestion.getQuestionId());
            if (question == null || !questionUsableForCourse(question, course)) {
                return AssessmentResponseCodes.error("试卷包含不可用于该课程的题目");
            }
            QuizQuestion snapshot = snapshotQuestion(quiz, paperQuestion, question);
            quizQuestionMapper.insert(snapshot);
        }
        quiz.setStatus("PUBLISHED");
        if (quizMapper.updateById(quiz) != 1) throw new IllegalStateException("Failed to publish quiz");
        notificationService.notifyCourseMembers(
                course.getId(),
                "QUIZ",
                quiz.getTitle(),
                "教师发布了新的课程测验。",
                "/pages/quiz-list?courseId=" + course.getId()
        );
        return SaResult.ok();
    }

    @Override
    @Transactional
    public SaResult endQuiz(String quizId) {
        Quiz quiz = loadQuizForUpdate(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canManageWritable(course)) return forbidden();
        boolean alreadyEnded = "ENDED".equals(quiz.getStatus());
        if (!alreadyEnded && !List.of("PUBLISHED", "IN_PROGRESS").contains(quiz.getStatus())) {
            return AssessmentResponseCodes.error("当前测验状态不能结束");
        }
        LocalDateTime now = LocalDateTime.now();
        List<QuizAttempt> attempts = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                .eq("quiz_id", quizId).eq("status", IN_PROGRESS).last("FOR UPDATE"));
        if (alreadyEnded && attempts.isEmpty()) return SaResult.ok();
        for (QuizAttempt attempt : attempts) submitAttempt(attempt, now);
        if (alreadyEnded) return SaResult.ok();
        quiz.setStatus("ENDED");
        return quizMapper.updateById(quiz) == 1 ? SaResult.ok() : AssessmentResponseCodes.error("结束测验失败");
    }

    @Override
    @Transactional
    public SaResult startAttempt(String quizId) {
        Quiz quiz = loadQuizForUpdate(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!isCourseWritable(course) || !StpUtil.hasRole("student")) return forbidden();
        String userId = StpUtil.getLoginIdAsString();
        if (!isMember(course)) return forbidden();
        List<QuizAttempt> existing = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                .eq("quiz_id", quizId).eq("user_id", userId).orderByDesc("attempt_no"));
        QuizAttempt active = existing.stream().filter(attempt -> IN_PROGRESS.equals(attempt.getStatus()))
                .findFirst().orElse(null);
        if (active != null) return SaResult.data(toStartResult(quiz, active));

        boolean lateSubmissionAllowed = Boolean.TRUE.equals(quiz.getAllowLateSubmission())
                && !Boolean.TRUE.equals(quiz.getResultsPublished());
        if (!List.of("PUBLISHED", "IN_PROGRESS").contains(quiz.getStatus())
                && !("ENDED".equals(quiz.getStatus()) && lateSubmissionAllowed)) {
            return AssessmentResponseCodes.error("测验当前未开放");
        }
        LocalDateTime now = LocalDateTime.now();
        boolean lateSubmissionPeriod = lateSubmissionAllowed
                && ("ENDED".equals(quiz.getStatus())
                || quiz.getEndsAt() != null && !now.isBefore(quiz.getEndsAt()));
        if ((quiz.getStartsAt() != null && now.isBefore(quiz.getStartsAt()))
                || (!lateSubmissionPeriod && quiz.getEndsAt() != null && !now.isBefore(quiz.getEndsAt()))) {
            return AssessmentResponseCodes.error("当前不在测验时间范围内");
        }
        int attemptLimit = quiz.getMaxAttempts() == null ? Integer.MAX_VALUE : quiz.getMaxAttempts();
        if (lateSubmissionPeriod && attemptLimit < Integer.MAX_VALUE) attemptLimit++;
        if (existing.size() >= attemptLimit) {
            return AssessmentResponseCodes.error("已达到测验作答次数上限");
        }
        int nextAttempt = existing.stream().map(QuizAttempt::getAttemptNo).max(Integer::compareTo).orElse(0) + 1;
        LocalDateTime deadline = lateSubmissionPeriod && quiz.getDurationMinutes() == null
                ? now.plusYears(100)
                : quiz.getDurationMinutes() == null ? quiz.getEndsAt()
                : now.plusMinutes(quiz.getDurationMinutes());
        if (!lateSubmissionPeriod && quiz.getEndsAt() != null
                && (deadline == null || deadline.isAfter(quiz.getEndsAt()))) {
            deadline = quiz.getEndsAt();
        }
        QuizAttempt attempt = new QuizAttempt();
        attempt.setId(UUID.randomUUID().toString());
        attempt.setQuizId(quizId);
        attempt.setUserId(userId);
        attempt.setAttemptNo(nextAttempt);
        attempt.setStartedAt(now);
        attempt.setDeadlineAt(deadline == null ? now.plusYears(100) : deadline);
        attempt.setStatus(IN_PROGRESS);
        try {
            attemptMapper.insert(attempt);
        } catch (DuplicateKeyException exception) {
            return AssessmentResponseCodes.error("作答记录已创建，请刷新后重试");
        }
        if (!"ENDED".equals(quiz.getStatus())) {
            quiz.setStatus("IN_PROGRESS");
            quizMapper.updateById(quiz);
        }
        return SaResult.data(toStartResult(quiz, attempt));
    }

    @Override
    public SaResult myAttempt(String attemptId) {
        QuizAttempt attempt = attemptMapper.selectById(attemptId);
        if (attempt == null) return AssessmentResponseCodes.error("作答记录不存在");
        Quiz quiz = quizMapper.selectById(attempt.getQuizId());
        if (!canAccessAttempt(attempt, quiz)) return forbidden();
        List<QuizAttemptAnswer> answers = answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>()
                .eq("attempt_id", attemptId));
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", quiz.getId()));
        Map<String, String> sourceIds = new HashMap<>();
        questions.forEach(question -> sourceIds.put(question.getId(), question.getQuestionId()));
        List<Answer> answerDtos = answers.stream().map(answer -> new Answer(
                sourceIds.get(answer.getQuizQuestionId()), readJson(answer.getAnswer()))).toList();
        Attempt attemptDto = Boolean.TRUE.equals(quiz.getResultsPublished()) ? toAttempt(attempt)
                : new Attempt(attempt.getId(), attempt.getQuizId(), attempt.getAttemptNo(), attempt.getStartedAt(),
                attempt.getDeadlineAt(), attempt.getStatus(), attempt.getSubmittedAt(), null, null, null);
        return SaResult.data(new AttemptDetail(attemptDto, answerDtos));
    }

    @Override
    @Transactional
    public SaResult saveAnswers(String attemptId, Answers request) {
        QuizAttempt attempt = loadAttemptForUpdate(attemptId);
        if (attempt == null) return AssessmentResponseCodes.error("作答记录不存在");
        if (!canWriteAttempt(attempt, quizMapper.selectById(attempt.getQuizId()))) return forbidden();
        LocalDateTime now = LocalDateTime.now();
        if (!IN_PROGRESS.equals(attempt.getStatus()) || !now.isBefore(attempt.getDeadlineAt())) {
            return AssessmentResponseCodes.error("作答已结束");
        }
        String error = saveAnswerDtos(attempt, request);
        if (error != null) return AssessmentResponseCodes.error(error);
        return SaResult.data(new Saved(now, attempt.getDeadlineAt()));
    }

    @Override
    @Transactional
    public SaResult submit(String attemptId, Answers request) {
        QuizAttempt attempt = loadAttemptForUpdate(attemptId);
        if (attempt == null) return AssessmentResponseCodes.error("作答记录不存在");
        if (!canWriteAttempt(attempt, quizMapper.selectById(attempt.getQuizId()))) return forbidden();
        if (!IN_PROGRESS.equals(attempt.getStatus())) return AssessmentResponseCodes.error("作答已提交");
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(attempt.getDeadlineAt())) {
            String error = saveAnswerDtos(attempt, request);
            if (error != null) return AssessmentResponseCodes.error(error);
        }
        submitAttempt(attempt, now);
        return SaResult.data(new Submitted(attempt.getId(), attempt.getStatus(), attempt.getSubmittedAt()));
    }

    @Override
    public SaResult attempts(String quizId, Long pageNum, Long pageSize, String status, String studentId) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        if (!canManage(courseMapper.selectById(quiz.getCourseId()))) return forbidden();
        if (!validPage(pageNum, pageSize)) return AssessmentResponseCodes.error("分页参数无效");
        QueryWrapper<QuizAttempt> query = new QueryWrapper<QuizAttempt>().eq("quiz_id", quizId)
                .orderByDesc("started_at", "id");
        if (status != null && !status.isBlank()) query.eq("status", status.trim().toUpperCase());
        if (studentId != null && !studentId.isBlank()) query.eq("user_id", studentId.trim());
        IPage<QuizAttempt> result = attemptMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<String> studentIds = result.getRecords().stream().map(QuizAttempt::getUserId).distinct().toList();
        Map<String, SysUser> students = studentIds.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user));
        List<Attempt> data = result.getRecords().stream().map(attempt -> {
            SysUser student = students.get(attempt.getUserId());
            return toAttempt(attempt, student == null || student.getName() == null || student.getName().isBlank()
                    ? attempt.getUserId() : student.getName());
        }).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    public SaResult teacherAttempt(String attemptId) {
        QuizAttempt attempt = attemptMapper.selectById(attemptId);
        if (attempt == null) return AssessmentResponseCodes.error("作答记录不存在");
        Quiz quiz = quizMapper.selectById(attempt.getQuizId());
        if (!canManage(courseMapper.selectById(quiz.getCourseId()))) return forbidden();
        SysUser user = userMapper.selectById(attempt.getUserId());
        Map<String, QuizAttemptAnswer> answers = new HashMap<>();
        answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>().eq("attempt_id", attemptId))
                .forEach(answer -> answers.put(answer.getQuizQuestionId(), answer));
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", quiz.getId()).orderByAsc("sort_order"));
        List<TeacherQuestion> questionDtos = questions.stream().map(question -> {
            QuizAttemptAnswer answer = answers.get(question.getId());
            return new TeacherQuestion(question.getQuestionId(), question.getType(), question.getStem(),
                    answer == null ? List.of() : readJson(answer.getAnswer()),
                    readJson(question.getAnswerSnapshot()),
                    answer == null ? null : answer.getScore(), question.getScore(),
                    answer == null ? null : answer.getComment());
        }).toList();
        return SaResult.data(new TeacherAttempt(toAttempt(attempt),
                new Student(user == null ? attempt.getUserId() : user.getId(),
                        user == null ? null : user.getName()), questionDtos));
    }

    @Override
    @Transactional
    public SaResult grade(String attemptId, Grades request) {
        QuizAttempt attempt = loadAttemptForUpdate(attemptId);
        if (attempt == null) return AssessmentResponseCodes.error("作答记录不存在");
        Quiz quiz = quizMapper.selectOne(new QueryWrapper<Quiz>().eq("id", attempt.getQuizId()).last("FOR UPDATE"));
        if (!canManageWritable(courseMapper.selectById(quiz.getCourseId()))) return forbidden();
        if (Boolean.TRUE.equals(quiz.getResultsPublished())) {
            return AssessmentResponseCodes.error("成绩已公布，不能修改批改结果");
        }
        if (!List.of(SUBMITTED, PENDING_GRADING, GRADED).contains(attempt.getStatus())) {
            return AssessmentResponseCodes.error("作答尚未提交，不能批改");
        }
        if (request == null || request.grades() == null || request.grades().isEmpty()) {
            return AssessmentResponseCodes.error("请提供需要批改的题目");
        }
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", quiz.getId()));
        Map<String, QuizQuestion> questionBySourceId = new HashMap<>();
        questions.forEach(question -> questionBySourceId.put(question.getQuestionId(), question));
        Set<String> seen = new HashSet<>();
        for (Grade grade : request.grades()) {
            QuizQuestion question = questionBySourceId.get(grade.questionId());
            if (question == null || !isSubjective(question.getType()) || !seen.add(grade.questionId())
                    || grade.score() == null || grade.score().signum() < 0
                    || grade.score().compareTo(question.getScore()) > 0
                    || grade.comment() != null && grade.comment().length() > 4000) {
                return AssessmentResponseCodes.error("批改内容包含无效题目、重复题目或超出分值范围");
            }
        }
        for (Grade grade : request.grades()) {
            QuizQuestion question = questionBySourceId.get(grade.questionId());
            QuizAttemptAnswer answer = answerFor(attempt.getId(), question.getId());
            if (answer == null) {
                answer = new QuizAttemptAnswer();
                answer.setAttemptId(attempt.getId());
                answer.setQuizQuestionId(question.getId());
                answer.setSavedAt(LocalDateTime.now());
                answerMapper.insert(answer);
            }
            answer.setScore(grade.score());
            answer.setComment(blankToNull(grade.comment()));
            answer.setGradingStatus("TEACHER_GRADED");
            answerMapper.update(null, new UpdateWrapper<QuizAttemptAnswer>()
                    .eq("attempt_id", attempt.getId()).eq("quiz_question_id", question.getId())
                    .set("score", grade.score()).set("comment", blankToNull(grade.comment()))
                    .set("grading_status", "TEACHER_GRADED").set("saved_at", LocalDateTime.now()));
        }
        List<QuizAttemptAnswer> allAnswers = answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>()
                .eq("attempt_id", attempt.getId()));
        BigDecimal objectiveScore = attempt.getObjectiveScore() == null ? BigDecimal.ZERO : attempt.getObjectiveScore();
        BigDecimal total = objectiveScore;
        boolean allGraded = true;
        for (QuizQuestion question : questions) {
            if (isSubjective(question.getType())) {
                QuizAttemptAnswer answer = allAnswers.stream()
                        .filter(item -> question.getId().equals(item.getQuizQuestionId())).findFirst().orElse(null);
                if (answer == null || answer.getScore() == null
                        || !"TEACHER_GRADED".equals(answer.getGradingStatus())) {
                    allGraded = false;
                } else {
                    total = total.add(answer.getScore());
                }
            }
        }
        attempt.setStatus(allGraded ? GRADED : PENDING_GRADING);
        if (allGraded) attempt.setTotalScore(total);
        attemptMapper.updateById(attempt);
        return SaResult.data(new GradeResult(attemptId, attempt.getStatus(), attempt.getTotalScore()));
    }

    @Override
    @Transactional
    public SaResult publishResults(String quizId) {
        Quiz quiz = quizMapper.selectOne(new QueryWrapper<Quiz>().eq("id", quizId).last("FOR UPDATE"));
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canManageWritable(course)) return forbidden();
        if (!"ENDED".equals(quiz.getStatus())) return AssessmentResponseCodes.error("请先结束测验再公布成绩");
        if (Boolean.TRUE.equals(quiz.getResultsPublished())) return AssessmentResponseCodes.error("成绩已经公布");
        if (attemptMapper.selectCount(new QueryWrapper<QuizAttempt>().eq("quiz_id", quizId)
                .eq("status", IN_PROGRESS)) > 0) return AssessmentResponseCodes.error("仍有进行中的作答");
        if (attemptMapper.selectCount(new QueryWrapper<QuizAttempt>().eq("quiz_id", quizId)
                .isNull("total_score").isNotNull("submitted_at")) > 0) {
            return AssessmentResponseCodes.error("仍有未完成批改的作答");
        }
        quiz.setResultsPublished(true);
        if (quizMapper.updateById(quiz) != 1) return AssessmentResponseCodes.error("公布成绩失败");
        notificationService.notifyCourseMembers(
                course.getId(),
                "QUIZ_RESULT",
                quiz.getTitle(),
                "教师已公布测验成绩，请进入课程测验查看。",
                "/pages/quiz-list?courseId=" + course.getId()
        );
        return SaResult.ok();
    }

    @Override
    public SaResult myResults(String quizId) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) return AssessmentResponseCodes.error("测验不存在");
        if (!Boolean.TRUE.equals(quiz.getResultsPublished())) return AssessmentResponseCodes.error("成绩尚未公布");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!StpUtil.hasRole("student") || !isMember(course)) return forbidden();
        String userId = StpUtil.getLoginIdAsString();
        List<QuizAttempt> attempts = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                .eq("quiz_id", quizId).eq("user_id", userId).orderByDesc("attempt_no"));
        List<StudentResult> results = new ArrayList<>();
        for (QuizAttempt attempt : attempts) {
            Map<String, QuizAttemptAnswer> answers = new HashMap<>();
            answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>().eq("attempt_id", attempt.getId()))
                    .forEach(answer -> answers.put(answer.getQuizQuestionId(), answer));
            List<ResultQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                            .eq("quiz_id", quizId).orderByAsc("sort_order"))
                    .stream().map(question -> {
                        QuizAttemptAnswer answer = answers.get(question.getId());
                        return new ResultQuestion(question.getQuestionId(), question.getStem(),
                                answer == null ? null : answer.getScore(), question.getScore(),
                                answer == null ? null : answer.getGradingStatus(),
                                readJson(question.getAnswerSnapshot()), question.getAnalysisSnapshot());
                    }).toList();
            results.add(new StudentResult(toAttempt(attempt), questions));
        }
        return SaResult.data(results);
    }

    @Override
    public SaResult wrongQuestions(String courseId, Long pageNum, Long pageSize,
                                   String quizId, String knowledgePointId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) return AssessmentResponseCodes.error("课程不存在");
        if (!isMember(course) || !StpUtil.hasRole("student")) return forbidden();
        if (!validPage(pageNum, pageSize)) return AssessmentResponseCodes.error("分页参数无效");
        QueryWrapper<Quiz> quizQuery = new QueryWrapper<Quiz>().eq("course_id", courseId)
                .eq("results_published", true);
        if (quizId != null && !quizId.isBlank()) quizQuery.eq("id", quizId.trim());
        List<Quiz> quizzes = quizMapper.selectList(quizQuery);
        if (quizzes.isEmpty()) return SaResult.data(toPage(pageNum, pageSize, 0, List.of()));
        List<String> quizIds = quizzes.stream().map(Quiz::getId).toList();
        List<QuizAttempt> attempts = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                .in("quiz_id", quizIds).eq("user_id", StpUtil.getLoginIdAsString())
                .isNotNull("submitted_at").orderByDesc("attempt_no"));
        List<WrongQuestion> wrong = new ArrayList<>();
        for (QuizAttempt attempt : attempts) {
            Quiz quiz = quizzes.stream().filter(item -> item.getId().equals(attempt.getQuizId())).findFirst().orElseThrow();
            Map<String, QuizAttemptAnswer> answers = new HashMap<>();
            answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>().eq("attempt_id", attempt.getId()))
                    .forEach(answer -> answers.put(answer.getQuizQuestionId(), answer));
            for (QuizQuestion question : quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                    .eq("quiz_id", quiz.getId()))) {
                QuizAttemptAnswer answer = answers.get(question.getId());
                if (answer == null || answer.getScore() == null || question.getScore() == null
                        || answer.getScore().compareTo(question.getScore()) >= 0) continue;
                List<String> knowledgeIds = readJson(question.getKnowledgePointsSnapshot());
                if (knowledgePointId != null && !knowledgePointId.isBlank()
                        && !knowledgeIds.contains(knowledgePointId.trim())) continue;
                wrong.add(new WrongQuestion(question.getQuestionId(), quiz.getId(), question.getStem(),
                        readJson(answer.getAnswer()), question.getAnalysisSnapshot(), knowledgeIds));
            }
        }
        List<WrongQuestion> unique = wrong.stream().collect(java.util.stream.Collectors.toMap(
                item -> item.quizId() + ":" + item.questionId(), item -> item, (first, ignored) -> first))
                .values().stream().sorted(Comparator.comparing(WrongQuestion::quizId)
                        .thenComparing(WrongQuestion::questionId)).toList();
        int from = Math.toIntExact(Math.min((pageNum - 1) * pageSize, unique.size()));
        int to = Math.toIntExact(Math.min(from + pageSize, unique.size()));
        return SaResult.data(toPage(pageNum, pageSize, unique.size(), unique.subList(from, to)));
    }

    @Override
    public SaResult wrongQuestionFilters(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) return AssessmentResponseCodes.error("课程不存在");
        if (!isMember(course) || !StpUtil.hasRole("student")) return forbidden();
        List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.KnowledgePoint> points =
                knowledgePointMapper.selectList(new QueryWrapper<KnowledgePoint>()
                                .eq("course_id", courseId).orderByAsc("parent_id", "name", "id"))
                        .stream().map(point -> new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.KnowledgePoint(
                                point.getId(), point.getName(), point.getParentId())).toList();
        List<QuizOption> quizzes = quizMapper.selectList(new QueryWrapper<Quiz>()
                        .eq("course_id", courseId).eq("results_published", true)
                        .orderByDesc("created_at", "id"))
                .stream().map(quiz -> new QuizOption(quiz.getId(), quiz.getTitle())).toList();
        return SaResult.data(new WrongQuestionFilters(points, quizzes));
    }

    private String saveAnswerDtos(QuizAttempt attempt, Answers request) {
        if (request == null || request.answers() == null) return null;
        Quiz quiz = quizMapper.selectById(attempt.getQuizId());
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", quiz.getId()));
        Map<String, QuizQuestion> questionBySourceId = new HashMap<>();
        questions.forEach(question -> questionBySourceId.put(question.getQuestionId(), question));
        Set<String> seen = new HashSet<>();
        for (Answer item : request.answers()) {
            QuizQuestion question = item == null ? null : questionBySourceId.get(item.questionId());
            if (question == null || !seen.add(item.questionId()) || item.answer() != null
                    && item.answer().stream().anyMatch(value -> value == null || value.length() > 2000)) {
                return "答案包含无效题目、重复题目或格式错误";
            }
        }
        for (Answer item : request.answers()) {
            QuizQuestion question = questionBySourceId.get(item.questionId());
            QuizAttemptAnswer existing = answerFor(attempt.getId(), question.getId());
            QuizAttemptAnswer answer = existing == null ? new QuizAttemptAnswer() : existing;
            answer.setAttemptId(attempt.getId());
            answer.setQuizQuestionId(question.getId());
            answer.setAnswer(item.answer() == null ? null : writeJson(normalizeAnswer(question.getType(), item.answer())));
            answer.setScore(null);
            answer.setComment(null);
            answer.setGradingStatus(null);
            answer.setSavedAt(LocalDateTime.now());
            if (existing == null) answerMapper.insert(answer);
            else answerMapper.update(null, new UpdateWrapper<QuizAttemptAnswer>()
                    .eq("attempt_id", attempt.getId()).eq("quiz_question_id", question.getId())
                    .set("answer", answer.getAnswer()).set("score", null).set("comment", null)
                    .set("grading_status", null).set("saved_at", answer.getSavedAt()));
        }
        return null;
    }

    private void submitAttempt(QuizAttempt attempt, LocalDateTime now) {
        if (!IN_PROGRESS.equals(attempt.getStatus())) return;
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", attempt.getQuizId()));
        BigDecimal objectiveScore = BigDecimal.ZERO;
        boolean needsGrading = false;
        for (QuizQuestion question : questions) {
            QuizAttemptAnswer answer = answerFor(attempt.getId(), question.getId());
            if (answer == null) {
                answer = new QuizAttemptAnswer();
                answer.setAttemptId(attempt.getId());
                answer.setQuizQuestionId(question.getId());
                answer.setSavedAt(now);
            }
            if (isSubjective(question.getType())) {
                needsGrading = true;
                if (answer.getGradingStatus() == null) answer.setGradingStatus("PENDING_GRADING");
            } else {
                BigDecimal score = answerMatches(answer.getAnswer(), question.getAnswerSnapshot())
                        ? question.getScore() : BigDecimal.ZERO;
                answer.setScore(score);
                answer.setGradingStatus("AUTO_GRADED");
                objectiveScore = objectiveScore.add(score);
            }
            if (answerFor(attempt.getId(), question.getId()) == null) answerMapper.insert(answer);
            else answerMapper.update(null, new UpdateWrapper<QuizAttemptAnswer>()
                    .eq("attempt_id", attempt.getId()).eq("quiz_question_id", question.getId())
                    .set("score", answer.getScore()).set("grading_status", answer.getGradingStatus())
                    .set("saved_at", now));
        }
        String status = needsGrading ? PENDING_GRADING : SUBMITTED;
        BigDecimal totalScore = needsGrading ? null : objectiveScore;
        int updated = attemptMapper.update(null, new UpdateWrapper<QuizAttempt>()
                .eq("id", attempt.getId())
                .eq("status", IN_PROGRESS)
                .set("objective_score", objectiveScore)
                .set("total_score", totalScore)
                .set("submitted_at", now)
                .set("status", status));
        if (updated != 1) {
            throw new IllegalStateException("Failed to finalize quiz attempt");
        }
        attempt.setObjectiveScore(objectiveScore);
        attempt.setTotalScore(totalScore);
        attempt.setSubmittedAt(now);
        attempt.setStatus(status);
    }

    private boolean answerMatches(String answerJson, String expectedJson) {
        List<String> answer = readJson(answerJson);
        List<String> expected = readJson(expectedJson);
        answer = normalizeTrueFalseAnswer(answer);
        expected = normalizeTrueFalseAnswer(expected);
        return answer != null && expected != null && new HashSet<>(answer).equals(new HashSet<>(expected))
                && answer.size() == expected.size();
    }

    private QuizAttempt loadAttemptForUpdate(String attemptId) {
        return attemptMapper.selectOne(new QueryWrapper<QuizAttempt>().eq("id", attemptId).last("FOR UPDATE"));
    }

    private Quiz loadQuizForUpdate(String quizId) {
        return quizMapper.selectOne(new QueryWrapper<Quiz>().eq("id", quizId).last("FOR UPDATE"));
    }

    private StartResult toStartResult(com.tshh.classCore.assessment.entity.Quiz quiz, QuizAttempt attempt) {
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", quiz.getId()).orderByAsc("sort_order"));
        List<StudentQuestion> studentQuestions = questions.stream().map(question -> new StudentQuestion(
                question.getQuestionId(), question.getType(), question.getStem(),
                readJsonOptions(question.getOptionsSnapshot()), question.getScore())).toList();
        boolean timed = quiz.getDurationMinutes() != null
                || quiz.getEndsAt() != null && quiz.getEndsAt().equals(attempt.getDeadlineAt());
        return new StartResult(toAttempt(attempt), studentQuestions, LocalDateTime.now(), quiz.getAiEnabled(), timed);
    }

    private QuizQuestion snapshotQuestion(com.tshh.classCore.assessment.entity.Quiz quiz,
                                          com.tshh.classCore.assessment.entity.PaperQuestion paperQuestion,
                                          Question question) {
        QuizQuestion snapshot = new QuizQuestion();
        snapshot.setId(UUID.randomUUID().toString());
        snapshot.setQuizId(quiz.getId());
        snapshot.setQuestionId(question.getId());
        snapshot.setType(question.getType());
        snapshot.setStem(question.getStem());
        snapshot.setOptionsSnapshot(writeJson(questionOptionMapper.selectList(new QueryWrapper<QuestionOption>()
                .eq("question_id", question.getId()).orderByAsc("sort_order")).stream()
                .map(option -> new Option(option.getId(), option.getContent())).toList()));
        snapshot.setAnswerSnapshot(question.getAnswer());
        snapshot.setAnalysisSnapshot(question.getAnalysis());
        snapshot.setKnowledgePointsSnapshot(writeJson(questionKnowledgePointMapper
                .selectList(new QueryWrapper<QuestionKnowledgePoint>().eq("question_id", question.getId()))
                .stream().map(QuestionKnowledgePoint::getKnowledgePointId).toList()));
        snapshot.setScore(paperQuestion.getScore());
        snapshot.setSortOrder(paperQuestion.getSortOrder());
        return snapshot;
    }

    private com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Question toQuestion(Question question) {
        List<Option> options = questionOptionMapper.selectList(new QueryWrapper<QuestionOption>()
                        .eq("question_id", question.getId()).orderByAsc("sort_order"))
                .stream().map(option -> new Option(option.getId(), option.getContent())).toList();
        List<String> knowledgeIds = questionKnowledgePointMapper.selectList(new QueryWrapper<QuestionKnowledgePoint>()
                .eq("question_id", question.getId())).stream().map(QuestionKnowledgePoint::getKnowledgePointId).toList();
        return new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Question(
                question.getId(), question.getOwnerId(), question.getScope(), question.getType(), question.getStem(),
                options, readJson(question.getAnswer()), question.getAnalysis(), knowledgeIds, question.getReviewStatus(),
                question.getReviewReason());
    }

    private com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Paper toPaper(
            com.tshh.classCore.assessment.entity.Paper paper) {
        List<com.tshh.classCore.assessment.entity.PaperQuestion> questions = paperQuestionMapper
                .selectList(new QueryWrapper<com.tshh.classCore.assessment.entity.PaperQuestion>()
                .eq("paper_id", paper.getId()).orderByAsc("sort_order"));
        List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion> items = questions.stream()
                .map(question -> new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion(
                        question.getQuestionId(), question.getScore())).toList();
        return new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Paper(
                paper.getId(), paper.getName(), items,
                questions.stream().map(com.tshh.classCore.assessment.entity.PaperQuestion::getScore)
                        .reduce(BigDecimal.ZERO, BigDecimal::add),
                paper.getStatus());
    }

    private com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Quiz toQuiz(
            com.tshh.classCore.assessment.entity.Quiz quiz) {
        return new com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Quiz(
                quiz.getId(), quiz.getCourseId(), quiz.getPaperId(), quiz.getTitle(), quiz.getStartsAt(),
                quiz.getEndsAt(), quiz.getDurationMinutes(), quiz.getMaxAttempts(), quiz.getStatus(),
                quiz.getResultsPublished(), quiz.getAiEnabled(), quiz.getAllowLateSubmission());
    }

    private Attempt toAttempt(QuizAttempt attempt) {
        return toAttempt(attempt, null);
    }

    private Attempt toAttempt(QuizAttempt attempt, String studentName) {
        return new Attempt(attempt.getId(), attempt.getQuizId(), attempt.getAttemptNo(), attempt.getStartedAt(),
                attempt.getDeadlineAt(), attempt.getStatus(), attempt.getSubmittedAt(),
                attempt.getObjectiveScore(), attempt.getTotalScore(), studentName);
    }

    private QuizAttemptAnswer answerFor(String attemptId, String quizQuestionId) {
        return answerMapper.selectOne(new QueryWrapper<QuizAttemptAnswer>().eq("attempt_id", attemptId)
                .eq("quiz_question_id", quizQuestionId));
    }

    private List<Question> resolveUsableQuestions(
            List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion> requests) {
        List<Question> questions = new ArrayList<>();
        for (com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion request : requests) {
            Question question = request == null ? null : questionMapper.selectById(request.questionId());
            boolean approvedShared = question != null && "SHARED".equals(question.getScope())
                    && "APPROVED".equals(question.getReviewStatus());
            if (question == null || !canManageQuestion(question) && !approvedShared) return null;
            questions.add(question);
        }
        return questions;
    }

    private void savePaperQuestions(String paperId,
                                    List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion> questions) {
        for (int i = 0; i < questions.size(); i++) {
            com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion source = questions.get(i);
            com.tshh.classCore.assessment.entity.PaperQuestion item =
                    new com.tshh.classCore.assessment.entity.PaperQuestion();
            item.setPaperId(paperId);
            item.setQuestionId(source.questionId());
            item.setScore(source.score());
            item.setSortOrder(i);
            paperQuestionMapper.insert(item);
        }
    }

    private Map<String, String> saveQuestionOptions(String questionId, List<Option> options) {
        Map<String, String> optionIds = new HashMap<>();
        if (options == null) return optionIds;
        for (int i = 0; i < options.size(); i++) {
            Option source = options.get(i);
            QuestionOption option = new QuestionOption();
            option.setId(UUID.randomUUID().toString());
            option.setQuestionId(questionId);
            option.setContent(source.content().trim());
            option.setSortOrder(i);
            questionOptionMapper.insert(option);
            optionIds.put(source.id().trim(), option.getId());
        }
        return optionIds;
    }

    private void saveQuestionKnowledgePoints(String questionId, List<String> pointIds) {
        if (pointIds == null) return;
        for (String id : pointIds) {
            QuestionKnowledgePoint link = new QuestionKnowledgePoint();
            link.setQuestionId(questionId);
            link.setKnowledgePointId(id);
            questionKnowledgePointMapper.insert(link);
        }
    }

    private boolean usablePaperForCourse(Paper paper, Course course) {
        List<PaperQuestion> questions = paperQuestionMapper.selectList(new QueryWrapper<PaperQuestion>()
                .eq("paper_id", paper.getId()));
        return !questions.isEmpty() && questions.stream().map(item -> questionMapper.selectById(item.getQuestionId()))
                .allMatch(question -> question != null && questionUsableForCourse(question, course));
    }

    private boolean questionUsableForCourse(Question question, Course course) {
        if (StpUtil.hasRole("admin")) return true;
        if (question.getCourseId() != null && question.getCourseId().equals(course.getId())) return true;
        if ("SHARED".equals(question.getScope()) && "APPROVED".equals(question.getReviewStatus())) return true;
        return StpUtil.getLoginIdAsString().equals(question.getOwnerId()) && question.getCourseId() == null;
    }

    private boolean canManageQuestion(Question question) {
        if (StpUtil.hasRole("admin")) return true;
        if (question.getCourseId() == null) {
            return StpUtil.getLoginIdAsString().equals(question.getOwnerId());
        }
        return StpUtil.hasRole("teacher")
                && StpUtil.getLoginIdAsString().equals(question.getOwnerId())
                && canManage(courseMapper.selectById(question.getCourseId()));
    }

    private boolean canWriteQuestion(Question question) {
        if (!canManageQuestion(question)) return false;
        return question.getCourseId() == null
                || isCourseWritable(courseMapper.selectById(question.getCourseId()));
    }

    private boolean canManagePaper(Paper paper) {
        return StpUtil.hasRole("admin") || (StpUtil.hasRole("teacher")
                && StpUtil.getLoginIdAsString().equals(paper.getOwnerId()));
    }

    private boolean canAccess(Course course) {
        return course != null && (canManage(course) || isMember(course));
    }

    private boolean canManage(Course course) {
        return course != null && (StpUtil.hasRole("admin")
                || StpUtil.hasRole("teacher")
                && StpUtil.getLoginIdAsString().equals(course.getTeacherId()));
    }

    private boolean canManageWritable(Course course) {
        return isCourseWritable(course) && canManage(course);
    }

    private boolean isCourseWritable(Course course) {
        return course != null && !"ARCHIVED".equals(course.getStatus());
    }

    private boolean isTeacherOrAdmin() {
        return StpUtil.hasRole("teacher") || StpUtil.hasRole("admin");
    }

    private boolean isMember(Course course) {
        if (course == null) return false;
        if (canManage(course)) return true;
        return memberMapper.selectCount(new QueryWrapper<CourseMember>().eq("course_id", course.getId())
                .eq("user_id", StpUtil.getLoginIdAsString()).eq("status", ACTIVE_MEMBER)) > 0;
    }

    private boolean canAccessAttempt(QuizAttempt attempt, Quiz quiz) {
        return attempt != null && quiz != null
                && StpUtil.getLoginIdAsString().equals(attempt.getUserId())
                && isMember(courseMapper.selectById(quiz.getCourseId()));
    }

    private boolean canWriteAttempt(QuizAttempt attempt, Quiz quiz) {
        if (!canAccessAttempt(attempt, quiz)) return false;
        return isCourseWritable(courseMapper.selectById(quiz.getCourseId()));
    }

    private boolean validParent(String courseId, String parentId) {
        if (parentId == null) return true;
        KnowledgePoint parent = knowledgePointMapper.selectById(parentId);
        return parent != null && courseId.equals(parent.getCourseId());
    }

    private boolean isDescendant(String ancestorId, String candidateParentId) {
        String currentId = candidateParentId;
        Set<String> seen = new HashSet<>();
        while (currentId != null && seen.add(currentId)) {
            if (ancestorId.equals(currentId)) return true;
            KnowledgePoint current = knowledgePointMapper.selectById(currentId);
            currentId = current == null ? null : current.getParentId();
        }
        return false;
    }

    private boolean validKnowledgePointIds(String courseId, List<String> ids) {
        if (ids == null || ids.isEmpty()) return true;
        if (courseId == null) return false;
        List<String> unique = ids.stream().distinct().toList();
        return unique.size() == ids.size() && knowledgePointMapper.selectCount(new QueryWrapper<KnowledgePoint>()
                .eq("course_id", courseId).in("id", unique)) == unique.size();
    }

    private String validateKnowledgePoint(KnowledgePoint request) {
        return request == null || request.getName() == null || request.getName().isBlank()
                || request.getName().trim().length() > 200 ? "知识点名称不能为空且不能超过 200 个字符" : null;
    }

    private String validateQuestion(QuestionInput request) {
        if (request == null || request.type() == null || request.stem() == null || request.stem().isBlank()
                || request.stem().length() > 10000) return "题型和题干不能为空，题干不能超过 10000 个字符";
        String type = request.type().trim().toUpperCase();
        if (!List.of("SINGLE", "MULTIPLE", "TRUE_FALSE", "SUBJECTIVE").contains(type)) {
            return "题型无效";
        }
        List<Option> options = request.options() == null ? List.of() : request.options();
        if (List.of("SINGLE", "MULTIPLE").contains(type)) {
            if (options.size() < 2 || options.size() > 50
                    || options.stream().anyMatch(option -> option == null || option.id() == null
                    || option.id().isBlank() || option.content() == null || option.content().isBlank()
                    || option.content().length() > 1000)
                    || options.stream().map(Option::id).distinct().count() != options.size()) {
                return "选择题需要 2 到 50 个具有唯一编号的有效选项";
            }
            List<String> answers = request.answer() == null ? List.of() : request.answer();
            if (answers.isEmpty() || answers.stream().distinct().count() != answers.size()
                    || !options.stream().map(Option::id).toList().containsAll(answers)
                    || "SINGLE".equals(type) && answers.size() != 1) {
                return "标准答案必须引用本题选项，且单选题只能有一个答案";
            }
        } else if (!options.isEmpty()) {
            return "判断题或主观题不应包含选项";
        } else if ("TRUE_FALSE".equals(type)
                && (request.answer() == null || request.answer().size() != 1
                || request.answer().get(0) == null
                || !List.of("true", "false").contains(request.answer().get(0).toLowerCase()))) {
            return "判断题标准答案必须为 true 或 false";
        }
        if (request.knowledgePointIds() != null && request.knowledgePointIds().stream().anyMatch(
                id -> id == null || id.isBlank())) return "知识点编号无效";
        return null;
    }

    private String validatePaper(PaperInput request) {
        if (request == null || request.name() == null || request.name().isBlank()
                || request.name().trim().length() > 200 || request.questions() == null
                || request.questions().isEmpty() || request.questions().size() > 200) {
            return "试卷名称或题目列表无效";
        }
        if (request.questions().stream().anyMatch(item -> item == null || item.questionId() == null
                || item.questionId().isBlank() || item.score() == null || item.score().signum() <= 0)
                || request.questions().stream().map(
                com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion::questionId).distinct().count()
                != request.questions().size()) return "试卷题目编号或分值无效，题目不能重复";
        return null;
    }

    private String validateQuiz(Quiz request) {
        if (request == null || request.getPaperId() == null || request.getPaperId().isBlank()
                || request.getTitle() == null || request.getTitle().isBlank() || request.getTitle().trim().length() > 200) {
            return "试卷编号和测验标题不能为空";
        }
        if (request.getStartsAt() != null && request.getEndsAt() != null
                && !request.getEndsAt().isAfter(request.getStartsAt())) return "测验结束时间必须晚于开始时间";
        if (request.getDurationMinutes() != null && request.getDurationMinutes() <= 0) return "作答时长必须大于 0";
        if (request.getMaxAttempts() != null && request.getMaxAttempts() <= 0) return "最多作答次数必须大于 0";
        return null;
    }

    private boolean isSubjective(String type) {
        return "SUBJECTIVE".equalsIgnoreCase(type) || "ESSAY".equalsIgnoreCase(type);
    }

    private BigDecimal totalScore(
            List<com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion> questions) {
        return questions.stream()
                .map(com.tshh.classCore.assessment.entity.dto.AssessmentDtos.PaperQuestion::score)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<Option> readJsonOptions(String value) {
        if (value == null || value.isBlank()) return List.of();
        try {
            return objectMapper.readValue(value, new TypeReference<>() {});
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid option snapshot JSON", exception);
        }
    }

    private List<String> readJson(String value) {
        if (value == null || value.isBlank() || "null".equals(value.trim())) return null;
        try {
            return objectMapper.readValue(value, new TypeReference<>() {});
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid assessment answer JSON", exception);
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to serialize assessment data", exception);
        }
    }

    private List<String> normalizeAnswer(String type, List<String> answer) {
        return "TRUE_FALSE".equalsIgnoreCase(type) ? normalizeTrueFalseAnswer(answer) : answer;
    }

    private List<String> normalizeTrueFalseAnswer(List<String> answer) {
        if (answer == null) return null;
        return answer.stream().map(value -> value == null ? null : value.trim().toLowerCase()).toList();
    }

    private List<String> mapOptionAnswers(List<String> answers, Map<String, String> optionIds) {
        if (answers == null || optionIds.isEmpty()) return answers;
        return answers.stream().map(answer -> optionIds.getOrDefault(answer, answer)).toList();
    }

    private <T> PageEntity<T> toPage(Long pageNum, Long pageSize, long total, List<T> data) {
        PageEntity<T> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private boolean validPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0 && pageSize != null && pageSize >= 1
                && pageSize <= MAX_PAGE_SIZE && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private SaResult forbidden() {
        return AssessmentResponseCodes.error("无权执行此操作");
    }
}
