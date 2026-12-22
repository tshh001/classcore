package com.tshh.classCore.administration.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdministrationUserLifecycleTest {
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private CourseMapper courseMapper;
    @InjectMocks
    private AdministrationServiceImpl administrationService;

    @Test
    void refusesToDisableTeacherWithNonArchivedCourses() {
        SysUser teacher = new SysUser();
        teacher.setId("teacher-id");
        teacher.setStatus(1);
        SysUser request = new SysUser();
        request.setStatus(0);
        when(userMapper.selectById("teacher-id")).thenReturn(teacher);
        when(courseMapper.selectCount(any(QueryWrapper.class))).thenReturn(1L);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);

            SaResult result = administrationService.updateUserStatus("teacher-id", request);

            assertNotEquals(200, result.getCode());
        }

        verify(userMapper, never()).updateById(any(SysUser.class));
    }
}
