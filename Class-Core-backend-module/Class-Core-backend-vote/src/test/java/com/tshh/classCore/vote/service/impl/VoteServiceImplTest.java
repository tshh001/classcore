package com.tshh.classCore.vote.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.notification.service.NotificationService;
import com.tshh.classCore.vote.entity.Vote;
import com.tshh.classCore.vote.entity.VoteBallot;
import com.tshh.classCore.vote.entity.VoteBallotOption;
import com.tshh.classCore.vote.mapper.VoteBallotMapper;
import com.tshh.classCore.vote.mapper.VoteBallotOptionMapper;
import com.tshh.classCore.vote.mapper.VoteMapper;
import com.tshh.classCore.vote.mapper.VoteOptionMapper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VoteServiceImplTest {
    @Test
    void archivedCourseCannotCreateVote() {
        Course course = new Course();
        course.setId("course-id");
        course.setStatus("ARCHIVED");
        CourseMapper courseMapper = mock(CourseMapper.class);
        VoteMapper voteMapper = mock(VoteMapper.class);
        when(courseMapper.selectById("course-id")).thenReturn(course);
        VoteServiceImpl service = new VoteServiceImpl(
                voteMapper, mock(VoteOptionMapper.class), mock(VoteBallotMapper.class),
                mock(VoteBallotOptionMapper.class), courseMapper, mock(CourseMemberMapper.class),
                mock(NotificationService.class));

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            assertNotEquals(200, service.create("course-id", null).getCode());
        }

        verify(voteMapper, never()).insert(any(Vote.class));
    }

    @Test
    void studentCanRestoreTheirOwnBallotAfterReloadingAnOpenVote() {
        Vote vote = new Vote();
        vote.setId("vote-id");
        vote.setCourseId("course-id");
        VoteBallot ballot = new VoteBallot();
        ballot.setId("ballot-id");
        VoteBallotOption choice = new VoteBallotOption();
        choice.setOptionId("option-id");
        VoteMapper voteMapper = mock(VoteMapper.class);
        VoteBallotMapper ballotMapper = mock(VoteBallotMapper.class);
        VoteBallotOptionMapper choiceMapper = mock(VoteBallotOptionMapper.class);
        CourseMapper courseMapper = mock(CourseMapper.class);
        CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
        when(voteMapper.selectById("vote-id")).thenReturn(vote);
        when(courseMapper.selectById("course-id")).thenReturn(new Course());
        when(memberMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L);
        when(ballotMapper.selectOne(any(QueryWrapper.class))).thenReturn(ballot);
        when(choiceMapper.selectList(any(QueryWrapper.class))).thenReturn(java.util.List.of(choice));
        VoteServiceImpl service = new VoteServiceImpl(
                voteMapper, mock(VoteOptionMapper.class), ballotMapper, choiceMapper, courseMapper,
                memberMapper, mock(NotificationService.class));

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");
            var result = service.myBallot("vote-id");
            assertEquals(200, result.getCode());
            assertInstanceOf(java.util.List.class, result.getData());
            assertEquals(java.util.List.of("option-id"), result.getData());
        }
    }

    @Test
    void publishingVoteNotifiesActiveCourseMembers() {
        VoteMapper voteMapper = mock(VoteMapper.class);
        VoteOptionMapper optionMapper = mock(VoteOptionMapper.class);
        CourseMapper courseMapper = mock(CourseMapper.class);
        NotificationService notificationService = mock(NotificationService.class);
        Vote vote = new Vote();
        vote.setId("vote-id");
        vote.setCourseId("course-id");
        vote.setTitle("课程安排投票");
        vote.setStatus("DRAFT");
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        when(voteMapper.selectById("vote-id")).thenReturn(vote);
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(optionMapper.selectCount(any(QueryWrapper.class))).thenReturn(2L);
        when(voteMapper.updateById(vote)).thenReturn(1);
        VoteServiceImpl service = new VoteServiceImpl(
                voteMapper,
                optionMapper,
                mock(VoteBallotMapper.class),
                mock(VoteBallotOptionMapper.class),
                courseMapper,
                mock(CourseMemberMapper.class),
                notificationService
        );

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            var result = service.publish("vote-id");

            assertEquals(200, result.getCode());
        }

        verify(notificationService).notifyCourseMembers(
                "course-id",
                "VOTE",
                "课程安排投票",
                "教师发布了新的课程投票，点击查看并参与。",
                "/pages/vote-list?courseId=course-id"
        );
    }
}
