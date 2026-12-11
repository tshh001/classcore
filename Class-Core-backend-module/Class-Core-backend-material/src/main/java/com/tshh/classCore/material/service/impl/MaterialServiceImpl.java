package com.tshh.classCore.material.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.tshh.classCore.common.result.ResponseCodes;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.material.entity.Material;
import com.tshh.classCore.material.entity.MaterialDownload;
import com.tshh.classCore.material.entity.MaterialSystemSetting;
import com.tshh.classCore.material.entity.dto.MaterialDtos.*;
import com.tshh.classCore.material.mapper.MaterialDownloadMapper;
import com.tshh.classCore.material.mapper.MaterialMapper;
import com.tshh.classCore.material.mapper.MaterialSystemSettingMapper;
import com.tshh.classCore.material.service.MaterialService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.scheduling.annotation.Scheduled;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.ArrayList;

@Service
@Slf4j
public class MaterialServiceImpl implements MaterialService {
    private static final String ACTIVE_MEMBER = "ACTIVE";
    private static final String ALL_MEMBERS = "ALL";
    private static final String TEACHER_ONLY = "TEACHER";
    private static final String STORAGE_POLICY_KEY = "storage.policy";
    private static final long DEFAULT_MAX_FILE_SIZE = 100L * 1024 * 1024;

    private final MaterialMapper materialMapper;
    private final MaterialDownloadMapper downloadMapper;
    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;
    private final MaterialSystemSettingMapper settingMapper;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    private final Path storageRoot;

    public MaterialServiceImpl(MaterialMapper materialMapper, MaterialDownloadMapper downloadMapper,
                               CourseMapper courseMapper, CourseMemberMapper memberMapper,
                               MaterialSystemSettingMapper settingMapper, ObjectMapper objectMapper,
                               JdbcTemplate jdbcTemplate,
                               @Value("${classcore.material.storage-dir:./data/materials}") String storageDirectory) {
        this.materialMapper = materialMapper;
        this.downloadMapper = downloadMapper;
        this.courseMapper = courseMapper;
        this.memberMapper = memberMapper;
        this.settingMapper = settingMapper;
        this.objectMapper = objectMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.storageRoot = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    @Override
    public SaResult materials(String courseId, Long pageNum, Long pageSize) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "课程不存在");
        }
        if (!canAccess(course)) {
            return forbidden();
        }
        if (!validPage(pageNum, pageSize)) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "分页参数无效");
        }
        QueryWrapper<Material> query = new QueryWrapper<Material>().eq("course_id", courseId)
                .orderByDesc("created_at", "id");
        if (!canManage(course)) {
            query.eq("visibility", ALL_MEMBERS);
        }
        IPage<Material> result = materialMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<com.tshh.classCore.material.entity.dto.MaterialDtos.Material> data = result.getRecords()
                .stream().map(this::toDto).toList();
        PageEntity<com.tshh.classCore.material.entity.dto.MaterialDtos.Material> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(result.getTotal());
        page.setData(data);
        return SaResult.data(page);
    }

    @Override
    @Transactional
    public SaResult upload(String courseId, MultipartFile file, String name, String visibility, Boolean downloadable) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        String error = validateFile(file);
        if (error != null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, error);
        }
        String normalizedName = name == null ? "" : name.trim();
        String normalizedVisibility = visibility == null ? "" : visibility.trim().toUpperCase();
        if (normalizedName.isBlank() || normalizedName.length() > 255) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "资料名称不能为空且不能超过 255 个字符");
        }
        if (!List.of(ALL_MEMBERS, TEACHER_ONLY).contains(normalizedVisibility) || downloadable == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "资料可见范围或下载设置无效");
        }
        String key = UUID.randomUUID().toString();
        Path target = resolveStoragePath(key);
        try {
            Files.createDirectories(storageRoot);
            file.transferTo(target);
        } catch (IOException exception) {
            throw new IllegalStateException("无法保存课程资料文件", exception);
        }
        Material material = new Material();
        material.setId(UUID.randomUUID().toString());
        material.setCourseId(courseId);
        material.setName(normalizedName);
        material.setStorageKey(key);
        material.setSize(file.getSize());
        material.setContentType(file.getContentType());
        material.setVisibility(normalizedVisibility);
        material.setDownloadable(downloadable);
        material.setCreatedAt(LocalDateTime.now());
        try {
            if (materialMapper.insert(material) != 1) {
                throw new IllegalStateException("Failed to create material record");
            }
        } catch (RuntimeException exception) {
            deleteStoredFile(target);
            throw exception;
        }
        return SaResult.data(toDto(material));
    }

    @Override
    public SaResult update(String materialId, MaterialUpdate request) {
        Material material = materialMapper.selectById(materialId);
        if (material == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "资料不存在");
        }
        if (!canManage(courseMapper.selectById(material.getCourseId()))) {
            return forbidden();
        }
        if (request == null || request.name() == null || request.name().isBlank()
                || request.name().trim().length() > 255
                || request.visibility() == null
                || !List.of(ALL_MEMBERS, TEACHER_ONLY).contains(request.visibility().trim().toUpperCase())
                || request.downloadable() == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "资料名称、可见范围或下载设置无效");
        }
        material.setName(request.name().trim());
        material.setVisibility(request.visibility().trim().toUpperCase());
        material.setDownloadable(request.downloadable());
        return materialMapper.updateById(material) == 1
                ? SaResult.data(toDto(material)) : ResponseCodes.error(ResponseCodes.Module.MATERIAL, "更新资料失败");
    }

    @Override
    public SaResult replace(String materialId, MultipartFile file) {
        Material material = materialMapper.selectById(materialId);
        if (material == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "资料不存在");
        }
        if (!canManage(courseMapper.selectById(material.getCourseId()))) {
            return forbidden();
        }
        String error = validateFile(file);
        if (error != null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, error);
        }
        String newKey = UUID.randomUUID().toString();
        Path newPath = resolveStoragePath(newKey);
        try {
            Files.createDirectories(storageRoot);
            file.transferTo(newPath);
        } catch (IOException exception) {
            throw new IllegalStateException("无法保存替换后的资料文件", exception);
        }
        String oldKey = material.getStorageKey();
        material.setStorageKey(newKey);
        material.setSize(file.getSize());
        material.setContentType(file.getContentType());
        try {
            if (materialMapper.updateById(material) != 1) {
                throw new IllegalStateException("Failed to update material record");
            }
        } catch (RuntimeException exception) {
            deleteStoredFile(newPath);
            throw exception;
        }
        deleteStoredFile(resolveStoragePath(oldKey));
        return SaResult.data(toDto(material));
    }

    @Override
    public SaResult delete(String materialId) {
        Material material = materialMapper.selectById(materialId);
        if (material == null) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "资料不存在");
        }
        if (!canManage(courseMapper.selectById(material.getCourseId()))) {
            return forbidden();
        }
        if (materialMapper.deleteById(materialId) != 1) {
            return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "删除资料失败");
        }
        deleteStoredFile(resolveStoragePath(material.getStorageKey()));
        return SaResult.ok();
    }

    @Override
    @Transactional
    public ResponseEntity<Resource> download(String materialId) {
        Material material = materialMapper.selectById(materialId);
        if (material == null) {
            return ResponseEntity.notFound().build();
        }
        Course course = courseMapper.selectById(material.getCourseId());
        if (!canAccess(course) || (!canManage(course) && !ALL_MEMBERS.equals(material.getVisibility()))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if (!Boolean.TRUE.equals(material.getDownloadable())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Path path = resolveStoragePath(material.getStorageKey());
        if (!Files.isRegularFile(path)) {
            return ResponseEntity.notFound().build();
        }
        MaterialDownload download = new MaterialDownload();
        download.setId(UUID.randomUUID().toString());
        download.setMaterialId(materialId);
        download.setUserId(StpUtil.getLoginIdAsString());
        download.setCreatedAt(LocalDateTime.now());
        if (downloadMapper.insert(download) != 1) {
            throw new IllegalStateException("Failed to record material download");
        }
        Resource resource = new FileSystemResource(path);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(material.getSize())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(material.getName()).build().toString())
                .body(resource);
    }

    private com.tshh.classCore.material.entity.dto.MaterialDtos.Material toDto(Material material) {
        return new com.tshh.classCore.material.entity.dto.MaterialDtos.Material(
                material.getId(),
                material.getCourseId(),
                material.getName(),
                material.getSize(),
                material.getContentType(),
                material.getVisibility(),
                material.getDownloadable(),
                material.getCreatedAt()
        );
    }

    private String validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "请上传非空文件";
        }
        StoragePolicy policy = storagePolicy();
        if (file.getSize() > policy.maxFileBytes()) {
            return "文件大小不能超过 " + policy.maxFileBytes() + " 字节";
        }
        if (!policy.allowedExtensions().isEmpty()) {
            String filename = file.getOriginalFilename();
            int dot = filename == null ? -1 : filename.lastIndexOf('.');
            String extension = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
            if (!policy.allowedExtensions().contains(extension)) {
                return "文件扩展名不在允许范围内";
            }
        }
        return null;
    }

    private StoragePolicy storagePolicy() {
        MaterialSystemSetting setting = settingMapper.selectById(STORAGE_POLICY_KEY);
        if (setting == null || setting.getSettingValue() == null) {
            return new StoragePolicy(DEFAULT_MAX_FILE_SIZE, List.of(), null);
        }
        try {
            JsonNode root = objectMapper.readTree(setting.getSettingValue());
            JsonNode maxFileBytes = root.get("maxFileBytes");
            if (maxFileBytes == null || !maxFileBytes.canConvertToLong()
                    || maxFileBytes.longValue() < 1 || maxFileBytes.longValue() > 1024L * 1024 * 1024) {
                throw new IllegalStateException("Invalid stored material size policy");
            }
            JsonNode extensions = root.get("allowedExtensions");
            if (extensions == null || !extensions.isArray()) {
                throw new IllegalStateException("Invalid stored material extension policy");
            }
            List<String> allowedExtensions = new java.util.ArrayList<>();
            for (JsonNode extension : extensions) {
                if (!extension.isTextual() || !extension.textValue().matches("[A-Za-z0-9]{1,10}")) {
                    throw new IllegalStateException("Invalid stored material extension policy");
                }
                allowedExtensions.add(extension.textValue().toLowerCase(Locale.ROOT));
            }
            JsonNode retentionDays = root.get("retentionDays");
            Integer retention = null;
            if (retentionDays != null && !retentionDays.isNull()) {
                if (!retentionDays.canConvertToInt() || retentionDays.intValue() < 1
                        || retentionDays.intValue() > 3650) {
                    throw new IllegalStateException("Invalid stored material retention policy");
                }
                retention = retentionDays.intValue();
            }
            return new StoragePolicy(maxFileBytes.longValue(), List.copyOf(allowedExtensions), retention);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to read stored material policy", exception);
        }
    }

    private record StoragePolicy(long maxFileBytes, List<String> allowedExtensions, Integer retentionDays) {
    }

    @Scheduled(fixedDelayString = "${classcore.material.cleanup-delay-ms:3600000}",
            initialDelayString = "${classcore.material.cleanup-initial-delay-ms:60000}")
    @Transactional
    public void cleanupExpiredMaterials() {
        jdbcTemplate.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) connection -> {
            try (var statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
                statement.setString(1, "classcore:material:cleanup");
                try (var result = statement.executeQuery()) {
                    if (!result.next() || result.getInt(1) != 1) {
                        return null;
                    }
                }
            }
            try {
                cleanupExpiredMaterialsBatch();
            } finally {
                try (var statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                    statement.setString(1, "classcore:material:cleanup");
                    statement.execute();
                }
            }
            return null;
        });
    }

    private void cleanupExpiredMaterialsBatch() {
        Integer retentionDays = storagePolicy().retentionDays();
        if (retentionDays == null) {
            return;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        List<Material> expired = materialMapper.selectList(new QueryWrapper<Material>()
                .lt("created_at", cutoff).orderByAsc("created_at", "id").last("LIMIT 100"));
        if (expired.isEmpty()) {
            return;
        }
        List<Path> paths = new ArrayList<>();
        for (Material material : expired) {
            downloadMapper.delete(new QueryWrapper<MaterialDownload>().eq("material_id", material.getId()));
            if (materialMapper.deleteById(material.getId()) == 1) {
                paths.add(resolveStoragePath(material.getStorageKey()));
            }
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                int removed = 0;
                for (Path path : paths) {
                    try {
                        if (Files.deleteIfExists(path)) {
                            removed++;
                        }
                    } catch (IOException exception) {
                        log.error("Failed to remove expired material file: path={}", path, exception);
                    }
                }
                log.info("Expired material cleanup completed: records={}, filesRemoved={}",
                        paths.size(), removed);
            }
        });
    }

    private Path resolveStoragePath(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}")) {
            throw new IllegalStateException("Invalid material storage key");
        }
        Path path = storageRoot.resolve(key).normalize();
        if (!path.startsWith(storageRoot)) {
            throw new IllegalStateException("Material storage key escapes storage root");
        }
        return path;
    }

    private void deleteStoredFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to remove stored material file", exception);
        }
    }

    private boolean canAccess(Course course) {
        return course != null && (canManage(course) || memberMapper.selectCount(new QueryWrapper<CourseMember>()
                .eq("course_id", course.getId())
                .eq("user_id", StpUtil.getLoginIdAsString())
                .eq("status", ACTIVE_MEMBER)) > 0);
    }

    private boolean canManage(Course course) {
        return course != null && (StpUtil.hasRole("admin")
                || StpUtil.getLoginIdAsString().equals(course.getTeacherId()));
    }

    private boolean validPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0 && pageSize != null && pageSize >= 5 && pageSize <= 100
                && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private SaResult forbidden() {
        return ResponseCodes.error(ResponseCodes.Module.MATERIAL, "无权执行此操作");
    }
}
