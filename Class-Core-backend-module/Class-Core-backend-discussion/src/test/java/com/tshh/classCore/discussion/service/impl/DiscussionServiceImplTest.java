package com.tshh.classCore.discussion.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.mapper.QuestionMapper;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos;
import com.tshh.classCore.discussion.mapper.ContentReportMapper;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostLikeMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscussionServiceImplTest {
    @Mock private DiscussionMapper discussionMapper;
    @Mock private DiscussionPostMapper postMapper;
    @Mock private DiscussionPostLikeMapper likeMapper;
    @Mock private ContentReportMapper reportMapper;
    @Mock private CourseMapper courseMapper;
    @Mock private CourseMemberMapper memberMapper;
    @Mock private SysUserMapper userMapper;
    @Mock private QuestionMapper questionMapper;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    private DiscussionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DiscussionServiceImpl(discussionMapper, postMapper, likeMapper, reportMapper,
                courseMapper, memberMapper, userMapper, questionMapper, eventPublisher);
    }

    @Test
    void hidesStudentProfileFieldsFromDiscussionPosts() {
        DiscussionDtos.Post post = loadPost("student-id", false);

        assertEquals("学生", post.displayName());
        assertNull(post.authorDepartment());
        assertNull(post.authorTitle());
        assertNull(post.authorContact());
    }

    @Test
    void includesTeacherProfileFieldsInDiscussionPosts() {
        DiscussionDtos.Post post = loadPost("teacher-id", true);

        assertEquals("教师", post.displayName());
        assertEquals("计算机学院", post.authorDepartment());
        assertEquals("讲师", post.authorTitle());
        assertEquals("teacher@example.test", post.authorContact());
    }

    private DiscussionDtos.Post loadPost(String authorId, boolean teacherAuthor) {
        Discussion discussion = new Discussion();
        discussion.setId("discussion-id");
        discussion.setCourseId("course-id");
        discussion.setStatus("PUBLISHED");
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        DiscussionPost post = new DiscussionPost();
        post.setId("post-id");
        post.setDiscussionId("discussion-id");
        post.setUserId(authorId);
        post.setAnonymous(false);
        SysUser user = new SysUser();
        user.setId(authorId);
        user.setName(teacherAuthor ? "教师" : "学生");
        user.setDepartment("计算机学院");
        user.setTitle("讲师");
        user.setContact("teacher@example.test");

        when(discussionMapper.selectById("discussion-id")).thenReturn(discussion);
        when(courseMapper.selectById("course-id")).thenReturn(course);
        if (!teacherAuthor) {
            when(memberMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L);
        }
        when(postMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenAnswer(invocation -> {
            IPage<DiscussionPost> page = invocation.getArgument(0);
            page.setRecords(List.of(post));
            page.setTotal(1);
            return page;
        });
        when(userMapper.selectById(authorId)).thenReturn(user);
        when(likeMapper.selectCount(any(QueryWrapper.class))).thenReturn(0L);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(teacherAuthor);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn(authorId);
            SaResult result = service.posts("discussion-id", 1L, 20L);
            PageEntity<?> page = (PageEntity<?>) result.getData();
            return (DiscussionDtos.Post) page.getData().get(0);
        }
    }
}
