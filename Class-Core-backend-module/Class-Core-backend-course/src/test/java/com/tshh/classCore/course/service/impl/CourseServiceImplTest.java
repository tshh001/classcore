package com.tshh.classCore.course.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CatalogItemMapper;
import com.tshh.classCore.course.mapper.CourseJoinApplicationMapper;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.course.mapper.DepartmentDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorDictionaryMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    private SysUserMapper userMapper;

    private CourseServiceImpl courseService;

    @BeforeEach
    void setUp() {
        courseService = new CourseServiceImpl(
                courseMapper, memberMapper, applicationMapper, catalogItemMapper,
                departmentDictionaryMapper, majorDictionaryMapper, userMapper);
    }

    @Test
    void differentTeachersCanReuseSameSixDigitMajorCourseNumber() {
        when(majorDictionaryMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L, 1L);
        when(departmentDictionaryMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L, 1L);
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
        assertNotEquals(courses.getAllValues().get(0).getTeacherId(), courses.getAllValues().get(1).getTeacherId());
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
        when(majorDictionaryMapper.selectCount(any(QueryWrapper.class))).thenReturn(0L);
        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);

            SaResult result = courseService.create(courseRequest("081200", "0812"));

            assertEquals(2100, result.getCode());
        }

        verify(courseMapper, never()).insert(any(Course.class));
    }

    private Course courseRequest(String courseNo, String majorCode) {
        Course course = new Course();
        course.setName("计算机基础");
        course.setSemester("2026-2027-1");
        course.setCourseNo(courseNo);
        course.setMajorCode(majorCode);
        course.setDepartmentId("department-id");
        return course;
    }
}
