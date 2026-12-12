package com.tshh.classCore.discussion.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.assessment.mapper.QuestionMapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.ContentReport;
import com.tshh.classCore.discussion.entity.dto.DiscussionDtos.Post;
import com.tshh.classCore.discussion.mapper.ContentReportMapper;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostLikeMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DiscussionServiceImplTest {
    @Test
    void anonymousPostRemainsAnonymousToItsAuthor() {
        DiscussionMapper discussionMapper = mock(DiscussionMapper.class);
        DiscussionPostMapper postMapper = mock(DiscussionPostMapper.class);
        DiscussionPostLikeMapper likeMapper = mock(DiscussionPostLikeMapper.class);
        CourseMapper courseMapper = mock(CourseMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        SysUserMapper userMapper = mock(SysUserMapper.class);
        Discussion discussion = new Discussion();
        discussion.setId("discussion-1");
        discussion.setCourseId("course-1");
        discussion.setStatus("PUBLISHED");
        discussion.setAnonymousEnabled(true);
        Course course = new Course();
        course.setId("course-1");
        course.setTeacherId("teacher-1");
        SysUser user = new SysUser();
        user.setName("Student Name");
        when(discussionMapper.selectById("discussion-1")).thenReturn(discussion);
        when(courseMapper.selectById("course-1")).thenReturn(course);
        when(memberMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L);
        when(userMapper.selectById("student-1")).thenReturn(user);
        when(postMapper.insert(any(DiscussionPost.class))).thenReturn(1);
        when(likeMapper.selectCount(any(QueryWrapper.class))).thenReturn(0L);
        DiscussionServiceImpl service = new DiscussionServiceImpl(
                discussionMapper, postMapper, likeMapper, mock(ContentReportMapper.class),
                courseMapper, memberMapper, userMapper, mock(QuestionMapper.class));

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-1");
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            DiscussionPost request = new DiscussionPost();
            request.setContent("anonymous response");
            request.setAnonymous(true);
            SaResult response = service.post("discussion-1", request);

            Post post = assertInstanceOf(Post.class, response.get("data"));
            assertEquals("匿名用户", post.displayName());
        }
    }

    @Test
    void questionReportPersistsQuestionTargetType() {
        QuestionMapper questionMapper = mock(QuestionMapper.class);
        ContentReportMapper reportMapper = mock(ContentReportMapper.class);
        Question question = new Question();
        question.setId("question-1");
        question.setStem("Question stem");
        question.setScope("SHARED");
        question.setReviewStatus("APPROVED");
        when(questionMapper.selectById("question-1")).thenReturn(question);
        when(reportMapper.insert(any(com.tshh.classCore.discussion.entity.ContentReport.class))).thenReturn(1);
        DiscussionServiceImpl service = new DiscussionServiceImpl(
                mock(DiscussionMapper.class), mock(DiscussionPostMapper.class),
                mock(DiscussionPostLikeMapper.class), reportMapper, mock(CourseMapper.class),
                mock(CourseMemberMapper.class), mock(SysUserMapper.class), questionMapper);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-1");

            ContentReport request = new ContentReport();
            request.setTargetType("QUESTION");
            request.setTargetId("question-1");
            request.setReason("needs review");
            SaResult response = service.reportContent(request);

            assertEquals(200, response.getCode());
            ArgumentCaptor<com.tshh.classCore.discussion.entity.ContentReport> report =
                    ArgumentCaptor.forClass(com.tshh.classCore.discussion.entity.ContentReport.class);
            verify(reportMapper).insert(report.capture());
            assertEquals("QUESTION", report.getValue().getTargetType());
            assertEquals("Question stem", report.getValue().getContext());
        }
    }
}
