package com.tshh.classCore.statistics.service.impl;

import com.tshh.classCore.statistics.result.StatisticsResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.assessment.entity.KnowledgePoint;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.QuizAttemptAnswer;
import com.tshh.classCore.assessment.entity.QuizQuestion;
import com.tshh.classCore.assessment.mapper.KnowledgePointMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptAnswerMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import com.tshh.classCore.material.entity.Material;
import com.tshh.classCore.material.entity.MaterialDownload;
import com.tshh.classCore.material.mapper.MaterialDownloadMapper;
import com.tshh.classCore.material.mapper.MaterialMapper;
import com.tshh.classCore.statistics.entity.dto.StatisticsDtos.*;
import com.tshh.classCore.statistics.service.StatisticsService;
import com.tshh.classCore.vote.entity.Vote;
import com.tshh.classCore.vote.entity.VoteBallot;
import com.tshh.classCore.vote.mapper.VoteBallotMapper;
import com.tshh.classCore.vote.mapper.VoteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {
    private static final String ACTIVE_MEMBER = "ACTIVE";

    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;
    private final DiscussionMapper discussionMapper;
    private final DiscussionPostMapper postMapper;
    private final VoteMapper voteMapper;
    private final VoteBallotMapper ballotMapper;
    private final QuizMapper quizMapper;
    private final QuizAttemptMapper attemptMapper;
    private final QuizQuestionMapper quizQuestionMapper;
    private final QuizAttemptAnswerMapper answerMapper;
    private final KnowledgePointMapper knowledgePointMapper;
    private final MaterialMapper materialMapper;
    private final MaterialDownloadMapper downloadMapper;
    private final ObjectMapper objectMapper;

    @Override
    public SaResult quiz(String quizId) {
        Quiz quiz = quizMapper.selectById(quizId);
        if (quiz == null) {
            return StatisticsResponseCodes.error("测验不存在");
        }
        Course course = courseMapper.selectById(quiz.getCourseId());
        if (!canManage(course)) {
            return forbidden();
        }
        List<QuizAttempt> attempts = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                .eq("quiz_id", quizId));
        long participantCount = attempts.stream().map(QuizAttempt::getUserId).distinct().count();
        long submittedCount = attempts.stream().filter(attempt -> attempt.getSubmittedAt() != null).count();
        List<QuizAttempt> graded = attempts.stream().filter(attempt -> attempt.getSubmittedAt() != null
                && attempt.getTotalScore() != null).toList();
        BigDecimal averageScore = graded.isEmpty() ? BigDecimal.ZERO : graded.stream()
                .map(QuizAttempt::getTotalScore).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(graded.size()), 2, RoundingMode.HALF_UP);

        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .eq("quiz_id", quizId).orderByAsc("sort_order", "id"));
        List<String> attemptIds = attempts.stream().map(QuizAttempt::getId).toList();
        List<QuizAttemptAnswer> answers = attemptIds.isEmpty() ? List.of()
                : answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>().in("attempt_id", attemptIds));
        List<QuestionStat> questionStats = questions.stream().map(question -> {
            List<QuizAttemptAnswer> questionAnswers = answers.stream()
                    .filter(answer -> question.getId().equals(answer.getQuizQuestionId()))
                    .filter(answer -> attempts.stream().anyMatch(attempt -> attempt.getId().equals(answer.getAttemptId())
                            && attempt.getSubmittedAt() != null))
                    .toList();
            long answered = questionAnswers.stream().filter(this::hasAnswer).count();
            long correct = questionAnswers.stream().filter(this::isCorrect).filter(answer ->
                    question.getScore() != null && answer.getScore().compareTo(question.getScore()) >= 0).count();
            return new QuestionStat(question.getQuestionId(), answered, correct, percentage(correct, answered));
        }).toList();
        return SaResult.data(new QuizStats(
                participantCount,
                submittedCount,
                (long) graded.size(),
                averageScore,
                questionStats
        ));
    }

    @Override
    public SaResult course(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return StatisticsResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        long memberCount = memberMapper.selectCount(new QueryWrapper<CourseMember>()
                .eq("course_id", courseId).eq("status", ACTIVE_MEMBER));
        List<String> discussionIds = discussionMapper.selectList(new QueryWrapper<Discussion>()
                        .eq("course_id", courseId).select("id")).stream().map(Discussion::getId).toList();
        List<String> voteIds = voteMapper.selectList(new QueryWrapper<Vote>()
                        .eq("course_id", courseId).select("id")).stream().map(Vote::getId).toList();
        List<String> quizIds = quizMapper.selectList(new QueryWrapper<Quiz>()
                        .eq("course_id", courseId).select("id")).stream().map(Quiz::getId).toList();
        long discussionParticipants = countDistinctUsers(postMapper, DiscussionPost.class, "user_id",
                "discussion_id", discussionIds);
        long voteParticipants = countDistinctUsers(ballotMapper, VoteBallot.class, "user_id", "vote_id", voteIds);
        long quizParticipants = countDistinctUsers(attemptMapper, QuizAttempt.class, "user_id", "quiz_id", quizIds);
        return SaResult.data(new CourseStats(
                memberCount,
                discussionParticipants,
                voteParticipants,
                quizParticipants,
                knowledgeStats(courseId, quizIds)
        ));
    }

    @Override
    public SaResult learningRecords(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return StatisticsResponseCodes.error("课程不存在");
        }
        if (!canAccess(course)) {
            return forbidden();
        }
        String userId = StpUtil.getLoginIdAsString();
        List<String> discussionIds = discussionMapper.selectList(new QueryWrapper<Discussion>()
                        .eq("course_id", courseId).select("id")).stream().map(Discussion::getId).toList();
        List<String> voteIds = voteMapper.selectList(new QueryWrapper<Vote>()
                        .eq("course_id", courseId).select("id")).stream().map(Vote::getId).toList();
        List<String> quizIds = quizMapper.selectList(new QueryWrapper<Quiz>()
                        .eq("course_id", courseId).select("id")).stream().map(Quiz::getId).toList();
        List<String> materialIds = materialMapper.selectList(new QueryWrapper<Material>()
                        .eq("course_id", courseId).select("id")).stream().map(Material::getId).toList();

        long posts = discussionIds.isEmpty() ? 0 : postMapper.selectCount(new QueryWrapper<DiscussionPost>()
                .in("discussion_id", discussionIds).eq("user_id", userId));
        long votes = voteIds.isEmpty() ? 0 : ballotMapper.selectCount(new QueryWrapper<VoteBallot>()
                .in("vote_id", voteIds).eq("user_id", userId));
        long quizzes = quizIds.isEmpty() ? 0 : attemptMapper.selectCount(new QueryWrapper<QuizAttempt>()
                .in("quiz_id", quizIds).eq("user_id", userId).isNotNull("submitted_at"));
        long downloads = materialIds.isEmpty() ? 0 : downloadMapper.selectCount(new QueryWrapper<MaterialDownload>()
                .in("material_id", materialIds).eq("user_id", userId));
        return SaResult.data(new LearningRecords(posts, votes, quizzes, downloads));
    }

    @Override
    public SaResult overview(String semester, String departmentId) {
        if (!StpUtil.hasRole("admin")) {
            return forbidden();
        }
        QueryWrapper<Course> courseQuery = new QueryWrapper<>();
        if (semester != null && !semester.isBlank()) {
            courseQuery.eq("semester", semester.trim());
        }
        if (departmentId != null && !departmentId.isBlank()) {
            courseQuery.eq("department_id", departmentId.trim());
        }
        List<Course> courses = courseMapper.selectList(courseQuery);
        if (courses.isEmpty()) {
            return SaResult.data(new Overview(0L, 0L, 0L, BigDecimal.ZERO, List.of()));
        }
        Overview totals = overviewMetrics(courses);
        Map<DepartmentSemesterKey, List<Course>> grouped = new LinkedHashMap<>();
        for (Course course : courses) {
            DepartmentSemesterKey key = new DepartmentSemesterKey(course.getDepartmentId(), course.getSemester());
            grouped.computeIfAbsent(key, unused -> new ArrayList<>()).add(course);
        }
        List<DepartmentSemesterOverview> breakdown = grouped.entrySet().stream().map(entry -> {
            Overview group = overviewMetrics(entry.getValue());
            return new DepartmentSemesterOverview(entry.getKey().departmentId(), entry.getKey().semester(),
                    group.courseCount(), group.activityCount(), group.participantCount(), group.participationRate());
        }).toList();
        return SaResult.data(new Overview(totals.courseCount(), totals.activityCount(), totals.participantCount(),
                totals.participationRate(), breakdown));
    }

    private Overview overviewMetrics(List<Course> courses) {
        List<String> courseIds = courses.stream().map(Course::getId).toList();
        Set<String> activeMembers = new HashSet<>();
        memberMapper.selectList(new QueryWrapper<CourseMember>()
                        .in("course_id", courseIds).eq("status", ACTIVE_MEMBER)
                        .select("course_id", "user_id"))
                .forEach(member -> activeMembers.add(member.getCourseId() + ":" + member.getUserId()));
        long memberSlots = activeMembers.size();
        List<String> discussionIds = discussionMapper.selectList(new QueryWrapper<Discussion>()
                        .in("course_id", courseIds).ne("status", "DRAFT").select("id")).stream()
                .map(Discussion::getId).toList();
        List<String> voteIds = voteMapper.selectList(new QueryWrapper<Vote>()
                        .in("course_id", courseIds).ne("status", "DRAFT").select("id")).stream()
                .map(Vote::getId).toList();
        List<String> quizIds = quizMapper.selectList(new QueryWrapper<Quiz>()
                        .in("course_id", courseIds).ne("status", "DRAFT").select("id")).stream()
                .map(Quiz::getId).toList();
        long activityCount = (long) discussionIds.size() + voteIds.size() + quizIds.size();

        Map<String, String> discussionCourses = new HashMap<>();
        if (!discussionIds.isEmpty()) {
            for (Discussion discussion : discussionMapper.selectBatchIds(discussionIds)) {
                discussionCourses.put(discussion.getId(), discussion.getCourseId());
            }
        }
        Map<String, String> voteCourses = new HashMap<>();
        if (!voteIds.isEmpty()) {
            for (Vote vote : voteMapper.selectBatchIds(voteIds)) {
                voteCourses.put(vote.getId(), vote.getCourseId());
            }
        }
        Map<String, String> quizCourses = new HashMap<>();
        if (!quizIds.isEmpty()) {
            for (Quiz quiz : quizMapper.selectBatchIds(quizIds)) {
                quizCourses.put(quiz.getId(), quiz.getCourseId());
            }
        }
        Set<String> participants = new HashSet<>();
        if (!discussionIds.isEmpty()) {
            postMapper.selectList(new QueryWrapper<DiscussionPost>().in("discussion_id", discussionIds)
                    .select("discussion_id", "user_id")).forEach(post -> participants.add(
                    discussionCourses.get(post.getDiscussionId()) + ":" + post.getUserId()));
        }
        if (!voteIds.isEmpty()) {
            ballotMapper.selectList(new QueryWrapper<VoteBallot>().in("vote_id", voteIds)
                    .select("vote_id", "user_id")).forEach(ballot -> participants.add(
                    voteCourses.get(ballot.getVoteId()) + ":" + ballot.getUserId()));
        }
        if (!quizIds.isEmpty()) {
            attemptMapper.selectList(new QueryWrapper<QuizAttempt>().in("quiz_id", quizIds)
                    .select("quiz_id", "user_id").isNotNull("submitted_at")).forEach(attempt -> participants.add(
                    quizCourses.get(attempt.getQuizId()) + ":" + attempt.getUserId()));
        }
        participants.retainAll(activeMembers);
        BigDecimal participationRate = memberSlots == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(participants.size() * 100.0 / memberSlots).setScale(2, RoundingMode.HALF_UP);
        return new Overview((long) courses.size(), activityCount, (long) participants.size(),
                participationRate, List.of());
    }

    private record DepartmentSemesterKey(String departmentId, String semester) {}

    private List<KnowledgeStat> knowledgeStats(String courseId, List<String> quizIds) {
        if (quizIds.isEmpty()) {
            return List.of();
        }
        List<QuizQuestion> questions = quizQuestionMapper.selectList(new QueryWrapper<QuizQuestion>()
                .in("quiz_id", quizIds));
        List<String> attemptIds = attemptMapper.selectList(new QueryWrapper<QuizAttempt>()
                        .in("quiz_id", quizIds).isNotNull("submitted_at").select("id"))
                .stream().map(QuizAttempt::getId).toList();
        if (questions.isEmpty() || attemptIds.isEmpty()) {
            return List.of();
        }
        List<QuizAttemptAnswer> answers = answerMapper.selectList(new QueryWrapper<QuizAttemptAnswer>()
                .in("attempt_id", attemptIds));
        Map<String, List<QuizAttemptAnswer>> answersByQuestion = new HashMap<>();
        for (QuizAttemptAnswer answer : answers) {
            answersByQuestion.computeIfAbsent(answer.getQuizQuestionId(), unused -> new ArrayList<>()).add(answer);
        }
        Set<String> knowledgePointIds = new HashSet<>();
        Map<String, List<String>> questionKnowledgePoints = new HashMap<>();
        for (QuizQuestion question : questions) {
            List<String> ids = parseKnowledgePointIds(question.getKnowledgePointsSnapshot());
            questionKnowledgePoints.put(question.getId(), ids);
            knowledgePointIds.addAll(ids);
        }
        if (knowledgePointIds.isEmpty()) {
            return List.of();
        }
        Map<String, KnowledgePoint> points = new HashMap<>();
        knowledgePointMapper.selectBatchIds(knowledgePointIds).stream()
                .filter(point -> courseId.equals(point.getCourseId()))
                .forEach(point -> points.put(point.getId(), point));
        Map<String, long[]> countsByPoint = new HashMap<>();
        for (QuizQuestion question : questions) {
            List<QuizAttemptAnswer> questionAnswers = answersByQuestion.getOrDefault(question.getId(), List.of());
            long answered = questionAnswers.stream().filter(this::hasAnswer).count();
            long correct = question.getScore() == null ? 0 : questionAnswers.stream()
                    .filter(this::isCorrect)
                    .filter(answer -> answer.getScore().compareTo(question.getScore()) >= 0).count();
            for (String id : questionKnowledgePoints.getOrDefault(question.getId(), List.of())) {
                if (!points.containsKey(id)) {
                    continue;
                }
                long[] totals = countsByPoint.computeIfAbsent(id, unused -> new long[2]);
                totals[0] += answered;
                totals[1] += correct;
            }
        }
        return countsByPoint.entrySet().stream().map(entry -> {
            KnowledgePoint point = points.get(entry.getKey());
            long answered = entry.getValue()[0];
            long correct = entry.getValue()[1];
            return new KnowledgeStat(point.getId(), point.getName(), answered, correct, percentage(correct, answered));
        }).toList();
    }

    private List<String> parseKnowledgePointIds(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(value, new TypeReference<>() {});
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid knowledge point snapshot JSON", exception);
        }
    }

    private boolean hasAnswer(QuizAttemptAnswer answer) {
        return answer.getAnswer() != null && !answer.getAnswer().isBlank() && !"null".equals(answer.getAnswer().trim());
    }

    private boolean isCorrect(QuizAttemptAnswer answer) {
        return answer.getScore() != null && answer.getGradingStatus() != null
                && List.of("AUTO_GRADED", "GRADED", "TEACHER_GRADED").contains(
                answer.getGradingStatus().toUpperCase());
    }

    private BigDecimal percentage(long correct, long answered) {
        return answered == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(correct * 100.0 / answered).setScale(2, RoundingMode.HALF_UP);
    }

    private <T> long countDistinctUsers(Object mapper, Class<T> entityType, String userColumn,
                                         String relationColumn, List<String> relationIds) {
        if (relationIds.isEmpty()) {
            return 0;
        }
        if (entityType == DiscussionPost.class) {
            return ((DiscussionPostMapper) mapper).selectMaps(new QueryWrapper<DiscussionPost>()
                    .select("DISTINCT " + userColumn).in(relationColumn, relationIds)).size();
        }
        if (entityType == VoteBallot.class) {
            return ((VoteBallotMapper) mapper).selectMaps(new QueryWrapper<VoteBallot>()
                    .select("DISTINCT " + userColumn).in(relationColumn, relationIds)).size();
        }
        return ((QuizAttemptMapper) mapper).selectMaps(new QueryWrapper<QuizAttempt>()
                .select("DISTINCT " + userColumn).in(relationColumn, relationIds)).size();
    }

    private boolean canAccess(Course course) {
        return course != null && (canManage(course) || memberMapper.selectCount(new QueryWrapper<CourseMember>()
                .eq("course_id", course.getId())
                .eq("user_id", StpUtil.getLoginIdAsString())
                .eq("status", ACTIVE_MEMBER)) > 0);
    }

    private boolean canManage(Course course) {
        return course != null && (StpUtil.hasRole("admin")
                || StpUtil.hasRole("teacher")
                && StpUtil.getLoginIdAsString().equals(course.getTeacherId()));
    }

    private SaResult forbidden() {
        return StatisticsResponseCodes.error("无权执行此操作");
    }
}
