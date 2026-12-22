package com.tshh.classCore.assessment.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.GradeCorrectionItem;
import com.tshh.classCore.assessment.entity.GradeCorrectionRequest;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.QuizAttemptAnswer;
import com.tshh.classCore.assessment.entity.QuizQuestion;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Grade;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.GradeCorrectionCandidate;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.GradeCorrectionInput;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.GradeCorrectionItemView;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.GradeCorrectionRequestView;
import com.tshh.classCore.assessment.entity.dto.AssessmentDtos.Grades;
import com.tshh.classCore.assessment.mapper.GradeCorrectionItemMapper;
import com.tshh.classCore.assessment.mapper.GradeCorrectionRequestMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptAnswerMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.notification.service.NotificationService;
import com.tshh.classCore.common.entity.PageEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradeCorrectionService {
    private static final String PENDING = "PENDING";
    private static final String GRADED = "GRADED";
    private static final String TEACHER_GRADED = "TEACHER_GRADED";

    private final GradeCorrectionRequestMapper requestMapper;
    private final GradeCorrectionItemMapper itemMapper;
    private final QuizAttemptMapper attemptMapper;
    private final QuizMapper quizMapper;
    private final QuizQuestionMapper quizQuestionMapper;
    private final QuizAttemptAnswerMapper answerMapper;
    private final CourseMapper courseMapper;
    private final SysUserMapper userMapper;
    private final NotificationService notificationService;

    @Transactional
    public SaResult createRequest(GradeCorrectionInput input) {
        if (!StpUtil.hasRole("admin")) return SaResult.error("仅管理员可以发起成绩更正");
        if (input == null || !StringUtils.hasText(input.attemptId())
                || input.reason() == null || input.reason().trim().length() < 5
                || input.reason().trim().length() > 1000) {
            return SaResult.error("请提供作答记录和至少 5 个字符的更正原因");
        }
        QuizAttempt attempt = attemptMapper.selectOne(new QueryWrapper<QuizAttempt>()
                .eq("id", input.attemptId().trim()).last("FOR UPDATE"));
        if (attempt == null) return SaResult.error("作答记录不存在");
        Quiz quiz = quizMapper.selectOne(new QueryWrapper<Quiz>()
                .eq("id", attempt.getQuizId()).last("FOR UPDATE"));
        if (quiz == null || !Boolean.TRUE.equals(quiz.getResultsPublished())) {
            return SaResult.error("仅已公布成绩的测验可以申请更正");
        }
        if (!GRADED.equals(attempt.getStatus())) return SaResult.error("作答尚未完成批改");
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (course == null) return SaResult.error("课程不存在");
        if (requestMapper.selectCount(new QueryWrapper<GradeCorrectionRequest>()
                .eq("attempt_id", attempt.getId()).eq("status", PENDING)) > 0) {
            return SaResult.error("该作答已有待处理的成绩更正申请");
        }
        GradeCorrectionRequest request = new GradeCorrectionRequest();
        request.setId(UUID.randomUUID().toString());
        request.setQuizId(quiz.getId());
        request.setAttemptId(attempt.getId());
        request.setStudentId(attempt.getUserId());
        request.setTeacherId(course.getTeacherId());
        request.setRequestedByAdminId(StpUtil.getLoginIdAsString());
        request.setReason(input.reason().trim());
        request.setStatus(PENDING);
        request.setCreatedAt(LocalDateTime.now());
        requestMapper.insert(request);
        notificationService.notifyUser(course.getTeacherId(), "GRADE_CORRECTION",
                "有一项成绩更正待处理", "管理员已发起成绩更正，请核对原因并处理。",
                "/pages/quiz-list?courseId=" + course.getId());
        return SaResult.data(toView(request));
    }

    public SaResult adminRequests(Long pageNum, Long pageSize, String status) {
        if (!StpUtil.hasRole("admin")) return SaResult.error("仅管理员可以查看成绩更正记录");
        return pageRequests(pageNum, pageSize, null, status);
    }

    public SaResult eligibleAttempts(Long pageNum, Long pageSize, String courseId) {
        if (!StpUtil.hasRole("admin")) return SaResult.error("仅管理员可以选择已公布成绩");
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1 || pageSize > 100) {
            return SaResult.error("分页参数无效");
        }
        QueryWrapper<Quiz> quizQuery = new QueryWrapper<Quiz>().eq("results_published", true)
                .eq("status", "ENDED").orderByDesc("created_at", "id");
        if (StringUtils.hasText(courseId)) quizQuery.eq("course_id", courseId.trim());
        List<Quiz> eligibleQuizzes = quizMapper.selectList(quizQuery);
        if (eligibleQuizzes.isEmpty()) return SaResult.data(candidatePage(pageNum, pageSize, 0, List.of()));
        Map<String, Quiz> quizById = new HashMap<>();
        eligibleQuizzes.forEach(quiz -> quizById.put(quiz.getId(), quiz));
        IPage<QuizAttempt> attempts = attemptMapper.selectPage(new Page<>(pageNum, pageSize),
                new QueryWrapper<QuizAttempt>().in("quiz_id", quizById.keySet())
                        .eq("status", GRADED).isNotNull("total_score")
                        .orderByDesc("submitted_at", "id"));
        List<GradeCorrectionCandidate> candidates = attempts.getRecords().stream().map(attempt -> {
            Quiz quiz = quizById.get(attempt.getQuizId());
            SysUser student = userMapper.selectById(attempt.getUserId());
            return new GradeCorrectionCandidate(attempt.getId(), quiz.getId(), quiz.getTitle(), quiz.getCourseId(),
                    attempt.getUserId(), student == null ? null : student.getName(),
                    attempt.getAttemptNo(), attempt.getTotalScore());
        }).toList();
        return SaResult.data(candidatePage(pageNum, pageSize, attempts.getTotal(), candidates));
    }

    public SaResult teacherRequests(Long pageNum, Long pageSize, String courseId, String status) {
        if (!StpUtil.hasRole("teacher")) return SaResult.error("仅教师可以查看成绩更正申请");
        return pageRequests(pageNum, pageSize, StpUtil.getLoginIdAsString(), courseId, status);
    }

    public SaResult correctionItems(String requestId) {
        GradeCorrectionRequest request = requestMapper.selectById(requestId);
        if (request == null) return SaResult.error("成绩更正申请不存在");
        if (!StpUtil.hasRole("admin")
                && (!StpUtil.hasRole("teacher")
                || !Objects.equals(request.getTeacherId(), StpUtil.getLoginIdAsString()))) {
            return SaResult.error("无权查看成绩更正记录");
        }
        List<GradeCorrectionItemView> items = itemMapper.selectList(new QueryWrapper<GradeCorrectionItem>()
                        .eq("request_id", requestId).orderByAsc("created_at", "id"))
                .stream().map(item -> new GradeCorrectionItemView(item.getQuestionId(), item.getOldScore(),
                        item.getOldComment(), item.getNewScore(), item.getNewComment(), item.getCreatedAt()))
                .toList();
        return SaResult.data(items);
    }

    public SaResult teacherRequest(String requestId) {
        if (!StpUtil.hasRole("teacher")) return SaResult.error("仅教师可以查看成绩更正申请");
        GradeCorrectionRequest request = requestMapper.selectById(requestId);
        if (request == null) return SaResult.error("成绩更正申请不存在");
        if (!Objects.equals(request.getTeacherId(), StpUtil.getLoginIdAsString())) {
            return SaResult.error("无权查看该课程的成绩更正申请");
        }
        return SaResult.data(toView(request));
    }

    @Transactional
    public SaResult apply(String requestId, Grades grades) {
        if (!StpUtil.hasRole("teacher")) return SaResult.error("仅任课教师可以执行成绩更正");
        GradeCorrectionRequest request = requestMapper.selectOne(new QueryWrapper<GradeCorrectionRequest>()
                .eq("id", requestId).last("FOR UPDATE"));
        if (request == null) return SaResult.error("成绩更正申请不存在");
        String teacherId = StpUtil.getLoginIdAsString();
        if (!teacherId.equals(request.getTeacherId())) return SaResult.error("无权处理该课程的成绩更正");
        if (!PENDING.equals(request.getStatus())) return SaResult.error("成绩更正申请已处理");
        if (grades == null || grades.grades() == null || grades.grades().isEmpty()) {
            return SaResult.error("请提供需要更正的主观题成绩");
        }
        QuizAttempt attempt = attemptMapper.selectOne(new QueryWrapper<QuizAttempt>()
                .eq("id", request.getAttemptId()).last("FOR UPDATE"));
        Quiz quiz = quizMapper.selectOne(new QueryWrapper<Quiz>()
                .eq("id", request.getQuizId()).last("FOR UPDATE"));
        if (attempt == null || quiz == null || !Boolean.TRUE.equals(quiz.getResultsPublished())
                || !GRADED.equals(attempt.getStatus())) {
            return SaResult.error("成绩状态已变化，不能执行更正");
        }
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (course == null || !teacherId.equals(course.getTeacherId())
                || "ARCHIVED".equalsIgnoreCase(course.getStatus())) {
            return SaResult.error("仅当前任课教师可以更正未归档课程成绩");
        }
        List<QuizQuestion> questions = quizQuestionMapper.selectList(
                new QueryWrapper<QuizQuestion>().eq("quiz_id", quiz.getId()));
        Map<String, QuizQuestion> questionBySourceId = new HashMap<>();
        questions.forEach(question -> questionBySourceId.put(question.getQuestionId(), question));
        Map<String, QuizAttemptAnswer> answersByQuizQuestionId = new HashMap<>();
        answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>().eq("attempt_id", attempt.getId()))
                .forEach(answer -> answersByQuizQuestionId.put(answer.getQuizQuestionId(), answer));
        Map<String, QuizQuestion> correctionQuestions = new HashMap<>();
        for (Grade grade : grades.grades()) {
            QuizQuestion question = grade == null ? null : questionBySourceId.get(grade.questionId());
            if (question == null || !isSubjective(question.getType())
                    || correctionQuestions.putIfAbsent(grade.questionId(), question) != null
                    || grade.score() == null || grade.score().signum() < 0
                    || grade.score().compareTo(question.getScore()) > 0
                    || grade.comment() != null && grade.comment().length() > 4000) {
                return SaResult.error("更正内容包含无效题目、重复题目或超出分值范围");
            }
        }
        for (QuizQuestion question : questions) {
            if (!isSubjective(question.getType())) continue;
            QuizAttemptAnswer answer = answersByQuizQuestionId.get(question.getId());
            if (answer == null || answer.getScore() == null
                    || !TEACHER_GRADED.equals(answer.getGradingStatus())) {
                return SaResult.error("存在尚未批改的主观题，不能更正已公布成绩");
            }
        }
        boolean changed = false;
        LocalDateTime now = LocalDateTime.now();
        for (Grade grade : grades.grades()) {
            QuizQuestion question = correctionQuestions.get(grade.questionId());
            QuizAttemptAnswer answer = answersByQuizQuestionId.get(question.getId());
            if (answer == null || answer.getScore() == null
                    || !TEACHER_GRADED.equals(answer.getGradingStatus())) {
                return SaResult.error("当前成绩缺少完整批改记录，不能执行更正");
            }
            String newComment = StringUtils.hasText(grade.comment()) ? grade.comment().trim() : null;
            if (answer.getScore().compareTo(grade.score()) == 0
                    && Objects.equals(answer.getComment(), newComment)) continue;
            GradeCorrectionItem item = new GradeCorrectionItem();
            item.setId(UUID.randomUUID().toString());
            item.setRequestId(request.getId());
            item.setQuestionId(question.getQuestionId());
            item.setOldScore(answer.getScore());
            item.setOldComment(answer.getComment());
            item.setNewScore(grade.score());
            item.setNewComment(newComment);
            item.setCreatedAt(now);
            itemMapper.insert(item);
            answer.setScore(grade.score());
            answer.setComment(newComment);
            answer.setSavedAt(now);
            int updated = answerMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<QuizAttemptAnswer>()
                    .eq("attempt_id", answer.getAttemptId())
                    .eq("quiz_question_id", answer.getQuizQuestionId())
                    .set("score", grade.score())
                    .set("comment", newComment)
                    .set("saved_at", now));
            if (updated != 1) throw new IllegalStateException("成绩更正未能更新主观题批改记录");
            changed = true;
        }
        if (!changed) return SaResult.error("更正内容与当前成绩一致");
        BigDecimal total = attempt.getObjectiveScore() == null ? BigDecimal.ZERO : attempt.getObjectiveScore();
        for (QuizQuestion question : questions) {
            if (!isSubjective(question.getType())) continue;
            QuizAttemptAnswer answer = answersByQuizQuestionId.get(question.getId());
            total = total.add(answer.getScore());
        }
        attempt.setTotalScore(total);
        if (attemptMapper.updateById(attempt) != 1) {
            throw new IllegalStateException("成绩更正后未能更新作答总分");
        }
        request.setStatus("COMPLETED");
        request.setCompletedByTeacherId(teacherId);
        request.setCompletedAt(now);
        if (requestMapper.updateById(request) != 1) {
            throw new IllegalStateException("无法更新成绩更正申请状态");
        }
        notificationService.notifyUser(attempt.getUserId(), "GRADE_CORRECTION",
                "测验成绩已更正", "教师已完成成绩更正，请查看更新后的测验成绩。",
                "/pages/quiz-list?courseId=" + course.getId());
        return SaResult.ok();
    }

    private SaResult pageRequests(Long pageNum, Long pageSize, String teacherId, String status) {
        return pageRequests(pageNum, pageSize, teacherId, null, status);
    }

    private SaResult pageRequests(Long pageNum, Long pageSize, String teacherId, String courseId, String status) {
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1 || pageSize > 100) {
            return SaResult.error("分页参数无效");
        }
        QueryWrapper<GradeCorrectionRequest> query = new QueryWrapper<GradeCorrectionRequest>()
                .orderByDesc("created_at", "id");
        if (teacherId != null) query.eq("teacher_id", teacherId);
        if (StringUtils.hasText(courseId)) {
            List<String> quizIds = quizMapper.selectList(new QueryWrapper<Quiz>()
                            .eq("course_id", courseId.trim()).select("id"))
                    .stream().map(Quiz::getId).toList();
            if (quizIds.isEmpty()) return SaResult.data(page(pageNum, pageSize, 0, List.of()));
            query.in("quiz_id", quizIds);
        }
        if (StringUtils.hasText(status)) query.eq("status", status.trim().toUpperCase());
        IPage<GradeCorrectionRequest> rows = requestMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<GradeCorrectionRequestView> views = rows.getRecords().stream().map(this::toView).toList();
        return SaResult.data(page(pageNum, pageSize, rows.getTotal(), views));
    }

    private GradeCorrectionRequestView toView(GradeCorrectionRequest request) {
        Quiz quiz = quizMapper.selectById(request.getQuizId());
        SysUser student = userMapper.selectById(request.getStudentId());
        return new GradeCorrectionRequestView(request.getId(), request.getAttemptId(), request.getQuizId(),
                quiz == null ? null : quiz.getCourseId(), quiz == null ? null : quiz.getTitle(),
                request.getStudentId(), student == null ? null : student.getName(),
                request.getRequestedByAdminId(), request.getReason(), request.getStatus(), request.getCreatedAt(),
                request.getCompletedByTeacherId(), request.getCompletedAt());
    }

    private PageEntity<GradeCorrectionRequestView> page(Long pageNum, Long pageSize, long total,
                                                         List<GradeCorrectionRequestView> data) {
        PageEntity<GradeCorrectionRequestView> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private PageEntity<GradeCorrectionCandidate> candidatePage(Long pageNum, Long pageSize, long total,
                                                                List<GradeCorrectionCandidate> data) {
        PageEntity<GradeCorrectionCandidate> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private boolean isSubjective(String type) {
        return "SUBJECTIVE".equalsIgnoreCase(type) || "ESSAY".equalsIgnoreCase(type);
    }
}
