package com.tshh.classCore.vote.service.impl;

import com.tshh.classCore.vote.result.VoteResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import com.tshh.classCore.vote.entity.Vote;
import com.tshh.classCore.vote.entity.VoteBallot;
import com.tshh.classCore.vote.entity.VoteBallotOption;
import com.tshh.classCore.vote.entity.VoteOption;
import com.tshh.classCore.vote.entity.dto.VoteDtos.*;
import com.tshh.classCore.vote.mapper.VoteBallotMapper;
import com.tshh.classCore.vote.mapper.VoteBallotOptionMapper;
import com.tshh.classCore.vote.mapper.VoteMapper;
import com.tshh.classCore.vote.mapper.VoteOptionMapper;
import com.tshh.classCore.vote.service.VoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VoteServiceImpl implements VoteService {
    private static final String OPEN = "OPEN";
    private static final String CLOSED = "CLOSED";
    private static final String ACTIVE_MEMBER = "ACTIVE";
    private static final int MAX_OPTIONS = 50;

    private final VoteMapper voteMapper;
    private final VoteOptionMapper optionMapper;
    private final VoteBallotMapper ballotMapper;
    private final VoteBallotOptionMapper ballotOptionMapper;
    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;
    private final NotificationService notificationService;

    @Override
    public SaResult votes(String courseId, Long pageNum, Long pageSize, String status) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return VoteResponseCodes.error("课程不存在");
        }
        if (!canAccess(course)) {
            return forbidden();
        }
        if (!validPage(pageNum, pageSize)) {
            return VoteResponseCodes.error("分页参数无效");
        }
        QueryWrapper<Vote> query = new QueryWrapper<Vote>()
                .eq("course_id", courseId)
                .orderByDesc("created_at", "id");
        if (!canManage(course)) {
            query.ne("status", "DRAFT");
        }
        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            if (!List.of("DRAFT", OPEN, CLOSED).contains(normalizedStatus)) {
                return VoteResponseCodes.error("投票状态无效");
            }
            if (!canManage(course) && "DRAFT".equals(normalizedStatus)) {
                return VoteResponseCodes.error("无权查看此投票");
            }
            query.eq("status", normalizedStatus);
        }
        IPage<Vote> result = voteMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.vote.entity.dto.VoteDtos.Vote> data = result.getRecords().stream()
                .map(vote -> toVote(vote, false)).toList();
        PageEntity<com.tshh.classCore.vote.entity.dto.VoteDtos.Vote> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(result.getTotal());
        page.setData(data);
        return SaResult.data(page);
    }

    @Override
    @Transactional
    public SaResult create(String courseId, VoteInput request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return VoteResponseCodes.error("课程不存在");
        }
        if (!canWrite(course)) {
            return forbidden();
        }
        String error = validateInput(request);
        if (error != null) {
            return VoteResponseCodes.error(error);
        }
        Vote vote = new Vote();
        vote.setId(UUID.randomUUID().toString());
        vote.setCourseId(courseId);
        vote.setTitle(request.title().trim());
        vote.setSelectionMode(request.selectionMode().trim().toUpperCase());
        vote.setStartsAt(request.startsAt());
        vote.setEndsAt(request.endsAt());
        vote.setStatus("DRAFT");
        vote.setCreatedAt(LocalDateTime.now());
        if (voteMapper.insert(vote) != 1) {
            throw new IllegalStateException("Failed to create vote");
        }
        int order = 0;
        for (Option option : request.options()) {
            VoteOption entity = new VoteOption();
            entity.setId(UUID.randomUUID().toString());
            entity.setVoteId(vote.getId());
            entity.setContent(option.content().trim());
            entity.setSortOrder(order++);
            optionMapper.insert(entity);
        }
        return SaResult.data(toVote(vote, true));
    }

    @Override
    @Transactional
    public SaResult publish(String voteId) {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null) {
            return VoteResponseCodes.error("投票不存在");
        }
        Course course = courseMapper.selectById(vote.getCourseId());
        if (!canWrite(course)) {
            return forbidden();
        }
        if (!"DRAFT".equals(vote.getStatus())) {
            return VoteResponseCodes.error("只有草稿可以发布");
        }
        if (optionMapper.selectCount(new QueryWrapper<VoteOption>().eq("vote_id", voteId)) < 2) {
            return VoteResponseCodes.error("投票至少需要两个选项");
        }
        vote.setStatus(OPEN);
        if (voteMapper.updateById(vote) != 1) {
            return VoteResponseCodes.error("发布投票失败");
        }
        notificationService.notifyCourseMembers(
                course.getId(),
                "VOTE",
                vote.getTitle(),
                "教师发布了新的课程投票，点击查看并参与。",
                "/pages/vote-list?courseId=" + course.getId()
        );
        return SaResult.ok();
    }

    @Override
    public SaResult close(String voteId) {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null) {
            return VoteResponseCodes.error("投票不存在");
        }
        Course course = courseMapper.selectById(vote.getCourseId());
        if (!canWrite(course)) {
            return forbidden();
        }
        if (!OPEN.equals(vote.getStatus())) {
            return VoteResponseCodes.error("只有开放中的投票可以结束");
        }
        vote.setStatus(CLOSED);
        return voteMapper.updateById(vote) == 1 ? SaResult.ok() : VoteResponseCodes.error("结束投票失败");
    }

    @Override
    public SaResult detail(String voteId) {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null) {
            return VoteResponseCodes.error("投票不存在");
        }
        Course course = courseMapper.selectById(vote.getCourseId());
        if (!canAccess(course) || (!canManage(course) && "DRAFT".equals(vote.getStatus()))) {
            return forbidden();
        }
        return SaResult.data(toVote(vote, true));
    }

    @Override
    @Transactional
    public SaResult vote(String voteId, Ballot request) {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null) {
            return VoteResponseCodes.error("投票不存在");
        }
        Course course = courseMapper.selectById(vote.getCourseId());
        if (!isCourseWritable(course) || !isMember(course)) {
            return forbidden();
        }
        if (!OPEN.equals(vote.getStatus())) {
            return VoteResponseCodes.error("投票当前未开放");
        }
        LocalDateTime now = LocalDateTime.now();
        if ((vote.getStartsAt() != null && now.isBefore(vote.getStartsAt()))
                || (vote.getEndsAt() != null && !now.isBefore(vote.getEndsAt()))) {
            return VoteResponseCodes.error("当前不在投票时间范围内");
        }
        if (request == null || request.optionIds() == null || request.optionIds().isEmpty()) {
            return VoteResponseCodes.error("请选择投票选项");
        }
        List<String> optionIds = request.optionIds().stream().filter(id -> id != null && !id.isBlank())
                .distinct().toList();
        if (optionIds.size() != request.optionIds().size()) {
            return VoteResponseCodes.error("选项无效或存在重复选项");
        }
        if ("SINGLE".equals(vote.getSelectionMode()) && optionIds.size() != 1) {
            return VoteResponseCodes.error("该投票只允许单选");
        }
        List<VoteOption> options = optionMapper.selectList(new QueryWrapper<VoteOption>()
                .eq("vote_id", voteId).in("id", optionIds));
        if (options.size() != optionIds.size()) {
            return VoteResponseCodes.error("所选选项不属于该投票");
        }
        String userId = StpUtil.getLoginIdAsString();
        if (ballotMapper.selectCount(new QueryWrapper<VoteBallot>()
                .eq("vote_id", voteId).eq("user_id", userId)) > 0) {
            return VoteResponseCodes.error("每位用户只能投票一次");
        }
        VoteBallot ballot = new VoteBallot();
        ballot.setId(UUID.randomUUID().toString());
        ballot.setVoteId(voteId);
        ballot.setUserId(userId);
        ballot.setCreatedAt(now);
        try {
            ballotMapper.insert(ballot);
        } catch (DuplicateKeyException exception) {
            return VoteResponseCodes.error("每位用户只能投票一次");
        }
        for (String optionId : optionIds) {
            VoteBallotOption choice = new VoteBallotOption();
            choice.setBallotId(ballot.getId());
            choice.setOptionId(optionId);
            ballotOptionMapper.insert(choice);
        }
        return SaResult.ok();
    }

    @Override
    public SaResult myBallot(String voteId) {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null) return VoteResponseCodes.error("投票不存在");
        Course course = courseMapper.selectById(vote.getCourseId());
        if (!canAccess(course)) return forbidden();
        VoteBallot ballot = ballotMapper.selectOne(new QueryWrapper<VoteBallot>()
                .eq("vote_id", voteId).eq("user_id", StpUtil.getLoginIdAsString()));
        if (ballot == null) return SaResult.data(List.of());
        return SaResult.data(ballotOptionMapper.selectList(new QueryWrapper<VoteBallotOption>()
                .eq("ballot_id", ballot.getId())).stream().map(VoteBallotOption::getOptionId).toList());
    }

    @Override
    public SaResult results(String voteId) {
        Vote vote = voteMapper.selectById(voteId);
        if (vote == null) {
            return VoteResponseCodes.error("投票不存在");
        }
        Course course = courseMapper.selectById(vote.getCourseId());
        if (course == null || !canAccess(course) || (!canManage(course) && "DRAFT".equals(vote.getStatus()))) {
            return forbidden();
        }
        String userId = StpUtil.getLoginIdAsString();
        VoteBallot ballot = ballotMapper.selectOne(new QueryWrapper<VoteBallot>()
                .eq("vote_id", voteId).eq("user_id", userId));
        boolean votingEnded = CLOSED.equals(vote.getStatus())
                || vote.getEndsAt() != null && !LocalDateTime.now().isBefore(vote.getEndsAt());
        if (!canManage(course) && !votingEnded && ballot == null) {
            return VoteResponseCodes.error("投票结束或提交选票后才能查看结果");
        }
        List<VoteOption> options = optionMapper.selectList(new QueryWrapper<VoteOption>()
                .eq("vote_id", voteId).orderByAsc("sort_order", "id"));
        List<String> optionIds = options.stream().map(VoteOption::getId).toList();
        List<Map<String, Object>> counts = optionIds.isEmpty() ? List.of()
                : ballotOptionMapper.selectMaps(new QueryWrapper<VoteBallotOption>()
                .select("option_id", "COUNT(*) AS vote_count")
                .in("option_id", optionIds)
                .groupBy("option_id"));
        Map<String, Long> countByOption = counts.stream().collect(Collectors.toMap(
                row -> String.valueOf(row.get("option_id")),
                row -> ((Number) row.get("vote_count")).longValue()
        ));
        long voterCount = ballotMapper.selectCount(new QueryWrapper<VoteBallot>().eq("vote_id", voteId));
        List<OptionResult> optionResults = options.stream().map(option -> {
            long count = countByOption.getOrDefault(option.getId(), 0L);
            BigDecimal percentage = voterCount == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(count * 100.0 / voterCount).setScale(2, RoundingMode.HALF_UP);
            return new OptionResult(option.getId(), count, percentage);
        }).toList();
        List<String> myOptionIds = ballot == null ? List.of()
                : ballotOptionMapper.selectList(new QueryWrapper<VoteBallotOption>()
                        .eq("ballot_id", ballot.getId()))
                        .stream().map(VoteBallotOption::getOptionId).toList();
        return SaResult.data(new VoteResult(voterCount, optionResults, myOptionIds));
    }

    private String validateInput(VoteInput request) {
        if (request == null || request.title() == null || request.title().isBlank()
                || request.title().trim().length() > 200) {
            return "投票标题不能为空且不能超过 200 个字符";
        }
        if (request.selectionMode() == null
                || !List.of("SINGLE", "MULTIPLE").contains(request.selectionMode().trim().toUpperCase())) {
            return "投票类型必须为 SINGLE 或 MULTIPLE";
        }
        if (request.options() == null || request.options().size() < 2 || request.options().size() > MAX_OPTIONS
                || request.options().stream().anyMatch(option -> option == null || option.content() == null
                || option.content().isBlank() || option.content().trim().length() > 1000)) {
            return "投票选项须为 2 到 50 个，内容不能为空且不能超过 1000 个字符";
        }
        if (request.startsAt() != null && request.endsAt() != null
                && !request.endsAt().isAfter(request.startsAt())) {
            return "投票结束时间必须晚于开始时间";
        }
        return null;
    }

    private com.tshh.classCore.vote.entity.dto.VoteDtos.Vote toVote(Vote vote, boolean includeOptions) {
        List<Option> options = includeOptions
                ? optionMapper.selectList(new QueryWrapper<VoteOption>().eq("vote_id", vote.getId())
                        .orderByAsc("sort_order", "id"))
                .stream().map(option -> new Option(option.getId(), option.getContent())).toList()
                : List.of();
        return new com.tshh.classCore.vote.entity.dto.VoteDtos.Vote(
                vote.getId(), vote.getCourseId(), vote.getTitle(), vote.getSelectionMode(),
                options, vote.getStartsAt(), vote.getEndsAt(), vote.getStatus());
    }

    private boolean canAccess(Course course) {
        return course != null && (canManage(course) || isMember(course));
    }

    private boolean canManage(Course course) {
        return course != null && (StpUtil.hasRole("admin")
                || StpUtil.hasRole("teacher")
                && StpUtil.getLoginIdAsString().equals(course.getTeacherId()));
    }

    private boolean canWrite(Course course) {
        return isCourseWritable(course) && canManage(course);
    }

    private boolean isCourseWritable(Course course) {
        return course != null && !"ARCHIVED".equals(course.getStatus());
    }

    private boolean isMember(Course course) {
        if (course == null) {
            return false;
        }
        if (canManage(course)) {
            return true;
        }
        return memberMapper.selectCount(new QueryWrapper<CourseMember>()
                .eq("course_id", course.getId())
                .eq("user_id", StpUtil.getLoginIdAsString())
                .eq("status", ACTIVE_MEMBER)) > 0;
    }

    private boolean validPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0 && pageSize != null && pageSize >= 1 && pageSize <= 100
                && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private SaResult forbidden() {
        return VoteResponseCodes.error("无权执行此操作");
    }
}
