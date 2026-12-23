package com.tshh.classCore.discussion.service.impl;

import com.tshh.classCore.discussion.result.DiscussionResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.assessment.mapper.QuestionMapper;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.common.event.CourseNotificationEvent;
import com.tshh.classCore.common.event.UserNotificationEvent;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.ContentReport;
import com.tshh.classCore.discussion.entity.DiscussionPostLike;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.*;
import com.tshh.classCore.discussion.mapper.ContentReportMapper;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostLikeMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import com.tshh.classCore.discussion.service.DiscussionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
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
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public SaResult list(String courseId, Long pageNum, Long pageSize, String status) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return DiscussionResponseCodes.error("课程不存在");
        }
        if (!canAccess(course)) {
            return forbidden();
        }
        if (!validPage(pageNum, pageSize)) {
            return DiscussionResponseCodes.error("分页参数无效");
        }
        QueryWrapper<Discussion> query = new QueryWrapper<Discussion>()
                .eq("course_id", courseId).orderByDesc("pinned", "created_at", "id");
        if (!canManage(course)) {
            query.in("status", List.of(PUBLISHED, CLOSED));
        }
        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            if (!List.of("DRAFT", PUBLISHED, CLOSED).contains(normalizedStatus)) {
                return DiscussionResponseCodes.error("研讨状态无效");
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
    public SaResult create(String courseId, Discussion request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return DiscussionResponseCodes.error("课程不存在");
        }
        if (!canWrite(course)) {
            return forbidden();
        }
        String error = validateInput(request);
        if (error != null) {
            return DiscussionResponseCodes.error(error);
        }
        Discussion discussion = new Discussion();
        discussion.setId(UUID.randomUUID().toString());
        discussion.setCourseId(courseId);
        discussion.setTitle(request.getTitle().trim());
        discussion.setRequirement(blankToNull(request.getRequirement()));
        discussion.setAnonymousEnabled(Boolean.TRUE.equals(request.getAnonymousEnabled()));
        discussion.setStartsAt(request.getStartsAt());
        discussion.setEndsAt(request.getEndsAt());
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
            return DiscussionResponseCodes.error("研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canAccess(course) || (!canManage(course) && "DRAFT".equals(discussion.getStatus()))) {
            return forbidden();
        }
        return SaResult.data(toDiscussion(discussion));
    }

    @Override
    public SaResult update(String discussionId, Discussion request) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canWrite(course)) {
            return forbidden();
        }
        if (!"DRAFT".equals(discussion.getStatus())) {
            return DiscussionResponseCodes.error("只有草稿状态的研讨可以编辑");
        }
        String error = validateInput(request);
        if (error != null) {
            return DiscussionResponseCodes.error(error);
        }
        discussion.setTitle(request.getTitle().trim());
        discussion.setRequirement(blankToNull(request.getRequirement()));
        discussion.setAnonymousEnabled(Boolean.TRUE.equals(request.getAnonymousEnabled()));
        discussion.setStartsAt(request.getStartsAt());
        discussion.setEndsAt(request.getEndsAt());
        return discussionMapper.updateById(discussion) == 1
                ? SaResult.data(toDiscussion(discussion)) : DiscussionResponseCodes.error("研讨更新失败");
    }

    @Override
    @Transactional
    public SaResult publish(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        if (!canWrite(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (!"DRAFT".equals(discussion.getStatus())) {
            return DiscussionResponseCodes.error("只有草稿状态的研讨可以发布");
        }
        discussion.setStatus(PUBLISHED);
        if (discussionMapper.updateById(discussion) != 1) {
            return DiscussionResponseCodes.error("发布研讨失败");
        }
        eventPublisher.publishEvent(new CourseNotificationEvent(
                discussion.getCourseId(),
                "DISCUSSION",
                discussion.getTitle(),
                "教师发布了新的课程研讨，请进入课程查看并参与。",
                "/pages/discussion-list?courseId=" + discussion.getCourseId()
        ));
        return SaResult.ok();
    }

    @Override
    public SaResult close(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        if (!canWrite(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (!PUBLISHED.equals(discussion.getStatus())) {
            return DiscussionResponseCodes.error("只有已发布的研讨可以关闭");
        }
        discussion.setStatus(CLOSED);
        return discussionMapper.updateById(discussion) == 1 ? SaResult.ok() : DiscussionResponseCodes.error("关闭研讨失败");
    }

    @Override
    public SaResult pinDiscussion(String discussionId, Discussion request) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        if (!canWrite(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (request == null || request.getPinned() == null) {
            return DiscussionResponseCodes.error("置顶状态不能为空");
        }
        discussion.setPinned(request.getPinned());
        return discussionMapper.updateById(discussion) == 1 ? SaResult.ok() : DiscussionResponseCodes.error("更新置顶状态失败");
    }

    @Override
    @Transactional
    public SaResult delete(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        if (!canWrite(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        List<DiscussionPost> posts = postMapper.selectList(new QueryWrapper<DiscussionPost>()
                .eq("discussion_id", discussionId).select("id", "parent_id"));
        List<String> postIds = posts.stream().map(DiscussionPost::getId).toList();
        if (!postIds.isEmpty()) {
            likeMapper.delete(new QueryWrapper<DiscussionPostLike>().in("post_id", postIds));
            Set<String> remaining = new HashSet<>(postIds);
            while (!remaining.isEmpty()) {
                Set<String> parentIds = posts.stream()
                        .map(DiscussionPost::getParentId)
                        .filter(parentId -> parentId != null && remaining.contains(parentId))
                        .collect(java.util.stream.Collectors.toSet());
                List<String> leaves = remaining.stream().filter(id -> !parentIds.contains(id)).toList();
                if (leaves.isEmpty()) {
                    throw new IllegalStateException("Discussion post replies contain a cycle");
                }
                if (postMapper.delete(new QueryWrapper<DiscussionPost>().in("id", leaves)) != leaves.size()) {
                    throw new IllegalStateException("Failed to delete discussion posts");
                }
                remaining.removeAll(leaves);
            }
        }
        return discussionMapper.deleteById(discussionId) == 1 ? SaResult.ok() : DiscussionResponseCodes.error("删除研讨失败");
    }

    @Override
    public SaResult posts(String discussionId, Long pageNum, Long pageSize) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!canAccess(course) || (!canManage(course) && "DRAFT".equals(discussion.getStatus()))) {
            return forbidden();
        }
        if (!validPage(pageNum, pageSize)) {
            return DiscussionResponseCodes.error("分页参数无效");
        }
        IPage<DiscussionPost> result = postMapper.selectPage(new Page<>(pageNum, pageSize),
                new QueryWrapper<DiscussionPost>().eq("discussion_id", discussionId)
                        .orderByDesc("pinned", "created_at", "id"));
        List<com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post> data = result.getRecords()
                .stream().map(post -> toPost(post, canManage(course), course)).toList();
        return SaResult.data(toPage(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    @Transactional
    public SaResult post(String discussionId, DiscussionPost request) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
        }
        Course course = courseMapper.selectById(discussion.getCourseId());
        if (!isCourseWritable(course) || !isMember(course)) {
            return forbidden();
        }
        if (!PUBLISHED.equals(discussion.getStatus())) {
            return DiscussionResponseCodes.error("研讨当前未开放");
        }
        LocalDateTime now = LocalDateTime.now();
        if ((discussion.getStartsAt() != null && now.isBefore(discussion.getStartsAt()))
                || (discussion.getEndsAt() != null && !now.isBefore(discussion.getEndsAt()))) {
            return DiscussionResponseCodes.error("当前不在研讨时间范围内");
        }
        if (request == null || request.getContent() == null || request.getContent().isBlank()
                || request.getContent().trim().length() > MAX_POST_LENGTH) {
            return DiscussionResponseCodes.error("发言内容不能为空且不能超过 10000 个字符");
        }
        boolean anonymous = Boolean.TRUE.equals(request.getAnonymous());
        if (anonymous && !Boolean.TRUE.equals(discussion.getAnonymousEnabled())) {
            return DiscussionResponseCodes.error("该研讨未开放匿名发言");
        }
        DiscussionPost parent = null;
        if (request.getParentId() != null && !request.getParentId().isBlank()) {
            parent = postMapper.selectById(request.getParentId().trim());
            if (parent == null || !discussionId.equals(parent.getDiscussionId())) {
                return DiscussionResponseCodes.error("回复目标不存在或不属于该研讨");
            }
        }
        DiscussionPost post = new DiscussionPost();
        post.setId(UUID.randomUUID().toString());
        post.setDiscussionId(discussionId);
        post.setParentId(blankToNull(request.getParentId()));
        String authorId = StpUtil.getLoginIdAsString();
        post.setUserId(authorId);
        post.setContent(request.getContent().trim());
        post.setAnonymous(anonymous);
        post.setPinned(false);
        post.setCreatedAt(now);
        if (postMapper.insert(post) != 1) {
            throw new IllegalStateException("Failed to create discussion post");
        }
        notifyPostParticipants(discussion, course, post, parent, authorId, anonymous);
        return SaResult.data(toPost(post, canManage(course), course));
    }

    private void notifyPostParticipants(Discussion discussion, Course course, DiscussionPost post,
                                        DiscussionPost parent, String authorId, boolean anonymous) {
        String targetUrl = "/pages/discussion-detail?discussionId=" + discussion.getId();
        SysUser author = userMapper.selectById(authorId);
        String authorLabel = anonymous ? "匿名同学"
                : author == null || author.getName() == null || author.getName().isBlank()
                ? "一名同学" : author.getName();
        if (parent != null && !authorId.equals(parent.getUserId())) {
            eventPublisher.publishEvent(new UserNotificationEvent(
                    parent.getUserId(), "DISCUSSION_REPLY", "你的研讨发言有新回复",
                    authorLabel + "回复了你在「" + discussion.getTitle() + "」中的发言。", targetUrl));
        }
        boolean teacherAuthor = course != null && authorId.equals(course.getTeacherId());
        if (!teacherAuthor && parent == null && course != null) {
            eventPublisher.publishEvent(new UserNotificationEvent(
                    course.getTeacherId(), "DISCUSSION_QUESTION", "学生发布了新的研讨发言",
                    authorLabel + "在研讨「" + discussion.getTitle() + "」中发布了新发言。", targetUrl));
        }
    }

    @Override
    @Transactional
    public SaResult like(String postId, Like request) {
        DiscussionPost post = postMapper.selectById(postId);
        if (post == null) {
            return DiscussionResponseCodes.error("发言不存在");
        }
        Discussion discussion = discussionMapper.selectById(post.getDiscussionId());
        Course course = discussion == null ? null : courseMapper.selectById(discussion.getCourseId());
        if (discussion == null || !canAccess(course) || !isCourseWritable(course)) {
            return forbidden();
        }
        if ("DRAFT".equals(discussion.getStatus()) && !canManage(course)) return forbidden();
        if (request == null || request.liked() == null) {
            return DiscussionResponseCodes.error("点赞状态不能为空");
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
    public SaResult pinPost(String postId, DiscussionPost request) {
        DiscussionPost post = postMapper.selectById(postId);
        if (post == null) {
            return DiscussionResponseCodes.error("发言不存在");
        }
        Discussion discussion = discussionMapper.selectById(post.getDiscussionId());
        if (!canWrite(courseMapper.selectById(discussion.getCourseId()))) {
            return forbidden();
        }
        if (request == null || request.getPinned() == null) {
            return DiscussionResponseCodes.error("置顶状态不能为空");
        }
        post.setPinned(request.getPinned());
        return postMapper.updateById(post) == 1 ? SaResult.ok() : DiscussionResponseCodes.error("更新发言置顶状态失败");
    }

    @Override
    public SaResult report(String discussionId) {
        Discussion discussion = discussionMapper.selectById(discussionId);
        if (discussion == null) {
            return DiscussionResponseCodes.error("研讨不存在");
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
                .map(post -> toPost(post, true, course)).toList();
        return SaResult.data(new Report(discussionId, postCount, participantCount, highlightDtos));
    }

    @Override
    public SaResult reportContent(ContentReport request) {
        if (request == null || request.getTargetType() == null || request.getTargetId() == null
                || request.getReason() == null || request.getReason().isBlank()
                || request.getReason().trim().length() > 2000) {
            return DiscussionResponseCodes.error("举报对象和原因不能为空，原因不能超过 2000 个字符");
        }
        String type = request.getTargetType().trim().toUpperCase();
        String targetType;
        String targetId = request.getTargetId().trim();
        String context;
        if (List.of("POST", "DISCUSSION_POST").contains(type)) {
            DiscussionPost post = postMapper.selectById(targetId);
            if (post == null) return DiscussionResponseCodes.error("举报目标不存在");
            Discussion discussion = discussionMapper.selectById(post.getDiscussionId());
            Course course = discussion == null ? null : courseMapper.selectById(discussion.getCourseId());
            if (!canAccess(course)) return forbidden();
            targetType = "DISCUSSION_POST";
            targetId = post.getId();
            context = post.getContent();
        } else if ("QUESTION".equals(type)) {
            Question question = questionMapper.selectById(targetId);
            if (question == null) return DiscussionResponseCodes.error("举报目标不存在");
            if (question.getCourseId() != null
                    && !canAccess(courseMapper.selectById(question.getCourseId()))) return forbidden();
            if (question.getCourseId() == null
                    && !("SHARED".equals(question.getScope()) && "APPROVED".equals(question.getReviewStatus()))
                    && !StpUtil.hasRole("admin")
                    && !StpUtil.getLoginIdAsString().equals(question.getOwnerId())) return forbidden();
            targetType = "QUESTION";
            context = question.getStem();
        } else {
            return DiscussionResponseCodes.error("举报对象类型无效");
        }
        com.tshh.classCore.discussion.entity.ContentReport report =
                new com.tshh.classCore.discussion.entity.ContentReport();
        report.setId(UUID.randomUUID().toString());
        report.setReporterId(StpUtil.getLoginIdAsString());
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(request.getReason().trim());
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
            DiscussionPost post, boolean privilegedView, Course course) {
        SysUser user = userMapper.selectById(post.getUserId());
        boolean anonymous = Boolean.TRUE.equals(post.getAnonymous());
        boolean hidden = anonymous && !privilegedView;
        String displayName = hidden ? "匿名用户"
                : user == null ? "已注销用户" : user.getName();
        boolean courseTeacher = course != null && Objects.equals(course.getTeacherId(), post.getUserId());
        String authorDepartment = hidden || !courseTeacher || user == null ? null : user.getDepartment();
        String authorTitle = hidden || !courseTeacher || user == null ? null : user.getTitle();
        String authorContact = hidden || !courseTeacher || user == null ? null : user.getContact();
        String userId = StpUtil.getLoginIdAsString();
        boolean liked = likeMapper.selectCount(new QueryWrapper<DiscussionPostLike>()
                .eq("post_id", post.getId()).eq("user_id", userId)) > 0;
        long likeCount = likeMapper.selectCount(new QueryWrapper<DiscussionPostLike>().eq("post_id", post.getId()));
        return new com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post(
                post.getId(), post.getDiscussionId(), post.getParentId(), displayName,
                authorDepartment, authorTitle, authorContact, post.getContent(),
                post.getCreatedAt(), post.getPinned(), liked, likeCount);
    }

    private String validateInput(Discussion request) {
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()
                || request.getTitle().trim().length() > 200) {
            return "研讨标题不能为空且不能超过 200 个字符";
        }
        if (request.getRequirement() != null && request.getRequirement().length() > 10000) {
            return "研讨说明不能超过 10000 个字符";
        }
        if (request.getStartsAt() != null && request.getEndsAt() != null
                && !request.getEndsAt().isAfter(request.getStartsAt())) {
            return "研讨结束时间必须晚于开始时间";
        }
        return null;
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

    private <T> PageEntity<T> toPage(Long pageNum, Long pageSize, long total, List<T> data) {
        PageEntity<T> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private boolean validPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0 && pageSize != null && pageSize >= 1 && pageSize <= 100
                && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private SaResult forbidden() {
        return DiscussionResponseCodes.error("无权执行此操作");
    }
}
