package com.tshh.classCore.administration.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.classCore.administration.entity.AuditLog;
import com.tshh.classCore.administration.entity.Backup;
import com.tshh.classCore.administration.entity.SystemOperation;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.Reason;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.RestoreRequest;
import com.tshh.classCore.administration.mapper.AuditLogMapper;
import com.tshh.classCore.administration.mapper.BackupMapper;
import com.tshh.classCore.administration.mapper.SystemOperationMapper;
import com.tshh.classCore.common.maintenance.RestoreMaintenanceGuard;
import com.tshh.classCore.common.event.CourseNotificationEvent;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.DepartmentDictionary;
import com.tshh.classCore.course.entity.MajorClassDictionary;
import com.tshh.classCore.course.entity.MajorDictionary;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.DepartmentDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorClassDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorDictionaryMapper;
import com.tshh.classCore.vote.entity.Vote;
import com.tshh.classCore.vote.mapper.VoteMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.task.TaskRejectedException;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdministrationUserLifecycleTest {
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private DepartmentDictionaryMapper departmentMapper;
    @Mock
    private MajorDictionaryMapper majorMapper;
    @Mock
    private MajorClassDictionaryMapper majorClassMapper;
    @Mock
    private AuditLogMapper auditMapper;
    @Mock
    private BackupMapper backupMapper;
    @Mock
    private SystemOperationMapper operationMapper;
    @Mock
    private RestoreMaintenanceGuard maintenanceGuard;
    @Mock
    private BackupJobService backupJobService;
    @Mock
    private VoteMapper voteMapper;
    @Mock
    private ApplicationEventPublisher eventPublisher;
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

    @Test
    void adminUserUpdateSynchronizesCatalogIdsAndDisplayNames() {
        SysUser existing = new SysUser();
        existing.setId("student-id");
        DepartmentDictionary department = new DepartmentDictionary();
        department.setId("department-id");
        department.setName("Engineering");
        department.setStatus(1);
        MajorDictionary major = new MajorDictionary();
        major.setId("major-id");
        major.setDepartmentId("department-id");
        major.setName("Software Engineering");
        major.setStatus(1);
        MajorClassDictionary majorClass = new MajorClassDictionary();
        majorClass.setId("class-id");
        majorClass.setMajorId("major-id");
        majorClass.setClassNumber("02");
        majorClass.setStatus(1);
        SysUser request = new SysUser();
        request.setName("Student");
        request.setDepartmentId("department-id");
        request.setMajorId("major-id");
        request.setClassId("class-id");
        when(userMapper.selectById("student-id")).thenReturn(existing);
        when(departmentMapper.selectById("department-id")).thenReturn(department);
        when(majorMapper.selectById("major-id")).thenReturn(major);
        when(majorClassMapper.selectById("class-id")).thenReturn(majorClass);
        when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("admin-id");

            SaResult result = administrationService.updateUser("student-id", request);

            assertEquals(200, result.getCode());
        }

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateById(userCaptor.capture());
        assertEquals("department-id", userCaptor.getValue().getDepartmentId());
        assertEquals("major-id", userCaptor.getValue().getMajorId());
        assertEquals("class-id", userCaptor.getValue().getClassId());
        assertEquals("Engineering", userCaptor.getValue().getDepartment());
        assertEquals("Software Engineering 02班", userCaptor.getValue().getClassName());
        verify(auditMapper).insert(any(AuditLog.class));
    }

    @Test
    void closingVotePersistsReasonAndNotifiesCourseMembers() {
        Vote vote = new Vote();
        vote.setId("vote-id");
        vote.setCourseId("course-id");
        vote.setTitle("Course poll");
        vote.setStatus("OPEN");
        when(voteMapper.selectById("vote-id")).thenReturn(vote);
        when(voteMapper.updateById(any(Vote.class))).thenReturn(1);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("admin-id");

            SaResult result = administrationService.closeActivity(
                    "VOTE", "vote-id", new Reason("Scheduled maintenance"));

            assertEquals(200, result.getCode());
        }

        ArgumentCaptor<Vote> voteCaptor = ArgumentCaptor.forClass(Vote.class);
        verify(voteMapper).updateById(voteCaptor.capture());
        assertEquals("CLOSED", voteCaptor.getValue().getStatus());
        assertEquals("Scheduled maintenance", voteCaptor.getValue().getCloseReason());
        verify(eventPublisher).publishEvent(any(CourseNotificationEvent.class));
        verify(auditMapper).insert(any(AuditLog.class));
    }

    @Test
    void restoreLocksWritesBeforeSchedulingAndReleasesWhenQueueRejects() {
        Backup backup = new Backup();
        backup.setId("backup-id");
        backup.setStatus("SUCCEEDED");
        backup.setStorageKey("backup-id.zip");
        when(backupMapper.selectOne(any(QueryWrapper.class))).thenReturn(backup);
        when(operationMapper.insert(any(SystemOperation.class))).thenReturn(1);
        when(maintenanceGuard.beginMaintenance(any())).thenReturn(true);
        doThrow(new TaskRejectedException("queue full")).when(backupJobService)
                .restoreBackup(any(), any(), any());

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("admin-id");

            SaResult result = administrationService.restore("backup-id",
                    new RestoreRequest("RESTORE backup-id"));

            assertNotEquals(200, result.getCode());
        }

        var order = org.mockito.Mockito.inOrder(maintenanceGuard, backupJobService);
        order.verify(maintenanceGuard).beginMaintenance(any());
        order.verify(backupJobService).restoreBackup(eq("backup-id"), eq("backup-id.zip"), any());
        verify(maintenanceGuard).endMaintenance(any());
    }

    @Test
    void refusesSecondRestoreWhileMaintenanceLockIsHeld() {
        Backup backup = new Backup();
        backup.setId("backup-id");
        backup.setStatus("SUCCEEDED");
        backup.setStorageKey("backup-id.zip");
        when(backupMapper.selectOne(any(QueryWrapper.class))).thenReturn(backup);
        when(operationMapper.insert(any(SystemOperation.class))).thenReturn(1);
        when(maintenanceGuard.beginMaintenance(any())).thenReturn(false);

        try (MockedStatic<StpUtil> stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);

            SaResult result = administrationService.restore("backup-id",
                    new RestoreRequest("RESTORE backup-id"));

            assertNotEquals(200, result.getCode());
        }

        verify(backupJobService, never()).restoreBackup(any(), any(), any());
        verify(maintenanceGuard, never()).endMaintenance(any());
    }
}
