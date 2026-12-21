package com.tshh.classCore.material.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.material.entity.Material;
import com.tshh.classCore.material.entity.MaterialDownload;
import com.tshh.classCore.material.mapper.MaterialDownloadMapper;
import com.tshh.classCore.material.mapper.MaterialMapper;
import com.tshh.classCore.material.mapper.MaterialSystemSettingMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MaterialServiceImplTest {
    private final MaterialMapper materialMapper = mock(MaterialMapper.class);
    private final MaterialDownloadMapper downloadMapper = mock(MaterialDownloadMapper.class);
    private final CourseMapper courseMapper = mock(CourseMapper.class);
    private final CourseMemberMapper memberMapper = mock(CourseMemberMapper.class);
    private final MaterialSystemSettingMapper settingMapper = mock(MaterialSystemSettingMapper.class);
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final LocalMaterialStorageService storage = mock(LocalMaterialStorageService.class);

    private MaterialServiceImpl materialService;

    @BeforeEach
    void setUp() {
        materialService = new MaterialServiceImpl(materialMapper, downloadMapper, courseMapper, memberMapper,
                settingMapper, new ObjectMapper(), jdbcTemplate, storage);
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void deleteRemovesDownloadReferencesAndDefersFileRemovalUntilCommit() throws Exception {
        Material material = new Material();
        material.setId("material-id");
        material.setCourseId("course-id");
        material.setStorageKey("stored-file-key");
        when(materialMapper.selectById("material-id")).thenReturn(material);
        when(courseMapper.selectById("course-id")).thenReturn(new Course());
        when(materialMapper.deleteById("material-id")).thenReturn(1);
        when(downloadMapper.delete(any(QueryWrapper.class))).thenReturn(1);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);

            SaResult result = materialService.delete("material-id");

            assertEquals(200, result.getCode());
        }

        var ordered = inOrder(downloadMapper, materialMapper);
        ordered.verify(downloadMapper).delete(any(QueryWrapper.class));
        ordered.verify(materialMapper).deleteById("material-id");
        verify(storage, never()).deleteIfExists(any());

        List<TransactionSynchronization> synchronizations =
                TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);

        verify(storage).deleteIfExists("stored-file-key");
    }

    @Test
    void uploadAcceptsLegacyAllMembersVisibilityAndStoresAsAll() {
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        MockMultipartFile file = new MockMultipartFile(
                "file", "lesson.pdf", "application/pdf", "content".getBytes());
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(storage.store(file)).thenReturn("12345678-1234-1234-1234-123456789012");
        when(materialMapper.insert(any(Material.class))).thenReturn(1);

        SaResult result;
        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            result = materialService.upload(
                    "course-id", file, "课程讲义", "ALL_MEMBERS", true);
        }

        assertEquals(200, result.getCode());
        ArgumentCaptor<Material> material = ArgumentCaptor.forClass(Material.class);
        verify(materialMapper).insert(material.capture());
        assertEquals("ALL", material.getValue().getVisibility());
    }

    @Test
    void updateAcceptsLegacyAllMembersVisibilityAndStoresAsAll() {
        Material material = new Material();
        material.setId("material-id");
        material.setCourseId("course-id");
        Course course = new Course();
        course.setId("course-id");
        course.setTeacherId("teacher-id");
        when(materialMapper.selectById("material-id")).thenReturn(material);
        when(courseMapper.selectById("course-id")).thenReturn(course);
        when(materialMapper.updateById(material)).thenReturn(1);
        Material request = new Material();
        request.setName("更新后的讲义");
        request.setVisibility("ALL_MEMBERS");
        request.setDownloadable(true);

        SaResult result;
        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(false);
            stpUtil.when(() -> StpUtil.hasRole("teacher")).thenReturn(true);
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-id");

            result = materialService.update("material-id", request);
        }

        assertEquals(200, result.getCode());
        assertEquals("ALL", material.getVisibility());
    }

    @Test
    void nonDownloadablePdfCanBePreviewedInlineWithoutCreatingDownloadRecord() {
        Material material = new Material();
        material.setId("material-id");
        material.setCourseId("course-id");
        material.setStorageKey("12345678-1234-1234-1234-123456789012");
        material.setName("讲义.pdf");
        material.setSize(10L);
        material.setContentType("application/pdf");
        material.setVisibility("ALL");
        material.setDownloadable(false);
        when(materialMapper.selectById("material-id")).thenReturn(material);
        when(courseMapper.selectById("course-id")).thenReturn(new Course());
        when(storage.resource(material.getStorageKey())).thenReturn(new ByteArrayResource(new byte[]{1, 2, 3}));

        var response = withAdmin(() -> materialService.preview("material-id"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("inline", response.getHeaders().getContentDisposition().getType());
        assertEquals("application/pdf", response.getHeaders().getContentType().toString());
        assertEquals("nosniff", response.getHeaders().getFirst("X-Content-Type-Options"));
        verify(downloadMapper, never()).insert(any(MaterialDownload.class));
    }

    @Test
    void activeContentTypesAreNotEligibleForInlinePreview() {
        Material material = new Material();
        material.setId("material-id");
        material.setCourseId("course-id");
        material.setStorageKey("12345678-1234-1234-1234-123456789012");
        material.setContentType("text/html");
        material.setVisibility("ALL");
        when(materialMapper.selectById("material-id")).thenReturn(material);
        when(courseMapper.selectById("course-id")).thenReturn(new Course());

        var response = withAdmin(() -> materialService.preview("material-id"));

        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
        verify(storage, never()).resource(any());
        verify(downloadMapper, never()).insert(any(MaterialDownload.class));
    }

    private <T> T withAdmin(java.util.function.Supplier<T> action) {
        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(() -> StpUtil.hasRole("admin")).thenReturn(true);
            return action.get();
        }
    }
}
