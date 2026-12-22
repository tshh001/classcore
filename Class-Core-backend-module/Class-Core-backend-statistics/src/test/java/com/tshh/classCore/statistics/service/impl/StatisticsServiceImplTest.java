package com.tshh.classCore.statistics.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.assessment.mapper.KnowledgePointMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptAnswerMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import com.tshh.classCore.material.mapper.MaterialDownloadMapper;
import com.tshh.classCore.material.mapper.MaterialMapper;
import com.tshh.classCore.statistics.entity.dto.StatisticsDtos.Overview;
import com.tshh.classCore.vote.mapper.VoteBallotMapper;
import com.tshh.classCore.vote.mapper.VoteMapper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class StatisticsServiceImplTest {
    @Test
    void participationCountsOnlyCurrentCourseMembers() {
        Course course = new Course();
        course.setId("course");
        course.setDepartmentId("department-1");
        course.setSemester("2026-2027-1");
        CourseMember activeMember = new CourseMember();
        activeMember.setCourseId("course");
        activeMember.setUserId("active-student");
        activeMember.setStatus("ACTIVE");
        Discussion discussion = new Discussion();
        discussion.setId("discussion");
        discussion.setCourseId("course");
        discussion.setStatus("PUBLISHED");
        DiscussionPost activePost = post("discussion", "active-student");
        DiscussionPost withdrawnPost = post("discussion", "withdrawn-student");

        CourseMapper courseMapper = mock(CourseMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        DiscussionMapper discussionMapper = mock(DiscussionMapper.class);
        DiscussionPostMapper postMapper = mock(DiscussionPostMapper.class);
        VoteMapper voteMapper = mock(VoteMapper.class);
        QuizMapper quizMapper = mock(QuizMapper.class);
        when(courseMapper.selectList(any())).thenReturn(List.of(course));
        when(memberMapper.selectList(any())).thenReturn(List.of(activeMember));
        when(discussionMapper.selectList(any())).thenReturn(List.of(discussion));
        when(discussionMapper.selectBatchIds(any())).thenReturn(List.of(discussion));
        when(postMapper.selectList(any())).thenReturn(List.of(activePost, withdrawnPost));
        when(voteMapper.selectList(any())).thenReturn(List.of());
        when(quizMapper.selectList(any())).thenReturn(List.of());
        StatisticsServiceImpl service = new StatisticsServiceImpl(
                courseMapper, memberMapper, discussionMapper, postMapper, voteMapper,
                mock(VoteBallotMapper.class), quizMapper, mock(QuizAttemptMapper.class),
                mock(QuizQuestionMapper.class), mock(QuizAttemptAnswerMapper.class),
                mock(KnowledgePointMapper.class), mock(MaterialMapper.class),
                mock(MaterialDownloadMapper.class), new ObjectMapper());

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);
            Overview overview = (Overview) service.overview(null, null).getData();

            assertEquals(1L, overview.participantCount());
            assertEquals(new BigDecimal("100.00"), overview.participationRate());
            assertEquals(1, overview.breakdown().size());
            assertEquals("department-1", overview.breakdown().get(0).departmentId());
            assertEquals("2026-2027-1", overview.breakdown().get(0).semester());
        }
    }

    private DiscussionPost post(String discussionId, String userId) {
        DiscussionPost post = new DiscussionPost();
        post.setDiscussionId(discussionId);
        post.setUserId(userId);
        return post;
    }
}
