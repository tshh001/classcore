package com.tshh.classCore.administration.service.impl;

import com.tshh.classCore.administration.result.AdministrationResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.classCore.administration.entity.AuditLog;
import com.tshh.classCore.administration.entity.Backup;
import com.tshh.classCore.administration.entity.SystemOperation;
import com.tshh.classCore.administration.entity.SystemSetting;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.*;
import com.tshh.classCore.administration.mapper.AuditLogMapper;
import com.tshh.classCore.administration.mapper.BackupMapper;
import com.tshh.classCore.administration.mapper.SystemOperationMapper;
import com.tshh.classCore.administration.mapper.SystemSettingMapper;
import com.tshh.classCore.administration.service.AdministrationService;
import com.tshh.classCore.assessment.entity.Question;
import com.tshh.classCore.assessment.entity.QuestionKnowledgePoint;
import com.tshh.classCore.assessment.entity.QuestionOption;
import com.tshh.classCore.assessment.entity.Quiz;
import com.tshh.classCore.assessment.entity.QuizAttempt;
import com.tshh.classCore.assessment.entity.PaperQuestion;
import com.tshh.classCore.assessment.entity.QuizQuestion;
import com.tshh.classCore.assessment.mapper.PaperQuestionMapper;
import com.tshh.classCore.assessment.mapper.QuestionKnowledgePointMapper;
import com.tshh.classCore.assessment.mapper.QuestionMapper;
import com.tshh.classCore.assessment.mapper.QuestionOptionMapper;
import com.tshh.classCore.assessment.mapper.QuizMapper;
import com.tshh.classCore.assessment.mapper.QuizAttemptMapper;
import com.tshh.classCore.assessment.mapper.QuizQuestionMapper;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.common.event.CourseNotificationEvent;
import com.tshh.classCore.common.event.UserNotificationEvent;
import com.tshh.classCore.common.maintenance.RestoreMaintenanceGuard;
import com.tshh.classCore.course.entity.CatalogItem;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.DepartmentDictionary;
import com.tshh.classCore.course.entity.MajorClassDictionary;
import com.tshh.classCore.course.entity.MajorDictionary;
import com.tshh.classCore.course.mapper.CatalogItemMapper;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.DepartmentDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorClassDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorDictionaryMapper;
import com.tshh.classCore.discussion.entity.ContentReport;
import com.tshh.classCore.discussion.entity.Discussion;
import com.tshh.classCore.discussion.entity.DiscussionPost;
import com.tshh.classCore.discussion.entity.DiscussionPostLike;
import com.tshh.classCore.discussion.mapper.ContentReportMapper;
import com.tshh.classCore.discussion.mapper.DiscussionMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostLikeMapper;
import com.tshh.classCore.discussion.mapper.DiscussionPostMapper;
import com.tshh.classCore.notification.entity.Announcement;
import com.tshh.classCore.notification.entity.Feedback;
import com.tshh.classCore.notification.mapper.AnnouncementMapper;
import com.tshh.classCore.notification.mapper.FeedbackMapper;
import com.tshh.classCore.vote.entity.Vote;
import com.tshh.classCore.vote.mapper.VoteMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdministrationServiceImpl implements AdministrationService {
    private static final String SETTINGS_STORAGE_POLICY = "storage.policy";
    private static final String SETTINGS_BACKUP_POLICY = "backup.policy";
    private static final String SETTINGS_BACKUP_LAST_EVALUATION = "backup.scheduler.last-evaluation-at";
    private static final String SETTINGS_GENERAL = "general";
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final CatalogItemMapper catalogMapper;
    private final DepartmentDictionaryMapper departmentMapper;
    private final MajorClassDictionaryMapper majorClassMapper;
    private final MajorDictionaryMapper majorMapper;
    private final CourseMapper courseMapper;
    private final QuestionMapper questionMapper;
    private final QuestionOptionMapper questionOptionMapper;
    private final QuestionKnowledgePointMapper questionKnowledgePointMapper;
    private final PaperQuestionMapper paperQuestionMapper;
    private final QuizQuestionMapper quizQuestionMapper;
    private final QuizMapper quizMapper;
    private final QuizAttemptMapper quizAttemptMapper;
    private final DiscussionMapper discussionMapper;
    private final DiscussionPostMapper postMapper;
    private final DiscussionPostLikeMapper likeMapper;
    private final VoteMapper voteMapper;
    private final AnnouncementMapper announcementMapper;
    private final FeedbackMapper feedbackMapper;
    private final ContentReportMapper reportMapper;
    private final SystemSettingMapper settingMapper;
    private final BackupMapper backupMapper;
    private final SystemOperationMapper operationMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogMapper auditMapper;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final BackupJobService backupJobService;
    private final RestoreMaintenanceGuard maintenanceGuard;

    @Override
    public SaResult users(Long pageNum, Long pageSize, String account, String name, String role, Integer status) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        QueryWrapper<SysUser> query = new QueryWrapper<SysUser>().orderByDesc("created_at", "id");
        if (!blank(account)) query.like("account", account.trim());
        if (!blank(name)) query.like("name", name.trim());
        if (status != null) {
            if (!List.of(0, 1).contains(status)) return AdministrationResponseCodes.error("用户状态无效");
            query.eq("status", status);
        }
        if (!blank(role)) {
            SysRole roleEntity = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", role.trim()));
            if (roleEntity == null) return SaResult.data(toPage(pageNum, pageSize, 0, List.of()));
            List<String> userIds = userRoleMapper.selectList(new QueryWrapper<SysUserRole>()
                    .eq("role_id", roleEntity.getId())).stream().map(SysUserRole::getUserId).toList();
            if (userIds.isEmpty()) return SaResult.data(toPage(pageNum, pageSize, 0, List.of()));
            query.in("id", userIds);
        }
        IPage<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<String> userIds = page.getRecords().stream().map(SysUser::getId).toList();
        Map<String, List<String>> roles = rolesByUser(userIds);
        List<User> data = page.getRecords().stream().map(user -> toUser(user, roles.getOrDefault(user.getId(), List.of())))
                .toList();
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(), data));
    }

    @Override
    @Transactional
    public SaResult createUser(UserCreate request) {
        if (!isAdmin()) return forbidden();
        String error = validateNewUser(request);
        if (error != null) return AdministrationResponseCodes.error(error);
        List<String> requestedRoles = request.roles() == null || request.roles().isEmpty()
                ? List.of("student")
                : request.roles();
        List<SysRole> roles = resolveRoles(requestedRoles);
        if (roles == null) return AdministrationResponseCodes.error("指定的角色不存在");
        String account = request.account().trim();
        if (userMapper.selectCount(new QueryWrapper<SysUser>().eq("account", account)) > 0) {
            return AdministrationResponseCodes.error("账号已存在");
        }
        SysUser user = new SysUser();
        user.setId(UUID.randomUUID().toString());
        user.setAccount(account);
        user.setPasswordHash(passwordEncoder.encode(request.initialPassword()));
        user.setName(request.name().trim());
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        try {
            userMapper.insert(user);
            for (SysRole role : roles) {
                SysUserRole link = new SysUserRole();
                link.setUserId(user.getId());
                link.setRoleId(role.getId());
                userRoleMapper.insert(link);
            }
        } catch (DuplicateKeyException exception) {
            return AdministrationResponseCodes.error("账号已存在或角色重复");
        }
        audit("USER_CREATE", "USER", user.getId());
        return SaResult.data(new Id(user.getId()));
    }

    @Override
    public SaResult updateUser(String userId, SysUser request) {
        if (!isAdmin()) return forbidden();
        SysUser user = userMapper.selectById(userId);
        if (user == null) return AdministrationResponseCodes.error("用户不存在");
        if (request == null || blank(request.getName()) || request.getName().trim().length() > 100
                || tooLong(request.getDepartment(), 100) || tooLong(request.getTitle(), 100)
                || tooLong(request.getClassName(), 100) || tooLong(request.getContact(), 255)) {
            return AdministrationResponseCodes.error("用户资料无效或超出字段长度限制");
        }
        user.setName(request.getName().trim());
        user.setDepartment(blankToNull(request.getDepartment()));
        user.setTitle(blankToNull(request.getTitle()));
        user.setClassName(blankToNull(request.getClassName()));
        user.setContact(blankToNull(request.getContact()));
        String catalogError = applyUserCatalog(user, request);
        if (catalogError != null) return AdministrationResponseCodes.error(catalogError);
        user.setUpdatedAt(LocalDateTime.now());
        if (userMapper.updateById(user) != 1) return AdministrationResponseCodes.error("更新用户资料失败");
        audit("USER_UPDATE", "USER", userId);
        return SaResult.ok();
    }

    private String applyUserCatalog(SysUser user, SysUser request) {
        if (request.getDepartmentId() == null && request.getMajorId() == null && request.getClassId() == null) {
            return null;
        }
        String departmentId = blankToNull(request.getDepartmentId());
        String majorId = blankToNull(request.getMajorId());
        String classId = blankToNull(request.getClassId());
        DepartmentDictionary department = departmentId == null ? null : departmentMapper.selectById(departmentId);
        if (departmentId != null && (department == null || !Objects.equals(department.getStatus(), 1))) {
            return "所属学院无效或已停用";
        }
        MajorDictionary major = majorId == null ? null : majorMapper.selectById(majorId);
        if (majorId != null && (departmentId == null || major == null
                || !Objects.equals(major.getStatus(), 1)
                || !departmentId.equals(major.getDepartmentId()))) {
            return "专业与所属学院不匹配或已停用";
        }
        MajorClassDictionary majorClass = classId == null ? null : majorClassMapper.selectById(classId);
        if (classId != null && (majorId == null || majorClass == null
                || !Objects.equals(majorClass.getStatus(), 1)
                || !majorId.equals(majorClass.getMajorId()))) {
            return "班级与所属专业不匹配或已停用";
        }
        user.setDepartmentId(departmentId);
        user.setMajorId(majorId);
        user.setClassId(classId);
        user.setClassNumber(majorClass == null ? null : majorClass.getClassNumber());
        user.setDepartment(department == null ? null : department.getName());
        user.setClassName(major == null ? null : major.getName()
                + (majorClass == null ? "" : " " + majorClass.getClassNumber() + "班"));
        return null;
    }

    @Override
    public SaResult updateUserStatus(String userId, SysUser request) {
        if (!isAdmin()) return forbidden();
        if (request == null || request.getStatus() == null || !List.of(0, 1).contains(request.getStatus())) {
            return AdministrationResponseCodes.error("用户状态只能为 0 或 1");
        }
        if (userId.equals(StpUtil.getLoginIdAsString()) && request.getStatus() == 0) {
            return AdministrationResponseCodes.error("不能停用当前管理员账号");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) return AdministrationResponseCodes.error("用户不存在");
        if (request.getStatus() == 0
                && courseMapper.selectCount(new QueryWrapper<Course>()
                .eq("teacher_id", userId).ne("status", "ARCHIVED")) > 0) {
            return AdministrationResponseCodes.error("请先归档该教师负责的非归档课程，再停用账号");
        }
        user.setStatus(request.getStatus());
        user.setUpdatedAt(LocalDateTime.now());
        if (userMapper.updateById(user) != 1) return AdministrationResponseCodes.error("更新用户状态失败");
        if (request.getStatus() == 0) StpUtil.kickout(userId);
        audit("USER_STATUS", "USER", userId);
        return SaResult.ok();
    }

    @Override
    public SaResult resetPassword(String userId, PasswordReset request) {
        if (!isAdmin()) return forbidden();
        if (request == null || request.newPassword() == null || request.newPassword().length() < 8
                || request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            return AdministrationResponseCodes.error("密码至少 8 个字符且不能超过 72 字节");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) return AdministrationResponseCodes.error("用户不存在");
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(LocalDateTime.now());
        if (userMapper.updateById(user) != 1) return AdministrationResponseCodes.error("重置密码失败");
        StpUtil.kickout(userId);
        audit("USER_PASSWORD_RESET", "USER", userId);
        return SaResult.ok();
    }

    @Override
    public SaResult catalog(String kind, String departmentId) {
        String normalized = normalizeKind(kind);
        if (normalized == null) return AdministrationResponseCodes.error("字典类别无效");
        if ("DEPARTMENT".equals(normalized)) {
            QueryWrapper<DepartmentDictionary> query = new QueryWrapper<DepartmentDictionary>()
                    .orderByAsc("sort_order", "name");
            if (!isAdmin()) query.eq("status", 1);
            return SaResult.data(departmentMapper.selectList(query).stream()
                    .map(this::toDepartmentCatalog).toList());
        }
        if ("MAJOR".equals(normalized)) {
            QueryWrapper<MajorDictionary> query = new QueryWrapper<MajorDictionary>()
                    .orderByAsc("sort_order", "name");
            if (departmentId != null && !departmentId.isBlank()) {
                query.eq("department_id", departmentId.trim());
            }
            if (!isAdmin()) {
                List<String> enabledDepartmentIds = departmentMapper.selectList(
                                new QueryWrapper<DepartmentDictionary>().select("id").eq("status", 1))
                        .stream().map(DepartmentDictionary::getId).toList();
                if (enabledDepartmentIds.isEmpty()) return SaResult.data(List.of());
                query.eq("status", 1).in("department_id", enabledDepartmentIds);
            }
            return SaResult.data(toMajorCatalogs(majorMapper.selectList(query)));
        }
        QueryWrapper<CatalogItem> query = new QueryWrapper<CatalogItem>().eq("kind", normalized)
                .orderByAsc("sort_order", "name");
        if (!isAdmin()) query.eq("status", 1);
        List<CatalogItem> items = catalogMapper.selectList(query);
        return SaResult.data(items.stream().map(this::toCatalog).toList());
    }

    @Override
    public SaResult majorClasses(String majorId) {
        boolean administrator = isAdmin();
        if (blank(majorId) && !administrator) return SaResult.data(List.of());
        QueryWrapper<MajorClassDictionary> query = new QueryWrapper<MajorClassDictionary>()
                .orderByAsc("major_id", "sort_order", "class_number");
        if (!blank(majorId)) {
            query.eq("major_id", majorId.trim());
            if (!administrator) {
                MajorDictionary major = majorMapper.selectById(majorId.trim());
                if (major == null || !Integer.valueOf(1).equals(major.getStatus())
                        || !validMajorDepartment(major.getDepartmentId())) {
                    return SaResult.data(List.of());
                }
            }
        }
        if (!administrator) query.eq("status", 1);
        List<MajorClassDictionary> items = majorClassMapper.selectList(query);
        List<String> majorIds = items.stream().map(MajorClassDictionary::getMajorId).distinct().toList();
        Map<String, String> majorNames = majorIds.isEmpty() ? Map.of()
                : majorMapper.selectBatchIds(majorIds).stream().collect(
                java.util.stream.Collectors.toMap(MajorDictionary::getId, MajorDictionary::getName));
        return SaResult.data(items.stream().map(item -> new MajorClassItem(
                item.getId(), item.getMajorId(), majorNames.get(item.getMajorId()),
                item.getClassNumber(), item.getStatus(), item.getSortOrder())).toList());
    }

    @Override
    @Transactional
    public SaResult createMajorClass(MajorClassRequest request) {
        if (!isAdmin()) return forbidden();
        if (!validMajorClass(request)) return AdministrationResponseCodes.error("专业或班级序号无效");
        MajorClassDictionary item = new MajorClassDictionary();
        item.setId(UUID.randomUUID().toString());
        item.setMajorId(request.majorId().trim());
        item.setClassNumber(request.classNumber().trim());
        item.setStatus(request.status() == null ? 1 : request.status());
        item.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        try {
            majorClassMapper.insert(item);
        } catch (DuplicateKeyException exception) {
            return AdministrationResponseCodes.error("该专业下已存在此班级序号");
        }
        audit("MAJOR_CLASS_CREATE", "MAJOR_CLASS", item.getId());
        return SaResult.data(toMajorClassItem(item));
    }

    @Override
    @Transactional
    public SaResult updateMajorClass(String classId, MajorClassRequest request) {
        if (!isAdmin()) return forbidden();
        if (!validMajorClass(request)) return AdministrationResponseCodes.error("专业或班级序号无效");
        MajorClassDictionary item = majorClassMapper.selectById(classId);
        if (item == null) return AdministrationResponseCodes.error("专业班级不存在");
        String majorId = request.majorId().trim();
        if (!Objects.equals(item.getMajorId(), majorId)
                && userMapper.selectCount(new QueryWrapper<SysUser>().eq("class_id", classId)) > 0) {
            return AdministrationResponseCodes.error("已有学生属于此班级，不能更改其所属专业");
        }
        MajorDictionary major = majorMapper.selectById(majorId);
        String classNumber = request.classNumber().trim();
        boolean classNumberChanged = !Objects.equals(item.getClassNumber(), classNumber);
        item.setMajorId(majorId);
        item.setClassNumber(classNumber);
        if (request.status() != null) item.setStatus(request.status());
        if (request.sortOrder() != null) item.setSortOrder(request.sortOrder());
        try {
            majorClassMapper.updateById(item);
        } catch (DuplicateKeyException exception) {
            return AdministrationResponseCodes.error("该专业下已存在此班级序号");
        }
        if (classNumberChanged) {
            userMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<SysUser>()
                    .eq("class_id", classId)
                    .set("class_number", classNumber)
                    .set("class_name", major.getName() + " " + classNumber + "班")
                    .set("updated_at", LocalDateTime.now()));
        }
        audit("MAJOR_CLASS_UPDATE", "MAJOR_CLASS", classId);
        return SaResult.data(toMajorClassItem(item));
    }

    @Override
    @Transactional
    public SaResult createCatalogItem(String kind, CatalogItem request) {
        if (!isAdmin()) return forbidden();
        String normalizedKind = normalizeKind(kind);
        if (normalizedKind == null || !validCatalog(normalizedKind, request)) {
            return AdministrationResponseCodes.error("字典类别或条目无效");
        }
        if ("DEPARTMENT".equals(normalizedKind)) {
            DepartmentDictionary item = new DepartmentDictionary();
            item.setId(UUID.randomUUID().toString());
            item.setName(request.getName().trim());
            item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
            item.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
            try {
                departmentMapper.insert(item);
            } catch (DuplicateKeyException exception) {
                return AdministrationResponseCodes.error("该学院名称已存在");
            }
            audit("DEPARTMENT_CREATE", "DEPARTMENT", item.getId());
            return SaResult.data(toDepartmentCatalog(item));
        }
        if ("MAJOR".equals(normalizedKind)) {
            if (!validMajorDepartment(request.getDepartmentId())) {
                return AdministrationResponseCodes.error("请选择有效且启用的所属学院");
            }
            MajorDictionary item = new MajorDictionary();
            item.setId(UUID.randomUUID().toString());
            item.setDepartmentId(request.getDepartmentId().trim());
            item.setName(request.getName().trim());
            item.setCode(request.getCode().trim());
            item.setCourseNo(request.getCourseNo().trim());
            item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
            item.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
            try {
                majorMapper.insert(item);
            } catch (DuplicateKeyException exception) {
                return AdministrationResponseCodes.error("该考研专业代码或六位课程号已存在");
            }
            createDefaultMajorClasses(item.getId());
            audit("MAJOR_CREATE", "MAJOR", item.getId());
            return SaResult.data(toMajorCatalog(item));
        }
        CatalogItem item = new CatalogItem();
        item.setId(UUID.randomUUID().toString());
        item.setKind(normalizedKind);
        item.setName(request.getName().trim());
        item.setCode(blankToNull(request.getCode()));
        item.setCourseNo(blankToNull(request.getCourseNo()));
        item.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        item.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        try {
            catalogMapper.insert(item);
        } catch (DuplicateKeyException exception) {
            return AdministrationResponseCodes.error(catalogDuplicateMessage(normalizedKind));
        }
        audit("CATALOG_CREATE", "CATALOG", item.getId());
        return SaResult.data(toCatalog(item));
    }

    @Override
    @Transactional
    public SaResult updateCatalogItem(String kind, String itemId, CatalogItem request) {
        if (!isAdmin()) return forbidden();
        String normalizedKind = normalizeKind(kind);
        if (normalizedKind == null || !validCatalog(normalizedKind, request)) {
            return AdministrationResponseCodes.error("字典类别或条目无效");
        }
        if ("DEPARTMENT".equals(normalizedKind)) {
            DepartmentDictionary item = departmentMapper.selectById(itemId);
            if (item == null) return AdministrationResponseCodes.error("学院目录项不存在");
            item.setName(request.getName().trim());
            if (request.getStatus() != null) item.setStatus(request.getStatus());
            if (request.getSortOrder() != null) item.setSortOrder(request.getSortOrder());
            try {
                departmentMapper.updateById(item);
            } catch (DuplicateKeyException exception) {
                return AdministrationResponseCodes.error("该学院名称已存在");
            }
            audit("DEPARTMENT_UPDATE", "DEPARTMENT", itemId);
            return SaResult.data(toDepartmentCatalog(item));
        }
        if ("MAJOR".equals(normalizedKind)) {
            MajorDictionary item = majorMapper.selectById(itemId);
            if (item == null) return AdministrationResponseCodes.error("专业目录项不存在");
            if (!validMajorDepartment(request.getDepartmentId())) {
                return AdministrationResponseCodes.error("请选择有效且启用的所属学院");
            }
            String newCode = request.getCode().trim();
            String newCourseNo = request.getCourseNo().trim();
            if ((!Objects.equals(item.getCode(), newCode) || !Objects.equals(item.getCourseNo(), newCourseNo))
                    && courseMapper.selectCount(new QueryWrapper<Course>()
                    .eq("major_code", item.getCode())) > 0) {
                return AdministrationResponseCodes.error("已有课程使用此专业代码，不能更改代码或课程号");
            }
            if (!Objects.equals(item.getDepartmentId(), request.getDepartmentId())) {
                if (userMapper.selectCount(new QueryWrapper<SysUser>().eq("major_id", itemId)) > 0) {
                    return AdministrationResponseCodes.error("已有学生选择此专业，不能更改所属学院");
                }
                List<Course> relatedCourses = courseMapper.selectList(new QueryWrapper<Course>()
                        .eq("major_code", item.getCode()));
                if (relatedCourses.stream().anyMatch(course -> course.getDepartmentId() != null
                        && !course.getDepartmentId().equals(request.getDepartmentId()))) {
                    return AdministrationResponseCodes.error("已有课程使用此专业，请先处理课程所属学院");
                }
                long unassignedCourses = relatedCourses.stream()
                        .filter(course -> course.getDepartmentId() == null).count();
                if (unassignedCourses > 0) {
                    int updatedCourses = courseMapper.update(null,
                            new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Course>()
                            .eq("major_code", item.getCode())
                            .isNull("department_id")
                            .set("department_id", request.getDepartmentId().trim()));
                    if (updatedCourses != unassignedCourses) {
                        throw new IllegalStateException("Failed to assign legacy courses to the selected department");
                    }
                }
            }
            item.setDepartmentId(request.getDepartmentId().trim());
            item.setName(request.getName().trim());
            item.setCode(newCode);
            item.setCourseNo(newCourseNo);
            if (request.getStatus() != null) item.setStatus(request.getStatus());
            if (request.getSortOrder() != null) item.setSortOrder(request.getSortOrder());
            try {
                majorMapper.updateById(item);
            } catch (DuplicateKeyException exception) {
                return AdministrationResponseCodes.error("该考研专业代码或六位课程号已存在");
            }
            audit("MAJOR_UPDATE", "MAJOR", itemId);
            return SaResult.data(toMajorCatalog(item));
        }
        CatalogItem item = catalogMapper.selectOne(new QueryWrapper<CatalogItem>()
                .eq("id", itemId).eq("kind", normalizedKind));
        if (item == null) return AdministrationResponseCodes.error("字典条目不存在");
        item.setName(request.getName().trim());
        if (request.getStatus() != null) item.setStatus(request.getStatus());
        if (request.getSortOrder() != null) item.setSortOrder(request.getSortOrder());
        try {
            catalogMapper.updateById(item);
        } catch (DuplicateKeyException exception) {
            return AdministrationResponseCodes.error(catalogDuplicateMessage(normalizedKind));
        }
        audit("CATALOG_UPDATE", "CATALOG", itemId);
        return SaResult.data(toCatalog(item));
    }

    @Override
    public SaResult courseReviews(Long pageNum, Long pageSize, String status) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        QueryWrapper<Course> query = new QueryWrapper<Course>().orderByDesc("created_at", "id");
        query.ne("teacher_id", StpUtil.getLoginIdAsString());
        String normalized = normalizeStatus(status, List.of("PENDING_REVIEW", "PUBLISHED", "REJECTED", "DRAFT"));
        if (!blank(status) && normalized == null) return AdministrationResponseCodes.error("课程状态无效");
        if (normalized != null) query.eq("status", normalized);
        IPage<Course> page = courseMapper.selectPage(new Page<>(pageNum, pageSize), query);
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(),
                page.getRecords().stream().map(this::toCourse).toList()));
    }

    @Override
    @Transactional
    public SaResult reviewCourse(String courseId, Course request) {
        if (!isAdmin()) return forbidden();
        Course course = courseMapper.selectById(courseId);
        if (course == null) return AdministrationResponseCodes.error("课程不存在");
        if (StpUtil.getLoginIdAsString().equals(course.getTeacherId())) {
            return AdministrationResponseCodes.error("不能审核自己创建的课程");
        }
        if (!"PENDING_REVIEW".equals(course.getStatus())) return AdministrationResponseCodes.error("课程当前不在待审核状态");
        String status = request == null ? null : request.getStatus();
        if (status == null || !List.of("PUBLISHED", "REJECTED").contains(status)) {
            return AdministrationResponseCodes.error("审核状态必须为 PUBLISHED 或 REJECTED");
        }
        if ("REJECTED".equals(status) && blank(request.getReviewReason())) {
            return AdministrationResponseCodes.error("驳回时必须填写原因");
        }
        String decision = "PUBLISHED".equals(status) ? "APPROVE" : "REJECT";
        course.setStatus(status);
        course.setReviewReason("APPROVE".equals(decision) ? null : request.getReviewReason().trim());
        course.setUpdatedAt(LocalDateTime.now());
        if (courseMapper.updateById(course) != 1) {
            return AdministrationResponseCodes.error("课程审核失败");
        }
        audit("COURSE_REVIEW_" + decision, "COURSE", courseId);
        eventPublisher.publishEvent(new UserNotificationEvent(
                course.getTeacherId(),
                "COURSE_REVIEW",
                "课程审核结果",
                "课程「" + course.getName() + "」" + ("PUBLISHED".equals(status)
                        ? "已审核通过。" : "未通过审核：" + course.getReviewReason()),
                "/pages/courses"
        ));
        return SaResult.ok();
    }

    @Override
    public SaResult questionReviews(Long pageNum, Long pageSize, String status) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        String normalized = normalizeStatus(status, List.of("PENDING", "APPROVED", "REJECTED"));
        if (!blank(status) && normalized == null) return AdministrationResponseCodes.error("审核状态无效");
        QueryWrapper<Question> query = new QueryWrapper<Question>().eq("scope", "SHARED")
                .ne("owner_id", StpUtil.getLoginIdAsString()).orderByDesc("created_at", "id");
        if (normalized != null) query.eq("review_status", normalized);
        IPage<Question> page = questionMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<Question> result = page.getRecords();
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(),
                result.stream().map(this::toQuestion).toList()));
    }

    @Override
    @Transactional
    public SaResult reviewQuestion(String questionId, Question request) {
        if (!isAdmin()) return forbidden();
        Question question = questionMapper.selectById(questionId);
        if (question == null) return AdministrationResponseCodes.error("题目不存在");
        if (StpUtil.getLoginIdAsString().equals(question.getOwnerId())) {
            return AdministrationResponseCodes.error("不能审核自己创建的题目");
        }
        if (!"SHARED".equals(question.getScope()) || !"PENDING".equals(question.getReviewStatus())) {
            return AdministrationResponseCodes.error("题目当前不在待审核状态");
        }
        String reviewStatus = request == null ? null : request.getReviewStatus();
        if (reviewStatus == null || !List.of("APPROVED", "REJECTED").contains(reviewStatus)) {
            return AdministrationResponseCodes.error("审核状态必须为 APPROVED 或 REJECTED");
        }
        if ("REJECTED".equals(reviewStatus) && blank(request.getReviewReason())) {
            return AdministrationResponseCodes.error("驳回时必须填写原因");
        }
        String decision = "APPROVED".equals(reviewStatus) ? "APPROVE" : "REJECT";
        question.setReviewStatus(reviewStatus);
        question.setReviewReason("APPROVE".equals(decision) ? null : request.getReviewReason().trim());
        if (questionMapper.updateById(question) != 1) {
            return AdministrationResponseCodes.error("题目审核失败");
        }
        audit("QUESTION_REVIEW_" + decision, "QUESTION", questionId);
        eventPublisher.publishEvent(new UserNotificationEvent(
                question.getOwnerId(),
                "QUESTION_REVIEW",
                "共享题目审核结果",
                "题目「" + question.getStem() + "」" + ("APPROVED".equals(reviewStatus)
                        ? "已通过审核。" : "未通过审核：" + question.getReviewReason()),
                "/pages/question-bank"
        ));
        return SaResult.ok();
    }

    @Override
    public SaResult announcements(Long pageNum, Long pageSize) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        IPage<Announcement> page = announcementMapper.selectPage(new Page<>(pageNum, pageSize),
                new QueryWrapper<Announcement>().orderByDesc("pinned", "created_at", "id"));
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(),
                page.getRecords().stream().map(this::toAnnouncement).toList()));
    }

    @Override
    public SaResult createAnnouncement(Announcement request) {
        if (!isAdmin()) return forbidden();
        String error = validateAnnouncement(request);
        if (error != null) return AdministrationResponseCodes.error(error);
        Announcement item = new Announcement();
        fillAnnouncement(item, request);
        item.setId(UUID.randomUUID().toString());
        item.setCreatedAt(LocalDateTime.now());
        announcementMapper.insert(item);
        audit("ANNOUNCEMENT_CREATE", "ANNOUNCEMENT", item.getId());
        return SaResult.data(new Id(item.getId()));
    }

    @Override
    public SaResult updateAnnouncement(String announcementId, Announcement request) {
        if (!isAdmin()) return forbidden();
        String error = validateAnnouncement(request);
        if (error != null) return AdministrationResponseCodes.error(error);
        Announcement item = announcementMapper.selectById(announcementId);
        if (item == null) return AdministrationResponseCodes.error("公告不存在");
        fillAnnouncement(item, request);
        announcementMapper.updateById(item);
        audit("ANNOUNCEMENT_UPDATE", "ANNOUNCEMENT", announcementId);
        return SaResult.ok();
    }

    @Override
    public SaResult deleteAnnouncement(String announcementId) {
        if (!isAdmin()) return forbidden();
        if (announcementMapper.deleteById(announcementId) != 1) return AdministrationResponseCodes.error("公告不存在");
        audit("ANNOUNCEMENT_DELETE", "ANNOUNCEMENT", announcementId);
        return SaResult.ok();
    }

    @Override
    public SaResult feedback(Long pageNum, Long pageSize, String status, String category) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        QueryWrapper<Feedback> query = new QueryWrapper<Feedback>().orderByDesc("created_at", "id");
        String normalized = normalizeStatus(status, List.of("PENDING", "IN_PROGRESS", "REPLIED", "CLOSED"));
        if (!blank(status) && normalized == null) return AdministrationResponseCodes.error("反馈状态无效");
        if (normalized != null) query.eq("status", normalized);
        if (!blank(category)) query.eq("category", category.trim());
        IPage<Feedback> page = feedbackMapper.selectPage(new Page<>(pageNum, pageSize), query);
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(),
                page.getRecords().stream().map(this::toFeedback).toList()));
    }

    @Override
    @Transactional
    public SaResult updateFeedback(String feedbackId, Feedback request) {
        if (!isAdmin()) return forbidden();
        Feedback item = feedbackMapper.selectById(feedbackId);
        if (item == null) return AdministrationResponseCodes.error("反馈不存在");
        String status = request == null ? null : normalizeStatus(request.getStatus(),
                List.of("PENDING", "IN_PROGRESS", "REPLIED", "CLOSED"));
        if (status == null) return AdministrationResponseCodes.error("反馈状态无效");
        if (!feedbackTransitionAllowed(item.getStatus(), status)) {
            return AdministrationResponseCodes.error("反馈状态不能从 " + item.getStatus() + " 变更为 " + status);
        }
        if ("REPLIED".equals(status) && blank(request.getReply())) return AdministrationResponseCodes.error("已回复状态必须填写回复内容");
        if (request.getReply() != null && request.getReply().length() > 10000) return AdministrationResponseCodes.error("回复内容过长");
        String previousStatus = item.getStatus();
        String previousReply = item.getReply();
        item.setStatus(status);
        if (request.getReply() != null) item.setReply(blankToNull(request.getReply()));
        if (feedbackMapper.updateById(item) != 1) {
            return AdministrationResponseCodes.error("处理反馈失败");
        }
        if ("REPLIED".equals(status)
                && (!"REPLIED".equals(previousStatus) || !Objects.equals(previousReply, item.getReply()))) {
            eventPublisher.publishEvent(new UserNotificationEvent(
                    item.getSubmitterId(),
                    "FEEDBACK_REPLY",
                    "反馈收到回复",
                    item.getReply(),
                    "/pages/profile"
            ));
        }
        audit("FEEDBACK_UPDATE", "FEEDBACK", feedbackId);
        return SaResult.ok();
    }

    @Override
    public SaResult activities(Long pageNum, Long pageSize, String courseId, String type, String status) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        String normalizedType = blank(type) ? null : type.trim().toUpperCase();
        if (normalizedType != null && !List.of("DISCUSSION", "VOTE", "QUIZ").contains(normalizedType)) {
            return AdministrationResponseCodes.error("活动类型无效");
        }
        List<Activity> all = new ArrayList<>();
        if (normalizedType == null || "DISCUSSION".equals(normalizedType)) {
            QueryWrapper<Discussion> query = new QueryWrapper<>();
            if (!blank(courseId)) query.eq("course_id", courseId.trim());
            if (!blank(status)) query.eq("status", status.trim().toUpperCase());
            discussionMapper.selectList(query).forEach(item -> all.add(new Activity(
                    item.getId(), item.getCourseId(), "DISCUSSION", item.getTitle(), item.getStatus(),
                    item.getCloseReason())));
        }
        if (normalizedType == null || "VOTE".equals(normalizedType)) {
            QueryWrapper<Vote> query = new QueryWrapper<>();
            if (!blank(courseId)) query.eq("course_id", courseId.trim());
            if (!blank(status)) query.eq("status", status.trim().toUpperCase());
            voteMapper.selectList(query).forEach(item -> all.add(new Activity(
                    item.getId(), item.getCourseId(), "VOTE", item.getTitle(), item.getStatus(),
                    item.getCloseReason())));
        }
        if (normalizedType == null || "QUIZ".equals(normalizedType)) {
            QueryWrapper<Quiz> query = new QueryWrapper<>();
            if (!blank(courseId)) query.eq("course_id", courseId.trim());
            if (!blank(status)) query.eq("status", status.trim().toUpperCase());
            quizMapper.selectList(query).forEach(item -> all.add(new Activity(
                    item.getId(), item.getCourseId(), "QUIZ", item.getTitle(), item.getStatus(),
                    item.getCloseReason())));
        }
        all.sort(Comparator.comparing(Activity::id));
        long from = Math.min((pageNum - 1) * pageSize, all.size());
        long to = Math.min(from + pageSize, all.size());
        return SaResult.data(toPage(pageNum, pageSize, all.size(),
                all.subList(Math.toIntExact(from), Math.toIntExact(to))));
    }

    @Override
    @Transactional
    public SaResult closeActivity(String type, String activityId, Reason request) {
        if (!isAdmin()) return forbidden();
        if (request == null || blank(request.reason()) || request.reason().trim().length() > 2000) {
            return AdministrationResponseCodes.error("结束原因不能为空且不能超过 2000 个字符");
        }
        String normalized = type == null ? "" : type.trim().toUpperCase();
        boolean updated;
        String courseId;
        String title;
        if ("DISCUSSION".equals(normalized)) {
            Discussion item = discussionMapper.selectById(activityId);
            if (item == null) return AdministrationResponseCodes.error("研讨不存在");
            if (!"PUBLISHED".equals(item.getStatus())) return AdministrationResponseCodes.error("研讨当前不能关闭");
            item.setStatus("CLOSED");
            item.setCloseReason(request.reason().trim());
            updated = discussionMapper.updateById(item) == 1;
            courseId = item.getCourseId();
            title = item.getTitle();
        } else if ("VOTE".equals(normalized)) {
            Vote item = voteMapper.selectById(activityId);
            if (item == null) return AdministrationResponseCodes.error("投票不存在");
            if (!"OPEN".equals(item.getStatus())) return AdministrationResponseCodes.error("投票当前不能关闭");
            item.setStatus("CLOSED");
            item.setCloseReason(request.reason().trim());
            updated = voteMapper.updateById(item) == 1;
            courseId = item.getCourseId();
            title = item.getTitle();
        } else if ("QUIZ".equals(normalized)) {
            Quiz item = quizMapper.selectById(activityId);
            if (item == null) return AdministrationResponseCodes.error("测验不存在");
            if (!List.of("PUBLISHED", "IN_PROGRESS").contains(item.getStatus())) {
                return AdministrationResponseCodes.error("测验当前不能结束");
            }
            if (quizAttemptMapper.selectCount(new QueryWrapper<QuizAttempt>()
                    .eq("quiz_id", activityId).eq("status", "IN_PROGRESS")) > 0) {
                return AdministrationResponseCodes.error("测验仍有未提交作答，请通过测验结束功能提交并自动判分");
            }
            item.setStatus("ENDED");
            item.setCloseReason(request.reason().trim());
            updated = quizMapper.updateById(item) == 1;
            courseId = item.getCourseId();
            title = item.getTitle();
        } else {
            return AdministrationResponseCodes.error("活动类型无效");
        }
        if (!updated) return AdministrationResponseCodes.error("关闭活动失败");
        audit("ACTIVITY_CLOSE_" + normalized, normalized, activityId);
        eventPublisher.publishEvent(new CourseNotificationEvent(
                courseId, "ACTIVITY_CLOSED", title,
                "管理员已提前结束此活动。原因：" + request.reason().trim(),
                "/pages/course-detail?courseId=" + courseId));
        return SaResult.ok();
    }

    @Override
    public SaResult reports(Long pageNum, Long pageSize, String status) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        QueryWrapper<ContentReport> query = new QueryWrapper<ContentReport>().orderByDesc("created_at", "id");
        String normalized = normalizeStatus(status, List.of("PENDING", "RESOLVED", "DISMISSED"));
        if (!blank(status) && normalized == null) return AdministrationResponseCodes.error("举报状态无效");
        if (normalized != null) query.eq("status", normalized);
        IPage<ContentReport> page = reportMapper.selectPage(new Page<>(pageNum, pageSize), query);
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(),
                page.getRecords().stream().map(this::toReport).toList()));
    }

    @Override
    public SaResult report(String reportId) {
        if (!isAdmin()) return forbidden();
        ContentReport item = reportMapper.selectById(reportId);
        return item == null ? AdministrationResponseCodes.error("举报不存在") : SaResult.data(toReport(item));
    }

    @Override
    @Transactional
    public SaResult resolveReport(String reportId, ContentReport request) {
        if (!isAdmin()) return forbidden();
        ContentReport report = reportMapper.selectById(reportId);
        if (report == null) return AdministrationResponseCodes.error("举报不存在");
        if (!"PENDING".equals(report.getStatus())) return AdministrationResponseCodes.error("举报已处理");
        if (request == null || request.getResolutionAction() == null) return AdministrationResponseCodes.error("处理方式无效");
        String action = request.getResolutionAction().trim().toUpperCase();
        if (!List.of("DISMISS", "REMOVE_CONTENT").contains(action)) return AdministrationResponseCodes.error("处理方式无效");
        if (request.getResolutionReason() != null && request.getResolutionReason().length() > 2000) {
            return AdministrationResponseCodes.error("处理说明不能超过 2000 个字符");
        }
        String contentAuthorId = reportedContentAuthor(report);
        if ("REMOVE_CONTENT".equals(action)) {
            String error = removeReportedContent(report);
            if (error != null) return AdministrationResponseCodes.error(error);
        }
        report.setStatus("DISMISS".equals(action) ? "DISMISSED" : "RESOLVED");
        report.setResolutionAction(action);
        report.setResolutionReason(blankToNull(request.getResolutionReason()));
        report.setResolverId(StpUtil.getLoginIdAsString());
        report.setResolvedAt(LocalDateTime.now());
        if (reportMapper.updateById(report) != 1) {
            return AdministrationResponseCodes.error("处理举报失败");
        }
        audit("CONTENT_REPORT_" + action, report.getTargetType(), report.getTargetId());
        String outcome = "DISMISS".equals(action) ? "举报已核查，内容予以保留。" : "举报已核实，相关内容已移除。";
        String reason = blankToNull(request.getResolutionReason());
        if (reason != null) outcome += " 处理说明：" + reason;
        eventPublisher.publishEvent(new UserNotificationEvent(
                report.getReporterId(), "CONTENT_REPORT_RESULT", "举报处理结果", outcome, "/pages/notifications"));
        if (!blank(contentAuthorId) && !contentAuthorId.equals(report.getReporterId())) {
            eventPublisher.publishEvent(new UserNotificationEvent(
                    contentAuthorId, "CONTENT_MODERATION", "内容管理结果",
                    "你发布的内容已由管理员处理。" + ("DISMISS".equals(action)
                            ? " 内容保留。" : " 内容已移除。") + (reason == null ? "" : " 说明：" + reason),
                    "/pages/notifications"));
        }
        return SaResult.ok();
    }

    @Override
    public SaResult storagePolicy() {
        if (!isAdmin()) return forbidden();
        StoragePolicy policy = readSetting(SETTINGS_STORAGE_POLICY, StoragePolicy.class);
        return SaResult.data(policy == null ? new StoragePolicy(104857600L, List.of(), null) : policy);
    }

    @Override
    public SaResult updateStoragePolicy(StoragePolicy request) {
        if (!isAdmin()) return forbidden();
        if (request == null || request.maxFileBytes() == null || request.maxFileBytes() < 1
                || request.maxFileBytes() > 1024L * 1024 * 1024
                || request.allowedExtensions() == null || request.allowedExtensions().stream()
                .anyMatch(ext -> ext == null || !ext.matches("[A-Za-z0-9]{1,10}"))
                || request.retentionDays() != null
                && (request.retentionDays() < 1 || request.retentionDays() > 3650)) {
            return AdministrationResponseCodes.error("存储策略参数无效");
        }
        writeSetting(SETTINGS_STORAGE_POLICY, request);
        audit("STORAGE_POLICY_UPDATE", "SYSTEM_SETTING", SETTINGS_STORAGE_POLICY);
        return SaResult.ok();
    }

    @Override
    public SaResult backupPolicy() {
        if (!isAdmin()) return forbidden();
        BackupPolicy policy = readSetting(SETTINGS_BACKUP_POLICY, BackupPolicy.class);
        return SaResult.data(policy == null ? new BackupPolicy(false, "0 0 2 * * *", 7) : policy);
    }

    @Override
    @Transactional
    public SaResult updateBackupPolicy(BackupPolicy request) {
        if (!isAdmin()) return forbidden();
        if (request == null || request.enabled() == null || request.retentionCount() == null
                || request.retentionCount() < 1 || request.retentionCount() > 100
                || request.cron() == null || request.cron().length() > 100) {
            return AdministrationResponseCodes.error("备份策略参数无效");
        }
        if (Boolean.TRUE.equals(request.enabled())) {
            try {
                CronExpression.parse(request.cron());
            } catch (IllegalArgumentException exception) {
                return AdministrationResponseCodes.error("自动备份计划必须是有效的六字段 Spring Cron 表达式");
            }
        }
        writeSetting(SETTINGS_BACKUP_POLICY, request);
        writeSetting(SETTINGS_BACKUP_LAST_EVALUATION, LocalDateTime.now().toString());
        audit("BACKUP_POLICY_UPDATE", "SYSTEM_SETTING", SETTINGS_BACKUP_POLICY);
        return SaResult.ok();
    }

    @Override
    public SaResult backups(Long pageNum, Long pageSize) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        IPage<Backup> page = backupMapper.selectPage(new Page<>(pageNum, pageSize),
                new QueryWrapper<Backup>().orderByDesc("created_at", "id"));
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(),
                page.getRecords().stream().map(item -> new com.tshh.classCore.administration.entity.dto.AdministrationDtos.Backup(
                        item.getId(), item.getStatus(),
                        item.getCreatedAt(), item.getCompletedAt())).toList()));
    }

    @Override
    @Transactional
    public SaResult createBackup() {
        if (!isAdmin()) return forbidden();
        String backupId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        Backup backup = new Backup();
        backup.setId(backupId);
        backup.setStatus("PENDING");
        backup.setCreatedAt(now);
        if (backupMapper.insert(backup) != 1) {
            throw new IllegalStateException("Failed to create backup record");
        }
        SystemOperation operation = new SystemOperation();
        operation.setId(backupId);
        operation.setType("BACKUP");
        operation.setStatus("PENDING");
        operation.setMessage("备份任务已排队");
        operation.setCreatedAt(now);
        if (operationMapper.insert(operation) != 1) {
            throw new IllegalStateException("Failed to create backup operation");
        }
        audit("BACKUP_CREATE", "BACKUP", backupId);
        try {
            backupJobService.createBackup(backupId, backupId);
        } catch (TaskRejectedException exception) {
            backupMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Backup>()
                    .eq("id", backupId).set("status", "FAILED").set("completed_at", LocalDateTime.now()));
            markBackupOperationFailed(backupId);
            return AdministrationResponseCodes.error("备份任务队列已满，请稍后重试");
        }
        log.info("Backup task accepted: backupId={}, actor={}", backupId, StpUtil.getLoginIdAsString());
        return SaResult.data(new BackupCreated(backupId, "PENDING"));
    }

    @Override
    @Transactional
    public SaResult restore(String backupId, RestoreRequest request) {
        if (!isAdmin()) return forbidden();
        if (request == null || !("RESTORE " + backupId).equals(request.confirmation())) {
            return AdministrationResponseCodes.error("恢复操作需要填写精确确认文本：RESTORE " + backupId);
        }
        Backup backup = backupMapper.selectOne(new QueryWrapper<Backup>()
                .eq("id", backupId).last("FOR UPDATE"));
        if (backup == null || !"SUCCEEDED".equals(backup.getStatus()) || blank(backup.getStorageKey())) {
            return AdministrationResponseCodes.error("备份不存在或尚未成功完成");
        }
        String operationId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        SystemOperation operation = new SystemOperation();
        operation.setId(operationId);
        operation.setType("RESTORE");
        operation.setStatus("PENDING");
        operation.setMessage("恢复任务已排队");
        operation.setCreatedAt(now);
        if (operationMapper.insert(operation) != 1) {
            throw new IllegalStateException("Failed to create restore operation");
        }
        if (!maintenanceGuard.beginMaintenance(operationId)) {
            operationMapper.deleteById(operationId);
            return AdministrationResponseCodes.error("已有恢复任务正在执行，请稍后重试");
        }
        audit("BACKUP_RESTORE", "BACKUP", backupId);
        try {
            backupJobService.restoreBackup(backupId, backup.getStorageKey(), operationId);
        } catch (TaskRejectedException exception) {
            maintenanceGuard.endMaintenance(operationId);
            markBackupOperationFailed(operationId);
            return AdministrationResponseCodes.error("恢复任务队列已满，请稍后重试");
        }
        log.warn("Backup restore task accepted: backupId={}, operationId={}, actor={}",
                backupId, operationId, StpUtil.getLoginIdAsString());
        return SaResult.data(new OperationCreated(operationId, "PENDING"));
    }

    private void markBackupOperationFailed(String operationId) {
        operationMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<SystemOperation>()
                .eq("id", operationId).set("status", "FAILED")
                .set("message", "任务队列已满").set("completed_at", LocalDateTime.now()));
    }

    @Override
    public SaResult operation(String operationId) {
        if (!isAdmin()) return forbidden();
        SystemOperation item = operationMapper.selectById(operationId);
        if (item == null) return AdministrationResponseCodes.error("系统操作不存在");
        return SaResult.data(new Operation(item.getId(), item.getType(), item.getStatus(),
                item.getMessage(), item.getCreatedAt(), item.getCompletedAt()));
    }

    @Override
    public SaResult auditLogs(Long pageNum, Long pageSize, String userId, String type, String from, String to) {
        if (!isAdmin()) return forbidden();
        if (!validPage(pageNum, pageSize)) return AdministrationResponseCodes.error("分页参数无效");
        LocalDateTime fromTime;
        LocalDateTime toTime;
        try {
            fromTime = blank(from) ? null : LocalDateTime.parse(from);
            toTime = blank(to) ? null : LocalDateTime.parse(to);
        } catch (RuntimeException exception) {
            return AdministrationResponseCodes.error("时间必须使用 ISO 本地日期时间格式");
        }
        if (fromTime != null && toTime != null && toTime.isBefore(fromTime)) {
            return AdministrationResponseCodes.error("结束时间不能早于开始时间");
        }
        QueryWrapper<AuditLog> query = new QueryWrapper<AuditLog>().orderByDesc("created_at", "id");
        if (!blank(userId)) query.eq("user_id", userId.trim());
        if (!blank(type)) query.like("type", type.trim());
        if (fromTime != null) query.ge("created_at", fromTime);
        if (toTime != null) query.le("created_at", toTime);
        IPage<AuditLog> page = auditMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<AuditLog> data = page.getRecords();
        return SaResult.data(toPage(pageNum, pageSize, page.getTotal(), data.stream()
                .map(item -> new com.tshh.classCore.administration.entity.dto.AdministrationDtos.AuditLog(
                        item.getId(), item.getUserId(), item.getType(),
                        item.getTargetType(), item.getTargetId(), item.getResult(), item.getCreatedAt())).toList()));
    }

    @Override
    public SaResult settings() {
        if (!isAdmin()) return forbidden();
        Settings settings = readSetting(SETTINGS_GENERAL, Settings.class);
        return SaResult.data(settings == null ? new Settings(null, null) : settings);
    }

    @Override
    public SaResult activityDefaults() {
        Settings settings = readSetting(SETTINGS_GENERAL, Settings.class);
        int defaultMinutes = settings == null || settings.defaultActivityMinutes() == null
                ? 60 : settings.defaultActivityMinutes();
        int reminderMinutes = settings == null || settings.reminderMinutesBefore() == null
                ? 10 : settings.reminderMinutesBefore();
        return SaResult.data(new Settings(defaultMinutes, reminderMinutes));
    }

    @Override
    public SaResult updateSettings(Settings request) {
        if (!isAdmin()) return forbidden();
        if (request == null || request.defaultActivityMinutes() == null
                || request.defaultActivityMinutes() < 1 || request.defaultActivityMinutes() > 10080
                || request.reminderMinutesBefore() == null || request.reminderMinutesBefore() < 0
                || request.reminderMinutesBefore() > 10080) {
            return AdministrationResponseCodes.error("系统设置参数无效");
        }
        writeSetting(SETTINGS_GENERAL, request);
        audit("SYSTEM_SETTINGS_UPDATE", "SYSTEM_SETTING", SETTINGS_GENERAL);
        return SaResult.ok();
    }

    private String reportedContentAuthor(ContentReport report) {
        if ("QUESTION".equalsIgnoreCase(report.getTargetType())) {
            Question question = questionMapper.selectById(report.getTargetId());
            return question == null ? null : question.getOwnerId();
        }
        if ("DISCUSSION_POST".equalsIgnoreCase(report.getTargetType())
                || "POST".equalsIgnoreCase(report.getTargetType())) {
            DiscussionPost post = postMapper.selectById(report.getTargetId());
            return post == null ? null : post.getUserId();
        }
        return null;
    }

    private String removeReportedContent(ContentReport report) {
        if ("DISCUSSION_POST".equalsIgnoreCase(report.getTargetType())
                || "POST".equalsIgnoreCase(report.getTargetType())) {
            DiscussionPost post = postMapper.selectById(report.getTargetId());
            if (post == null) return null;
            List<String> ids = new ArrayList<>();
            collectPostTree(post.getId(), ids);
            likeMapper.delete(new QueryWrapper<DiscussionPostLike>().in("post_id", ids));
            for (String id : ids) postMapper.deleteById(id);
            return null;
        }
        if ("QUESTION".equalsIgnoreCase(report.getTargetType())) {
            Question question = questionMapper.selectById(report.getTargetId());
            if (question == null) return null;
            if (paperQuestionMapper.selectCount(new QueryWrapper<PaperQuestion>()
                    .eq("question_id", question.getId())) > 0
                    || quizQuestionMapper.selectCount(new QueryWrapper<QuizQuestion>()
                    .eq("question_id", question.getId())) > 0) {
                return "题目已被试卷或测验引用，不能移除";
            }
            questionOptionMapper.delete(new QueryWrapper<QuestionOption>().eq("question_id", question.getId()));
            questionKnowledgePointMapper.delete(new QueryWrapper<QuestionKnowledgePoint>()
                    .eq("question_id", question.getId()));
            questionMapper.deleteById(question.getId());
            return null;
        }
        return "当前不支持移除该类型的举报内容";
    }

    private void collectPostTree(String parentId, List<String> ids) {
        List<DiscussionPost> children = postMapper.selectList(new QueryWrapper<DiscussionPost>()
                .eq("parent_id", parentId).select("id"));
        for (DiscussionPost child : children) collectPostTree(child.getId(), ids);
        ids.add(parentId);
    }

    private void audit(String type, String targetType, String targetId) {
        AuditLog log = new AuditLog();
        log.setId(UUID.randomUUID().toString());
        log.setUserId(StpUtil.getLoginIdAsString());
        log.setType(type);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setResult("SUCCESS");
        log.setCreatedAt(LocalDateTime.now());
        auditMapper.insert(log);
    }

    private Map<String, List<String>> rolesByUser(List<String> userIds) {
        if (userIds.isEmpty()) return Map.of();
        Map<String, String> roleCodes = new HashMap<>();
        roleMapper.selectList(null).forEach(role -> roleCodes.put(role.getId(), role.getCode()));
        Map<String, List<String>> roles = new HashMap<>();
        userRoleMapper.selectList(new QueryWrapper<SysUserRole>().in("user_id", userIds)).forEach(link -> {
            String code = roleCodes.get(link.getRoleId());
            if (code != null) roles.computeIfAbsent(link.getUserId(), unused -> new ArrayList<>()).add(code);
        });
        return roles;
    }

    private List<SysRole> resolveRoles(List<String> codes) {
        if (codes == null || codes.isEmpty()) return List.of();
        List<String> unique = codes.stream().filter(code -> code != null && !code.isBlank())
                .map(String::trim).distinct().toList();
        if (unique.size() != codes.size()) return null;
        List<SysRole> roles = roleMapper.selectList(new QueryWrapper<SysRole>().in("code", unique));
        return roles.size() == unique.size() ? roles : null;
    }

    private User toUser(SysUser user, List<String> roles) {
        return new User(user.getId(), user.getAccount(), user.getName(), roles, user.getStatus(),
                user.getDepartment(), user.getTitle(), user.getClassName(), user.getContact());
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem toCatalog(CatalogItem item) {
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem(
                item.getId(), item.getName(), item.getStatus(), item.getSortOrder(), null, null, null, null);
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem toDepartmentCatalog(
            DepartmentDictionary item) {
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem(
                item.getId(), item.getName(), item.getStatus(), item.getSortOrder(), null, null, null, null);
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem toMajorCatalog(
            MajorDictionary item) {
        DepartmentDictionary department = item.getDepartmentId() == null
                ? null : departmentMapper.selectById(item.getDepartmentId());
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem(
                item.getId(), item.getName(), item.getStatus(), item.getSortOrder(), item.getCode(),
                item.getCourseNo(), item.getDepartmentId(), department == null ? null : department.getName());
    }

    private MajorClassItem toMajorClassItem(MajorClassDictionary item) {
        MajorDictionary major = majorMapper.selectById(item.getMajorId());
        return new MajorClassItem(item.getId(), item.getMajorId(),
                major == null ? null : major.getName(), item.getClassNumber(),
                item.getStatus(), item.getSortOrder());
    }

    private void createDefaultMajorClasses(String majorId) {
        for (int index = 1; index <= 2; index++) {
            MajorClassDictionary item = new MajorClassDictionary();
            item.setId(UUID.randomUUID().toString());
            item.setMajorId(majorId);
            item.setClassNumber(String.format("%02d", index));
            item.setStatus(1);
            item.setSortOrder(index * 10);
            if (majorClassMapper.insert(item) != 1) {
                throw new IllegalStateException("Failed to create default classes for a new major");
            }
        }
    }

    private List<com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem> toMajorCatalogs(
            List<MajorDictionary> items) {
        List<String> departmentIds = items.stream().map(MajorDictionary::getDepartmentId)
                .filter(id -> id != null).distinct().toList();
        Map<String, String> departmentNames = departmentIds.isEmpty() ? Map.of()
                : departmentMapper.selectBatchIds(departmentIds).stream().collect(
                java.util.stream.Collectors.toMap(DepartmentDictionary::getId, DepartmentDictionary::getName));
        return items.stream().map(item ->
                new com.tshh.classCore.administration.entity.dto.AdministrationDtos.CatalogItem(
                        item.getId(), item.getName(), item.getStatus(), item.getSortOrder(), item.getCode(),
                        item.getCourseNo(), item.getDepartmentId(), item.getDepartmentId() == null
                                ? null : departmentNames.get(item.getDepartmentId())))
                .toList();
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.Course toCourse(Course course) {
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.Course(
                course.getId(), course.getName(), course.getCourseNo(), course.getMajorCode(),
                course.getSemester(), course.getDepartmentId(),
                course.getCategoryId(), course.getAssessmentMethod(), course.getTeacherId(),
                course.getStatus(), course.getCreatedAt());
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.Question toQuestion(Question question) {
        List<Option> options = questionOptionMapper.selectList(new QueryWrapper<QuestionOption>()
                .eq("question_id", question.getId()).orderByAsc("sort_order")).stream()
                .map(option -> new Option(option.getId(), option.getContent())).toList();
        List<String> pointIds = questionKnowledgePointMapper.selectList(new QueryWrapper<QuestionKnowledgePoint>()
                .eq("question_id", question.getId())).stream().map(QuestionKnowledgePoint::getKnowledgePointId).toList();
        List<String> answer;
        try {
            answer = objectMapper.readValue(question.getAnswer(), new TypeReference<>() {});
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid stored question answer JSON", exception);
        }
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.Question(
                question.getId(), question.getOwnerId(), question.getScope(), question.getType(),
                question.getStem(), options, answer, question.getAnalysis(), pointIds, question.getReviewStatus());
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.Announcement toAnnouncement(
            Announcement item) {
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.Announcement(
                item.getId(), item.getTitle(), item.getContent(), item.getType(), item.getPinned(),
                item.getStartsAt(), item.getEndsAt());
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.Feedback toFeedback(Feedback item) {
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.Feedback(
                item.getId(), item.getSubmitterId(), item.getCategory(), item.getContent(),
                item.getStatus(), item.getReply(), item.getCreatedAt());
    }

    private com.tshh.classCore.administration.entity.dto.AdministrationDtos.ContentReport toReport(
            ContentReport item) {
        return new com.tshh.classCore.administration.entity.dto.AdministrationDtos.ContentReport(
                item.getId(), item.getTargetType(), item.getTargetId(), item.getReason(),
                item.getStatus(), item.getCreatedAt(), item.getContext());
    }

    private void fillAnnouncement(com.tshh.classCore.notification.entity.Announcement item,
                                  Announcement request) {
        item.setTitle(request.getTitle().trim());
        item.setContent(request.getContent().trim());
        item.setType(request.getType().trim());
        item.setPinned(Boolean.TRUE.equals(request.getPinned()));
        item.setStartsAt(request.getStartsAt());
        item.setEndsAt(request.getEndsAt());
    }

    private String validateAnnouncement(Announcement request) {
        if (request == null || blank(request.getTitle()) || request.getTitle().trim().length() > 200
                || blank(request.getContent()) || blank(request.getType()) || request.getType().trim().length() > 32) {
            return "公告标题、正文或类型无效";
        }
        if (catalogMapper.selectCount(new QueryWrapper<CatalogItem>()
                .eq("kind", "ANNOUNCEMENT_TYPE")
                .eq("name", request.getType().trim())
                .eq("status", 1)) != 1) {
            return "请选择有效的公告类型";
        }
        if (request.getStartsAt() != null && request.getEndsAt() != null
                && !request.getEndsAt().isAfter(request.getStartsAt())) return "公告结束时间必须晚于开始时间";
        return null;
    }

    private String validateNewUser(UserCreate request) {
        if (request == null || blank(request.account()) || request.account().trim().length() > 100
                || blank(request.name()) || request.name().trim().length() > 100
                || request.initialPassword() == null || request.initialPassword().length() < 8
                || request.initialPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            return "账号、姓名或初始密码无效";
        }
        return null;
    }

    private boolean validCatalog(String kind, CatalogItem request) {
        if (request == null || blank(request.getName()) || request.getName().trim().length() > 100) {
            return false;
        }
        if (request.getStatus() != null && !List.of(0, 1).contains(request.getStatus())
                || request.getSortOrder() != null && request.getSortOrder() < 0) {
            return false;
        }
        if ("DEPARTMENT".equals(kind)) return blank(request.getCode()) && blank(request.getCourseNo());
        if (!"MAJOR".equals(kind)) return blank(request.getCode()) && blank(request.getCourseNo());
        String code = blankToNull(request.getCode());
        String courseNo = blankToNull(request.getCourseNo());
        if (code == null || courseNo == null || !code.matches("(\\d{4}|\\d{6})")
                || !courseNo.matches("\\d{6}")) {
            return false;
        }
        String expectedCourseNo = code.length() == 4 ? code + "00" : code;
        return expectedCourseNo.equals(courseNo);
    }

    private boolean validMajorClass(MajorClassRequest request) {
        if (request == null || blank(request.majorId()) || blank(request.classNumber())
                || !request.classNumber().trim().matches("\\d{1,20}")) {
            return false;
        }
        if (request.status() != null && !List.of(0, 1).contains(request.status())
                || request.sortOrder() != null && request.sortOrder() < 0) {
            return false;
        }
        return majorMapper.selectById(request.majorId().trim()) != null;
    }

    private boolean validMajorDepartment(String departmentId) {
        return !blank(departmentId) && departmentMapper.selectCount(
                new QueryWrapper<DepartmentDictionary>()
                        .eq("id", departmentId.trim())
                        .eq("status", 1)) == 1;
    }

    private String catalogDuplicateMessage(String kind) {
        return "MAJOR".equals(kind)
                ? "该考研专业代码或六位课程号已存在"
                : "该类别下已存在同名条目";
    }

    private String normalizeKind(String kind) {
        if (kind == null || !kind.matches("[A-Za-z0-9_]{1,32}")) return null;
        return kind.toUpperCase();
    }

    private String normalizeStatus(String status, List<String> allowed) {
        if (blank(status)) return null;
        String normalized = status.trim().toUpperCase();
        return allowed.contains(normalized) ? normalized : null;
    }

    private boolean feedbackTransitionAllowed(String current, String next) {
        if (Objects.equals(current, next)) return true;
        return switch (current) {
            case "PENDING" -> List.of("IN_PROGRESS", "REPLIED", "CLOSED").contains(next);
            case "IN_PROGRESS" -> List.of("REPLIED", "CLOSED").contains(next);
            case "REPLIED" -> "CLOSED".equals(next);
            case "CLOSED" -> false;
            default -> false;
        };
    }

    private <T> T readSetting(String key, Class<T> type) {
        SystemSetting item = settingMapper.selectById(key);
        if (item == null) return null;
        try {
            return objectMapper.readValue(item.getSettingValue(), type);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid system setting JSON for " + key, exception);
        }
    }

    private void writeSetting(String key, Object value) {
        SystemSetting item = new SystemSetting();
        item.setSettingKey(key);
        try {
            item.setSettingValue(objectMapper.writeValueAsString(value));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to serialize system setting " + key, exception);
        }
        item.setUpdatedAt(LocalDateTime.now());
        if (settingMapper.selectById(key) == null) settingMapper.insert(item);
        else settingMapper.updateById(item);
    }

    private <T> PageEntity<T> toPage(Long pageNum, Long pageSize, long total, List<T> data) {
        PageEntity<T> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private boolean validPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0 && pageSize != null && pageSize >= 1
                && pageSize <= 100 && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private boolean tooLong(String value, int max) {
        return value != null && value.length() > max;
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String blankToNull(String value) {
        return blank(value) ? null : value.trim();
    }

    private boolean isAdmin() {
        return StpUtil.hasRole("admin");
    }

    private SaResult forbidden() {
        return AdministrationResponseCodes.error("无权执行此操作");
    }
}
