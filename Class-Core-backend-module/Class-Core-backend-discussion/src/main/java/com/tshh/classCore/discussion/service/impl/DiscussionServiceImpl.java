package com.tshh.classCore.discussion.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.result.ResponseCodes;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.assessment.mapper.QuestionMapper;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.DiscussionPostLike;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.*;
import com.tshh.classCore.discussion.mapper.ContentReportMapper;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostLikeMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import com.tshh.classCore.discussion.service.DiscussionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiscussionServiceImpl implements DiscussionService {
    private static final String PUBLISHED = "PUBLISHED";
    private static final String CLOSED = "CLOSED";
    private static final String ACTIVE_MEMBER = "ACTIVE";
    private static final int MAX_POST_LENGTH = 10000;

    private final DiscussionMapper discussionMapper;
    private final DiscussionPostMapper postMapper;
    private final DiscussionPostLikeMapper likeMapper;
    private final ContentReportMapper reportMapper;
    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;
    private final SysUserMapper userMapper;
    private final QuestionMapper questionMapper;

    @Override
    public SaResult list(String courseId, Long pageNum, Long pageSize, String status) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "课程不存在");
        }
        if (!canAccess(course)) {
            return forbidden();
        }
        if (!validPage(pageNum, pageSize)) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "分页参数无效");
        }
        QueryWrapper<Discussion> query = new QueryWrapper<Discussion>()
                .eq("course_id", courseId).orderByDesc("pinned", "created_at", "id");
        if (!canManage(course)) {
            query.in("status", List.of(PUBLISHED, CLOSED));
        }
        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            if (!List.of("DRAFT", PUBLISHED, CLOSED).contains(normalizedStatus)) {
                return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨状态无效");
            }
            if (!canManage(course) && "DRAFT".equals(normalizedStatus)) {
                return forbidden();
            }
            query.eq("status", normalizedStatus);
        }
        IPage<Discussion> result = discussionMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Discussion> data = result.getRecords()
                .stream().map(this::toDiscussion).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    public SaResult create(String courseId, DiscussionInput request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        String error = validateInput(request);
        if (error != null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, error);
        }
        Discussion discussion = new Discussion();
        discussion.setId(UUID.randomUUID().toString());
        discussion.setCourseId(courseId);
        discussion.setTitle(request.title().trim());
        discussion.setRequirement(blankToNull(request.requirement()));
        discussion.setAnonymousEnabled(Boolean.TRUE.equals(request.anonymousEnabled()));
        discussion.setStartsAt(request.startsAt());
        discussion.setEndsAt(request.endsAt());
        discussion.setStatus("DRAFT");
        discussion.setPinned(false);
        discussion.setCreatedAt(LocalDateTime.now());
        if (discussionMapper.insert(discussion) != 1) {
            throw new IllegalStateException("Failed to create discussion");
        }
        return SaResult.data(toDiscussion(discussion));
    }

    @Override
    public SaResult detail(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canAccess(course) || (!canManage(course) && "DRAFT".equals(discussion.getStatus()))) {
            return forbidden();
        }
        return SaResult.data(toDiscussion(discussion));
    }

    @Override
    public SaResult update(String discussionId, DiscussionInput request) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canManage(course)) {
            return forbidden();
        }
        if (!"DRAFT".equals(discussion.getStatus())) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "只有草稿状态的研讨可以编辑");
        }
        String error = validateInput(request);
        if (error != null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, error);
        }
        discussion.setTitle(request.title().trim());
        discussion.setRequirement(blankToNull(request.requirement()));
        discussion.setAnonymousEnabled(Boolean.TRUE.equals(request.anonymousEnabled()));
        discussion.setStartsAt(request.startsAt());
        discussion.setEndsAt(request.endsAt());
        return discussionMapper.updateById(discussion) == 1
                ? SaResult.data(toDiscussion(discussion)) : ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨更新失败");
    }

    @Override
    public SaResult publish(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        if (!canManage(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (!"DRAFT".equals(discussion.getStatus())) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "只有草稿状态的研讨可以发布");
        }
        discussion.setStatus(PUBLISHED);
        return discussionMapper.updateById(discussion) == 1 ? SaResult.ok() : ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "发布研讨失败");
    }

    @Override
    public SaResult close(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        if (!canManage(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (!PUBLISHED.equals(discussion.getStatus())) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "只有已发布的研讨可以关闭");
        }
        discussion.setStatus(CLOSED);
        return discussionMapper.updateById(discussion) == 1 ? SaResult.ok() : ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "关闭研讨失败");
    }

    @Override
    public SaResult pinDiscussion(String discussionId, Pin request) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        if (!canManage(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (request == null || request.pinned() == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "置顶状态不能为空");
        }
        discussion.setPinned(request.pinned());
        return discussionMapper.updateById(discussion) == 1 ? SaResult.ok() : ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "更新置顶状态失败");
    }

    @Override
    @Transactional
    public SaResult delete(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        if (!canManage(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        List<DiscussionPost> posts = postMapper.selectList(new QueryWrapper<DiscussionPost>()
                .eq("discussion_id", discussionId).select("id"));
        List<String> postIds = posts.stream().map(DiscussionPost::getId).toList();
        if (!postIds.isEmpty()) {
            likeMapper.delete(new QueryWrapper<DiscussionPostLike>().in("post_id", postIds));
            postMapper.delete(new QueryWrapper<DiscussionPost>().in("id", postIds));
        }
        return discussionMapper.deleteById(discussionId) == 1 ? SaResult.ok() : ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "删除研讨失败");
    }

    @Override
    public SaResult posts(String discussionId, Long pageNum, Long pageSize) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canAccess(course) || (!canManage(course) && "DRAFT".equals(discussion.getStatus()))) {
            return forbidden();
        }
        if (!validPage(pageNum, pageSize)) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "分页参数无效");
        }
        IPage<DiscussionPost> result = postMapper.selectPage(new Page<>(pageNum, pageSize),
                new QueryWrapper<DiscussionPost>().eq("discussion_id", discussionId)
                        .orderByDesc("pinned", "created_at", "id"));
        List<com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post> data = result.getRecords()
                .stream().map(post -> toPost(post, canManage(course))).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    public SaResult post(String discussionId, PostInput request) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (course == null || !isMember(course)) {
            return forbidden();
        }
        if (!PUBLISHED.equals(discussion.getStatus())) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨当前未开放");
        }
        LocalDateTime now = LocalDateTime.now();
        if ((discussion.getStartsAt() != null && now.isBefore(discussion.getStartsAt()))
                || (discussion.getEndsAt() != null && now.isAfter(discussion.getEndsAt()))) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "当前不在研讨时间范围内");
        }
        if (request == null || request.content() == null || request.content().isBlank()
                || request.content().trim().length() > MAX_POST_LENGTH) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "发言内容不能为空且不能超过 10000 个字符");
        }
        boolean anonymous = Boolean.TRUE.equals(request.anonymous());
        if (anonymous && !Boolean.TRUE.equals(discussion.getAnonymousEnabled())) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "该研讨未开放匿名发言");
        }
        if (request.parentId() != null && !request.parentId().isBlank()) {
            DiscussionPost parent = postMapper.selectById(request.parentId().trim());
            if (parent == null || !discussionId.equals(parent.getDiscussionId())) {
                return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "回复目标不存在或不属于该研讨");
            }
        }
        DiscussionPost post = new DiscussionPost();
        post.setId(UUID.randomUUID().toString());
        post.setDiscussionId(discussionId);
        post.setParentId(blankToNull(request.parentId()));
        post.setUserId(StpUtil.getLoginIdAsString());
        post.setContent(request.content().trim());
        post.setAnonymous(anonymous);
        post.setPinned(false);
        post.setCreatedAt(now);
        if (postMapper.insert(post) != 1) {
            throw new IllegalStateException("Failed to create discussion post");
        }
        return SaResult.data(toPost(post, canManage(course)));
    }

    @Override
    @Transactional
    public SaResult like(String postId, Like request) {
        DiscussionPost post = postMapper.selectById(postId);
        if (post == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "发言不存在");
        }
        Discussion discussion = discussionMapper.selectById(post.getDiscussionId());
        if (discussion == null || !canAccess(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if ("DRAFT".equals(discussion.getStatus()) && !canManage(course)) return forbidden();
        if (request == null || request.liked() == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "点赞状态不能为空");
        }
        String userId = StpUtil.getLoginIdAsString();
        DiscussionPostLike existing = likeMapper.selectOne(new QueryWrapper<DiscussionPostLike>()
                .eq("post_id", postId).eq("user_id", userId));
        if (request.liked() && existing == null) {
            DiscussionPostLike like = new DiscussionPostLike();
            like.setPostId(postId);
            like.setUserId(userId);
            like.setCreatedAt(LocalDateTime.now());
            likeMapper.insert(like);
        } else if (!request.liked() && existing != null) {
            likeMapper.delete(new QueryWrapper<DiscussionPostLike>()
                    .eq("post_id", postId).eq("user_id", userId));
        }
        return SaResult.ok();
    }

    @Override
    public SaResult pinPost(String postId, Pin request) {
        DiscussionPost post = postMapper.selectById(postId);
        if (post == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "发言不存在");
        }
        Discussion discussion = discussionMapper.selectById(post.getDiscussionId());
        if (!canManage(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (request == null || request.pinned() == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "置顶状态不能为空");
        }
        post.setPinned(request.pinned());
        return postMapper.updateById(post) == 1 ? SaResult.ok() : ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "更新发言置顶状态失败");
    }

    @Override
    public SaResult report(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canManage(course)) {
            return forbidden();
        }
        long postCount = postMapper.selectCount(new QueryWrapper<DiscussionPost>()
                .eq("discussion_id", discussionId));
        long participantCount = postMapper.selectMaps(new QueryWrapper<DiscussionPost>()
                .select("DISTINCT user_id").eq("discussion_id", discussionId)).size();
        List<DiscussionPost> highlights = postMapper.selectList(new QueryWrapper<DiscussionPost>()
                .eq("discussion_id", discussionId).orderByDesc("pinned", "created_at").last("LIMIT 5"));
        List<com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post> highlightDtos = highlights.stream()
                .map(post -> toPost(post, true)).toList();
        return SaResult.data(new Report(discussionId, postCount, participantCount, highlightDtos));
    }

    @Override
    public SaResult reportContent(com.tshh.classCore.discussion.entity.dto.DiscussionDtos.ContentReport request) {
        if (request == null || request.targetType() == null || request.targetId() == null
                || request.reason() == null || request.reason().isBlank()
                || request.reason().trim().length() > 2000) {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "举报对象和原因不能为空，原因不能超过 2000 个字符");
        }
        String type = request.targetType().trim().toUpperCase();
        String targetType;
        String targetId = request.targetId().trim();
        String context;
        if (List.of("POST", "DISCUSSION_POST").contains(type)) {
            DiscussionPost post = postMapper.selectById(targetId);
            if (post == null) return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "举报目标不存在");
            Discussion discussion = discussionMapper.selectById(post.getDiscussionId());
            Course course = discussion == null ? null : courseMapper.selectById(discussion.getCourseId());
            if (!canAccess(course)) return forbidden();
            targetType = "DISCUSSION_POST";
            targetId = post.getId();
            context = post.getContent();
        } else if ("QUESTION".equals(type)) {
            Question question = questionMapper.selectById(targetId);
            if (question == null) return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "举报目标不存在");
            if (question.getCourseId() != null
                    && !canAccess(courseMapper.selectById(question.getCourseId()))) return forbidden();
            if (question.getCourseId() == null
                    && !("SHARED".equals(question.getScope()) && "APPROVED".equals(question.getReviewStatus()))
                    && !StpUtil.hasRole("admin")
                    && !StpUtil.getLoginIdAsString().equals(question.getOwnerId())) return forbidden();
            targetType = "QUESTION";
            context = question.getStem();
        } else {
            return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "举报对象类型无效");
        }
        com.tshh.classCore.discussion.entity.ContentReport report =
                new com.tshh.classCore.discussion.entity.ContentReport();
        report.setId(UUID.randomUUID().toString());
        report.setReporterId(StpUtil.getLoginIdAsString());
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(request.reason().trim());
        report.setStatus("PENDING");
        report.setContext(context);
        report.setCreatedAt(LocalDateTime.now());
        if (reportMapper.insert(report) != 1) {
            throw new IllegalStateException("Failed to submit content report");
        }
        return SaResult.data(new Id(report.getId()));
    }

    private com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Discussion toDiscussion(Discussion discussion) {
        return new com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Discussion(
                discussion.getId(), discussion.getCourseId(), discussion.getTitle(), discussion.getRequirement(),
                discussion.getAnonymousEnabled(), discussion.getStartsAt(), discussion.getEndsAt(),
                discussion.getStatus(), discussion.getPinned());
    }

    private com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post toPost(
            DiscussionPost post, boolean privilegedView) {
        SysUser user = userMapper.selectById(post.getUserId());
        boolean anonymous = Boolean.TRUE.equals(post.getAnonymous());
        String displayName = anonymous && !privilegedView ? "匿名用户"
                : user == null ? "已注销用户" : user.getName();
        String userId = StpUtil.getLoginIdAsString();
        boolean liked = likeMapper.selectCount(new QueryWrapper<DiscussionPostLike>()
                .eq("post_id", post.getId()).eq("user_id", userId)) > 0;
        long likeCount = likeMapper.selectCount(new QueryWrapper<DiscussionPostLike>().eq("post_id", post.getId()));
        return new com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post(
                post.getId(), post.getDiscussionId(), post.getParentId(), displayName, post.getContent(),
                post.getCreatedAt(), post.getPinned(), liked, likeCount);
    }

    private String validateInput(DiscussionInput request) {
        if (request == null || request.title() == null || request.title().isBlank()
                || request.title().trim().length() > 200) {
            return "研讨标题不能为空且不能超过 200 个字符";
        }
        if (request.requirement() != null && request.requirement().length() > 10000) {
            return "研讨说明不能超过 10000 个字符";
        }
        if (request.startsAt() != null && request.endsAt() != null
                && !request.endsAt().isAfter(request.startsAt())) {
            return "研讨结束时间必须晚于开始时间";
        }
        return null;
    }

    private boolean canAccess(Course course) {
        return course != null && (canManage(course) || isMember(course));
    }

    private boolean canManage(Course course) {
        return course != null && (StpUtil.hasRole("admin")
                || StpUtil.getLoginIdAsString().equals(course.getTeacherId()));
    }

    private boolean isMember(Course course) {
        if (course == null) {
            return false;
        }
        if (StpUtil.getLoginIdAsString().equals(course.getTeacherId()) || StpUtil.hasRole("admin")) {
            return true;
        }
        return memberMapper.selectCount(new QueryWrapper<CourseMember>()
                .eq("course_id", course.getId())
                .eq("user_id", StpUtil.getLoginIdAsString())
                .eq("status", ACTIVE_MEMBER)) > 0;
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
        return pageNum != null && pageNum > 0 && pageSize != null && pageSize >= 5 && pageSize <= 100
                && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private SaResult forbidden() {
        return ResponseCodes.error(ResponseCodes.Module.DISCUSSION, "无权执行此操作");
    }
}
