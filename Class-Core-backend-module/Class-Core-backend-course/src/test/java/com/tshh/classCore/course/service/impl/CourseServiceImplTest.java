package com.tshh.classCore.course.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseJoinApplication;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.entity.MajorClassDictionary;
import com.tshh.classCore.course.entity.MajorDictionary;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.common.event.UserNotificationEvent;
import com.tshh.classCore.course.entity.dto.CourseDtos.JoinCode;
import com.tshh.classCore.course.mapper.CatalogItemMapper;
import com.tshh.classCore.course.mapper.CourseJoinApplicationMapper;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.course.mapper.DepartmentDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorClassDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorDictionaryMapper;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.argThat;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private CourseMemberMapper memberMapper;
    @Mock
    private CourseJoinApplicationMapper applicationMapper;
    @Mock
    private CatalogItemMapper catalogItemMapper;
    @Mock
    private DepartmentDictionaryMapper departmentDictionaryMapper;
    @Mock
    private MajorDictionaryMapper majorDictionaryMapper;
    @Mock
    private MajorClassDictionaryMapper majorClassDictionaryMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private UserAuthorizationService authorizationService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private CourseServiceImpl courseService;

    @BeforeEach
    void setUp() {
        courseService = new CourseServiceImpl(
                courseMapper, memberMapper, applicationMapper, catalogItemMapper,
                departmentDictionaryMapper, majorDictionaryMapper, majorClassDictionaryMapper, userMapper,
                authorizationService, eventPublisher);
    }

    @Test
    void differentTeachersCanReuseSameSixDigitMajorCourseNumber() {
        when(majorDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(major(), major());
        when(majorClassDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(majorClass(), majorClass());
        when(departmentDictionaryMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L, 1L);
        when(catalogItemMapper.selectOne(any(QueryWrapper.class))).thenReturn(category(), category());
        when(courseMapper.insert(any(Course.class))).thenReturn(1, 1);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-one", "teacher-two");

            SaResult first = courseService.create(courseRequest("081200", "0812"));
            SaResult second = courseService.create(courseRequest("081200", "0812"));

            assertEquals(200, first.getCode());
            assertEquals(200, second.getCode());
        }

        ArgumentCaptor<Course> courses = ArgumentCaptor.forClass(Course.class);
        verify(courseMapper, org.mockito.Mockito.times(2)).insert(courses.capture());
        assertEquals("081200", courses.getAllValues().get(0).getCourseNo());
        assertEquals("081200", courses.getAllValues().get(1).getCourseNo());
        assertEquals("class-id", courses.getAllValues().get(0).getClassId());
        assertTrue(courses.getAllValues().get(0).getJoinCode().matches("[2-9A-HJ-NP-Z]{8}"));
        assertNotEquals(courses.getAllValues().get(0).getTeacherId(), courses.getAllValues().get(1).getTeacherId());
        assertNotEquals(courses.getAllValues().get(0).getJoinCode(), courses.getAllValues().get(1).getJoinCode());
    }

    @Test
    void rejectsCourseNumberThatDoesNotMatchTheMajorCode() {
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);

            SaResult result = courseService.create(courseRequest("081201", "0812"));

            assertEquals(2100, result.getCode());
        }

        verify(catalogItemMapper, never()).selectCount(any(QueryWrapper.class));
        verify(courseMapper, never()).insert(any(Course.class));
    }

    @Test
    void rejectsMajorCodeThatBelongsToAnotherDepartment() {
        when(majorDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);

            SaResult result = courseService.create(courseRequest("081200", "0812"));

            assertEquals(2100, result.getCode());
        }

        verify(courseMapper, never()).insert(any(Course.class));
    }

    @Test
    void rejectsClassThatDoesNotBelongToSelectedMajor() {
        when(majorDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(major());
        when(majorClassDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);

            SaResult result = courseService.create(courseRequest("081200", "0812"));

            assertEquals(2100, result.getCode());
        }

        verify(courseMapper, never()).insert(any(Course.class));
    }

    @Test
    void studentCanLeaveTheirOwnCourseAndTeacherIsNotified() {
        Course course = new Course();
        course.setId("course-id");
        course.setName("Biology");
        course.setTeacherId("teacher-id");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(memberMapper.update(isNull(), any(UpdateWrapper.class))).thenReturn(1);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");

            SaResult result = courseService.leaveCourse("course-id");

            assertEquals(200, result.getCode());
        }

        verify(memberMapper).update(isNull(), argThat(wrapper ->
                wrapper.getSqlSegment().contains("course_id")
                        && wrapper.getSqlSegment().contains("user_id")
                        && wrapper.getSqlSegment().contains("status")));
        verify(eventPublisher).publishEvent(any(UserNotificationEvent.class));
    }

    @Test
    void rejectsAssessmentMethodOutsideTheEnabledDictionary() {
        when(majorDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(major());
        when(majorClassDictionaryMapper.selectOne(any(QueryWrapper.class))).thenReturn(majorClass());
        when(departmentDictionaryMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L);
        when(catalogItemMapper.selectOne(any(QueryWrapper.class))).thenReturn(category());
        when(catalogItemMapper.selectCount(any(QueryWrapper.class))).thenReturn(0L);
        Course request = courseRequest("081200", "0812");
        request.setAssessmentMethod("随意填写");
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);

            SaResult result = courseService.create(request);

            assertEquals(2100, result.getCode());
        }

        verify(courseMapper, never()).insert(any(Course.class));
    }

    @Test
    void refreshesJoinCodeForCourseOwner() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setJoinCode("OLD23456");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(courseMapper.updateById(course)).thenReturn(1);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            SaResult result = courseService.refreshJoinCode("course-id");

            assertEquals(200, result.getCode());
            assertNotNull(result.getData());
            assertTrue(course.getJoinCode().matches("[2-9A-HJ-NP-Z]{8}"));
            assertNotEquals("OLD23456", course.getJoinCode());
        }
    }

    @Test
    void archivedCourseCanOnlyBeRestoredAsDraft() {
            Course course = new Course();
            course.setId("course-id");
            course.setTeacherId("teacher-id");
            course.setStatus("ARCHIVED");
            when(courseMapper.selectById("course-id")).thenReturn(course);
            when(courseMapper.updateById(course)).thenReturn(1);

            try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
                stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
                stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
                stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

                SaResult result = courseService.restore("course-id");

                assertEquals(200, result.getCode());
            }

            assertEquals("DRAFT", course.getStatus());
            verify(courseMapper).updateById(course);
        }

        @Test
        void archivedCourseCannotApprovePendingJoinApplications() {
            Course course = new Course();
            course.setId("course-id");
            course.setTeacherId("teacher-id");
            course.setStatus("ARCHIVED");
            when(courseMapper.selectById("course-id")).thenReturn(course);
            CourseJoinApplication request = new CourseJoinApplication();
            request.setStatus("APPROVED");

            try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
                stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
                stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
                stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

                SaResult result = courseService.reviewApplication(
                        "course-id", "application-id", request);

                assertNotEquals(200, result.getCode());
            }

            verify(applicationMapper, never()).selectOne(any(QueryWrapper.class));
            verify(memberMapper, never()).insert(any(CourseMember.class));
        }

        @Test
        void studentCanWithdrawOwnPendingJoinApplication() {
            when(applicationMapper.update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class))).thenReturn(1);

            try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
                stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");

                SaResult result = courseService.withdrawApplication("application-id");

                assertEquals(200, result.getCode());
            }

            verify(applicationMapper).update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class));
        }

        @Test
        void cannotWithdrawApplicationWhenItIsNotPendingOrOwned() {
            when(applicationMapper.update(org.mockito.ArgumentMatchers.isNull(), any(UpdateWrapper.class))).thenReturn(0);

            try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
                stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("other-student");

                SaResult result = courseService.withdrawApplication("application-id");

                assertNotEquals(200, result.getCode());
            }
        }

    @Test
    void acceptsJoinCodeWhenStudentBelongsToAnotherAdministrativeClass() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");
        SysUser student = new SysUser();
        student.setId("student-id");
        student.setClassId("another-class-id");
        when(courseMapper.selectOne(any(QueryWrapper.class))).thenReturn(course);
        when(userMapper.selectById("student-id")).thenReturn(student);
        when(applicationMapper.insert(any(CourseJoinApplication.class))).thenReturn(1);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");

            SaResult result = courseService.apply(new JoinCode("abcd2345"));

            assertEquals(200, result.getCode());
        }

        ArgumentCaptor<QueryWrapper> query = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(courseMapper).selectOne(query.capture());
        query.getValue().getSqlSegment();
        assertTrue(query.getValue().getParamNameValuePairs().containsValue("ABCD2345"),
                () -> query.getValue().getParamNameValuePairs().toString());
        verify(applicationMapper).insert(any(CourseJoinApplication.class));
    }

    @Test
    void repeatApplicationCreatesNewHistoryInsteadOfOverwritingPreviousDecision() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");
        SysUser student = new SysUser();
        student.setId("student-id");
        when(courseMapper.selectOne(any(QueryWrapper.class))).thenReturn(course);
        when(userMapper.selectById("student-id")).thenReturn(student);
        when(applicationMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        when(applicationMapper.insert(any(CourseJoinApplication.class))).thenReturn(1);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("student")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");

            SaResult result = courseService.apply(new JoinCode("ABCD2345"));

            assertEquals(200, result.getCode());
        }

        ArgumentCaptor<CourseJoinApplication> inserted =
                ArgumentCaptor.forClass(CourseJoinApplication.class);
        verify(applicationMapper).insert(inserted.capture());
        assertEquals("PENDING", inserted.getValue().getStatus());
        verify(applicationMapper, never()).updateById(any(CourseJoinApplication.class));
        verify(applicationMapper).selectOne(any(QueryWrapper.class));
    }

    @Test
    void rejectedJoinApplicationNotifiesTheStudent() {
        Course course = new Course();
        course.setId("course-id");
        course.setName("数学");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");
        CourseJoinApplication application = new CourseJoinApplication();
        application.setId("application-id");
        application.setCourseId("course-id");
        application.setUserId("student-id");
        application.setStatus("PENDING");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(applicationMapper.selectOne(any(QueryWrapper.class))).thenReturn(application);
        when(applicationMapper.updateById(application)).thenReturn(1);
        CourseJoinApplication decision = new CourseJoinApplication();
        decision.setStatus("REJECT");

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            SaResult result = courseService.reviewApplication("course-id", "application-id", decision);

            assertEquals(200, result.getCode());
        }

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertTrue(event.getValue() instanceof UserNotificationEvent notification
                && "student-id".equals(notification.userId())
                && "COURSE_APPLICATION".equals(notification.type())
                && notification.content().contains("未通过"));
    }

    @Test
    void studentCourseListIsEmptyBeforeJoinApproval() {
        when(memberMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of());
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.courses(1L, 20L, null, null, null, null);

            assertEquals(200, result.getCode());
        }

        verify(courseMapper, never()).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void studentCanOpenPublishedCourseAfterJoinApproval() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");
        CourseMember member = new CourseMember();
        member.setCourseId("course-id");
        member.setUserId("student-id");
        member.setStatus("ACTIVE");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(memberMapper.selectOne(any(QueryWrapper.class))).thenReturn(member);
        SysUser teacher = new SysUser();
        teacher.setId("teacher-id");
        teacher.setName("张老师");
        when(userMapper.selectById("teacher-id")).thenReturn(teacher);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.detail("course-id");

            assertEquals(200, result.getCode());
            var detail = (com.tshh.classCore.course.entity.dto.CourseDtos.Course) result.getData();
            assertEquals("张老师", detail.teacherName());
        }
    }

    @Test
    void archivedCourseRemainsVisibleToExistingMembers() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("ARCHIVED");
        CourseMember member = new CourseMember();
        member.setCourseId("course-id");
        member.setUserId("student-id");
        member.setStatus("ACTIVE");
        when(memberMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(member));
        when(courseMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenAnswer(invocation -> {
            var page = invocation.getArgument(0, Page.class);
            page.setRecords(List.of(course));
            page.setTotal(1);
            return page;
        });
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.courses(1L, 20L, null, null, null, null);

            assertEquals(200, result.getCode());
            PageEntity<?> page = (PageEntity<?>) result.getData();
            assertEquals(1L, page.getTotal());
        }
    }

    @Test
    void ownerCanArchiveCourseWithoutDeletingItsRecords() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(courseMapper.updateById(course)).thenReturn(1);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            SaResult result = courseService.archive("course-id");

            assertEquals(200, result.getCode());
        }

        assertEquals("ARCHIVED", course.getStatus());
        verify(courseMapper).updateById(course);
    }

    @Test
    void memberImportRejectsNonStudentRoles() throws Exception {
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        SysUser teacher = new SysUser();
        teacher.setId("other-teacher-id");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(userMapper.selectOne(any(QueryWrapper.class))).thenReturn(teacher);
        when(authorizationService.rolesFor("other-teacher-id")).thenReturn(List.of("teacher"));
        MockMultipartFile csv = new MockMultipartFile("file", "members.csv", "text/csv",
                "account\nother-teacher".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            SaResult result = courseService.importMembers("course-id", csv);

            assertEquals(200, result.getCode());
        }

        verify(memberMapper, never()).insert(any(CourseMember.class));
    }

    @Test
    void teacherCourseListOnlyIncludesCoursesTheyOwn() {
        Page<Course> page = new Page<>(1, 20);
        page.setTotal(0);
        page.setRecords(List.of());
        when(courseMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(page);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.courses(1L, 20L, null, null, null, null);

            assertEquals(200, result.getCode());
        }

        verify(courseMapper).selectPage(any(Page.class), argThat(query ->
                query.getSqlSegment().contains("teacher_id")
                        && !query.getSqlSegment().contains("status")));
        verify(memberMapper, never()).selectList(any(QueryWrapper.class));
    }

    @Test
    void teacherCanFindAnotherPublishedCourseByItsExactClassCode() {
        Page<Course> page = new Page<>(1, 20);
        page.setTotal(0);
        page.setRecords(List.of());
        when(courseMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(page);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.courses(1L, 20L, null, null, null, "abcd2345");

            assertEquals(200, result.getCode());
        }

        verify(courseMapper).selectPage(any(Page.class), argThat(query ->
                !query.getSqlSegment().contains("teacher_id")
                        && query.getSqlSegment().contains("join_code")
                        && query.getSqlSegment().contains("status")
                        && query instanceof QueryWrapper<?> queryWrapper
                        && queryWrapper.getParamNameValuePairs().containsValue("ABCD2345")));
    }

    @Test
    void teacherCanOpenPublishedCourseDetailsWithItsClassCode() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("another-teacher");
        course.setJoinCode("ABCD2345");
        course.setStatus("PUBLISHED");
        course.setClassId(null);
        when(courseMapper.selectById("course-id")).thenReturn(course);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult courseNumberResult = courseService.detail("course-id", "081200");
            SaResult classCodeResult = courseService.detail("course-id", "abcd2345");

            assertNotEquals(200, courseNumberResult.getCode());
            assertEquals(200, classCodeResult.getCode());
        }
    }

    @Test
    void teacherSearchRejectsMajorCourseNumberInsteadOfReturningMisleadingResults() {
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.courses(1L, 20L, null, null, null, "081200");

            assertEquals(2100, result.getCode());
        }

        verify(courseMapper, never()).selectPage(any(Page.class), any(QueryWrapper.class));
    }

    @Test
    void studentCannotOpenPublishedCourseBeforeJoinApproval() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        course.setStatus("PUBLISHED");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(memberMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("student-id");
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);

            SaResult result = courseService.detail("course-id");

            assertEquals(2100, result.getCode());
        }
    }

    @Test
    void courseMemberListAcceptsPageSizeOneAndReturnsTheStudentName() {
        Course course = courseRequest("081200", "0812");
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        CourseMember member = new CourseMember();
        member.setCourseId("course-id");
        member.setUserId("student-id");
        member.setStatus("ACTIVE");
        Page<CourseMember> memberPage = new Page<>(1, 1);
        memberPage.setRecords(List.of(member));
        memberPage.setTotal(1);
        SysUser student = new SysUser();
        student.setId("student-id");
        student.setName("测试学生");
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(memberMapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(memberPage);
        when(userMapper.selectBatchIds(List.of("student-id"))).thenReturn(List.of(student));
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            SaResult result = courseService.members("course-id", 1L, 1L, null);

            assertEquals(200, result.getCode());
            PageEntity<?> page = (PageEntity<?>) result.getData();
            assertEquals(1L, page.getPageSize());
            assertEquals(1L, page.getTotal());
            assertEquals("测试学生", ((com.tshh.classCore.course.entity.dto.CourseDtos.Member)
                    page.getData().get(0)).name());
        }
    }

    private Course courseRequest(String courseNo, String majorCode) {
        Course course = new Course();
        course.setName("计算机基础");
        course.setSemester("2026-2027-1");
        course.setCourseNo(courseNo);
        course.setMajorCode(majorCode);
        course.setDepartmentId("department-id");
        course.setCategoryId("category-id");
        course.setClassId("class-id");
        return course;
    }

    private com.tshh.classCore.course.entity.CatalogItem category() {
        com.tshh.classCore.course.entity.CatalogItem item = new com.tshh.classCore.course.entity.CatalogItem();
        item.setId("category-id");
        item.setKind("CATEGORY");
        item.setName("专业核心课");
        item.setStatus(1);
        return item;
    }

    private MajorDictionary major() {
        MajorDictionary major = new MajorDictionary();
        major.setId("major-id");
        major.setCode("0812");
        major.setCourseNo("081200");
        major.setDepartmentId("department-id");
        major.setStatus(1);
        return major;
    }

    private MajorClassDictionary majorClass() {
        MajorClassDictionary item = new MajorClassDictionary();
        item.setId("class-id");
        item.setMajorId("major-id");
        item.setClassNumber("01");
        item.setStatus(1);
        return item;
    }
}
