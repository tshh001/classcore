package com.tshh.classCore.course.service.impl;

import com.tshh.classCore.course.result.CourseResponseCodes;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.classCore.common.entity.PageEntity;
import com.tshh.classCore.common.event.UserNotificationEvent;
import com.tshh.classCore.course.entity.CatalogItem;
import com.tshh.classCore.course.entity.Course;
import com.tshh.classCore.course.entity.CourseJoinApplication;
import com.tshh.classCore.course.entity.CourseMember;
import com.tshh.classCore.course.entity.MajorClassDictionary;
import com.tshh.classCore.course.entity.MajorDictionary;
import com.tshh.classCore.course.entity.dto.CourseDtos.*;
import com.tshh.classCore.course.mapper.CatalogItemMapper;
import com.tshh.classCore.course.mapper.DepartmentDictionaryMapper;
import com.tshh.classCore.course.mapper.CourseJoinApplicationMapper;
import com.tshh.classCore.course.mapper.CourseMapper;
import com.tshh.classCore.course.mapper.CourseMemberMapper;
import com.tshh.classCore.course.mapper.MajorClassDictionaryMapper;
import com.tshh.classCore.course.mapper.MajorDictionaryMapper;
import com.tshh.classCore.course.service.CourseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CodingErrorAction;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CourseServiceImpl implements CourseService {

    private static final String PUBLISHED = "PUBLISHED";
    private static final String ARCHIVED = "ARCHIVED";
    private static final String ACTIVE_MEMBER = "ACTIVE";
    private static final String REMOVED_MEMBER = "REMOVED";
    private static final String PENDING_APPLICATION = "PENDING";
    private static final String APPROVED_APPLICATION = "APPROVED";
    private static final String REJECTED_APPLICATION = "REJECTED";
    private static final long MAX_IMPORT_BYTES = 10 * 1024 * 1024;
    private static final int MAX_IMPORT_ROWS = 500;
    private static final int JOIN_CODE_LENGTH = 8;
    private static final int JOIN_CODE_ATTEMPTS = 10;
    private static final char[] JOIN_CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CourseMapper courseMapper;
    private final CourseMemberMapper memberMapper;
    private final CourseJoinApplicationMapper applicationMapper;
    private final CatalogItemMapper catalogItemMapper;
    private final DepartmentDictionaryMapper departmentDictionaryMapper;
    private final MajorDictionaryMapper majorDictionaryMapper;
    private final MajorClassDictionaryMapper majorClassDictionaryMapper;
    private final SysUserMapper userMapper;
    private final UserAuthorizationService authorizationService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public SaResult courses(Long pageNum, Long pageSize, String keyword, String semester, String categoryId,
                            String courseCode) {
        if (!isValidPage(pageNum, pageSize)) {
            return CourseResponseCodes.error("分页参数无效");
        }
        String userId = StpUtil.getLoginIdAsString();
        QueryWrapper<Course> query = new QueryWrapper<>();
        if (isAdmin()) {
            query.and(condition -> condition.eq("status", PUBLISHED)
                    .or().eq("teacher_id", userId));
        } else if (StpUtil.hasRole("teacher")) {
            if (!isBlank(courseCode) && normalizeCourseCode(courseCode) == null) {
                return CourseResponseCodes.error("教学班码格式无效");
            }
            String code = normalizeCourseCode(courseCode);
            if (code == null) {
                query.eq("teacher_id", userId);
            } else {
                query.eq("status", PUBLISHED).eq("join_code", code);
            }
        } else {
            List<String> joinedCourseIds = memberMapper.selectList(new QueryWrapper<CourseMember>()
                            .select("course_id")
                            .eq("user_id", userId)
                            .eq("status", ACTIVE_MEMBER))
                    .stream()
                    .map(CourseMember::getCourseId)
                    .distinct()
                    .toList();
            if (joinedCourseIds.isEmpty()) {
                return SaResult.data(toPageEntity(pageNum, pageSize, 0, List.of()));
            }
            query.in("status", List.of(PUBLISHED, ARCHIVED)).in("id", joinedCourseIds);
        }
        query.orderByDesc("updated_at", "id");
        if (!isBlank(keyword)) {
            query.like("name", keyword.trim());
        }
        if (!isBlank(semester)) {
            query.eq("semester", semester.trim());
        }
        if (!isBlank(categoryId)) {
            query.eq("category_id", categoryId.trim());
        }
        IPage<Course> result = courseMapper.selectPage(new Page<>(pageNum, pageSize), query);
        return SaResult.data(toPageEntity(
                pageNum,
                pageSize,
                result.getTotal(),
                toCourseDtos(result.getRecords())
        ));
    }

    @Override
    public SaResult create(Course request) {
        if (!StpUtil.hasRole("teacher") || StpUtil.hasRole("admin")) {
            return forbidden();
        }
        String validationError = validateCourse(request);
        if (validationError != null) {
            return CourseResponseCodes.error(validationError);
        }
        MajorDictionary major = findValidMajor(
                request.getCourseNo(), request.getMajorCode(), request.getDepartmentId());
        if (major == null) {
            return CourseResponseCodes.error("请选择学院所属的有效专业课程号和考研专业代码");
        }
        MajorClassDictionary classItem = findValidClass(request.getClassId(), major.getId(), true);
        if (classItem == null) {
            return CourseResponseCodes.error("请选择该专业下有效的教学班");
        }
        if (!validCatalogItem(request.getDepartmentId(), "DEPARTMENT")
                || !validCatalogItem(request.getCategoryId(), "CATEGORY")) {
            return CourseResponseCodes.error("院系或课程分类无效");
        }
        if (!validAssessmentMethod(request.getAssessmentMethod())) {
            return CourseResponseCodes.error("请选择有效的考核方式");
        }
        LocalDateTime now = LocalDateTime.now();
        Course course = new Course();
        course.setId(UUID.randomUUID().toString());
        course.setName(request.getName().trim());
        course.setCourseNo(request.getCourseNo().trim());
        course.setMajorCode(request.getMajorCode().trim());
        course.setClassId(classItem.getId());
        course.setSemester(request.getSemester().trim());
        course.setDepartmentId(blankToNull(request.getDepartmentId()));
        course.setCategoryId(blankToNull(request.getCategoryId()));
        course.setAssessmentMethod(blankToNull(request.getAssessmentMethod()));
        course.setTeacherId(StpUtil.getLoginIdAsString());
        course.setStatus("DRAFT");
        course.setCreatedAt(now);
        course.setUpdatedAt(now);
        insertWithGeneratedJoinCode(course);
        return SaResult.data(toCourseDto(
                course, classItem.getClassNumber(), teacher(course.getTeacherId()), true));
    }

    @Override
    public SaResult detail(String courseId) {
        return detail(courseId, null);
    }

    @Override
    public SaResult detail(String courseId, String courseCode) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        boolean manageable = canManage(course);
        String requestedCode = normalizeCourseCode(courseCode);
        boolean foundByTeacherCode = StpUtil.hasRole("teacher") && PUBLISHED.equals(course.getStatus())
                && requestedCode != null && requestedCode.equals(normalizeCourseCode(course.getJoinCode()));
        if (!manageable && !foundByTeacherCode
                && (!List.of(PUBLISHED, ARCHIVED).contains(course.getStatus()) || !isActiveMember(courseId))) {
            return forbidden();
        }
        return SaResult.data(toCourseDto(
                course, findClassNumber(course.getClassId()), teacher(course.getTeacherId()), manageable));
    }

    @Override
    public SaResult update(String courseId, Course request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (!List.of("DRAFT", "REJECTED").contains(course.getStatus())) {
            return CourseResponseCodes.error("只有草稿或已驳回的课程可以编辑");
        }
        String validationError = validateCourse(request);
        if (validationError != null) {
            return CourseResponseCodes.error(validationError);
        }
        MajorDictionary major = findValidMajor(
                request.getCourseNo(), request.getMajorCode(), request.getDepartmentId());
        if (major == null) {
            return CourseResponseCodes.error("请选择学院所属的有效专业课程号和考研专业代码");
        }
        MajorClassDictionary classItem = findValidClass(request.getClassId(), major.getId(), true);
        if (classItem == null) {
            return CourseResponseCodes.error("请选择该专业下有效的教学班");
        }
        if (!validCatalogItem(request.getDepartmentId(), "DEPARTMENT")
                || !validCatalogItem(request.getCategoryId(), "CATEGORY")) {
            return CourseResponseCodes.error("院系或课程分类无效");
        }
        if (!validAssessmentMethod(request.getAssessmentMethod())) {
            return CourseResponseCodes.error("请选择有效的考核方式");
        }
        course.setName(request.getName().trim());
        course.setCourseNo(request.getCourseNo().trim());
        course.setMajorCode(request.getMajorCode().trim());
        course.setClassId(classItem.getId());
        course.setSemester(request.getSemester().trim());
        course.setDepartmentId(blankToNull(request.getDepartmentId()));
        course.setCategoryId(blankToNull(request.getCategoryId()));
        course.setAssessmentMethod(blankToNull(request.getAssessmentMethod()));
        course.setStatus("DRAFT");
        course.setUpdatedAt(LocalDateTime.now());
        course.setReviewReason(null);
        if (courseMapper.updateById(course) != 1) {
            return CourseResponseCodes.error("课程更新失败");
        }
        return SaResult.data(toCourseDto(
                course, classItem.getClassNumber(), teacher(course.getTeacherId()), true));
    }

    @Override
    public SaResult submitReview(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (!List.of("DRAFT", "REJECTED").contains(course.getStatus())) {
            return CourseResponseCodes.error("当前课程状态不能提交审核");
        }
        course.setStatus("PENDING_REVIEW");
        course.setReviewReason(null);
        course.setUpdatedAt(LocalDateTime.now());
        if (courseMapper.updateById(course) != 1) {
            return CourseResponseCodes.error("课程提交审核失败");
        }
        return SaResult.data(toCourseDto(
                course, findClassNumber(course.getClassId()), teacher(course.getTeacherId()), true));
    }

    @Override
    public SaResult refreshJoinCode(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        for (int attempt = 0; attempt < JOIN_CODE_ATTEMPTS; attempt++) {
            String joinCode = generateJoinCode();
            course.setJoinCode(joinCode);
            course.setUpdatedAt(LocalDateTime.now());
            try {
                if (courseMapper.updateById(course) != 1) {
                    return CourseResponseCodes.error("班级加入码更新失败");
                }
                return SaResult.data(new JoinCode(joinCode));
            } catch (DuplicateKeyException ignored) {
                // Retry a new code when another course claimed the same candidate concurrently.
            }
        }
        return CourseResponseCodes.error("暂时无法生成唯一班级加入码，请稍后重试");
    }

    @Override
    @Transactional
    public SaResult apply(JoinCode request) {
        if (!StpUtil.hasRole("student")) {
            return forbidden();
        }
        String joinCode = request == null ? null : normalizeCourseCode(request.joinCode());
        if (joinCode == null) return CourseResponseCodes.error("请输入有效的 8 位班级加入码");
        Course course = courseMapper.selectOne(new QueryWrapper<Course>()
                .eq("join_code", joinCode)
                .eq("status", PUBLISHED));
        if (course == null) {
            return CourseResponseCodes.error("班级加入码无效或课程未开放");
        }
        String userId = StpUtil.getLoginIdAsString();
        if (course.getTeacherId().equals(userId)) {
            return CourseResponseCodes.error("课程负责人不能申请加入自己的课程");
        }
        SysUser applicant = userMapper.selectById(userId);
        CourseMember member = memberMapper.selectOne(new QueryWrapper<CourseMember>()
                .eq("course_id", course.getId())
                .eq("user_id", userId));
        if (member != null && ACTIVE_MEMBER.equals(member.getStatus())) {
            return CourseResponseCodes.error("你已是课程成员");
        }
        CourseJoinApplication pending = applicationMapper.selectOne(new QueryWrapper<CourseJoinApplication>()
                .eq("course_id", course.getId())
                .eq("user_id", userId)
                .eq("status", PENDING_APPLICATION)
                .orderByDesc("created_at")
                .last("LIMIT 1"));
        if (pending != null) {
            return CourseResponseCodes.error("已有待审核的加入申请");
        }
        LocalDateTime now = LocalDateTime.now();
        CourseJoinApplication application = new CourseJoinApplication();
        application.setId(UUID.randomUUID().toString());
        application.setCourseId(course.getId());
        application.setUserId(userId);
        application.setStatus(PENDING_APPLICATION);
        application.setCreatedAt(now);
        if (applicationMapper.insert(application) != 1) {
            throw new IllegalStateException("Failed to submit course join application");
        }
        String applicantName = applicant == null || isBlank(applicant.getName())
                ? "一名学生" : applicant.getName();
        eventPublisher.publishEvent(new UserNotificationEvent(
                course.getTeacherId(), "COURSE_APPLICATION_PENDING", "新的课程加入申请",
                applicantName + "申请加入课程「" + course.getName() + "」，请及时审核。",
                "/pages/course-applications?courseId=" + course.getId()));
        return SaResult.data(toApplicationDto(
                application, applicant, course, findClassNumber(course.getClassId())));
    }

    @Override
    public SaResult myApplications(Long pageNum, Long pageSize) {
        if (!isValidPage(pageNum, pageSize)) {
            return CourseResponseCodes.error("分页参数无效");
        }
        IPage<CourseJoinApplication> result = applicationMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new QueryWrapper<CourseJoinApplication>()
                        .eq("user_id", StpUtil.getLoginIdAsString())
                        .orderByDesc("created_at", "id")
        );
        List<String> userIds = result.getRecords().stream()
                .map(CourseJoinApplication::getUserId).distinct().toList();
        List<SysUser> users = userIds.isEmpty() ? List.of() : userMapper.selectBatchIds(userIds);
        List<String> courseIds = result.getRecords().stream()
                .map(CourseJoinApplication::getCourseId).distinct().toList();
        Map<String, Course> courses = courseIds.isEmpty()
                ? Map.of()
                : courseMapper.selectBatchIds(courseIds).stream()
                .collect(Collectors.toMap(Course::getId, Function.identity()));
        List<String> classIds = courses.values().stream()
                .map(Course::getClassId)
                .filter(classId -> !isBlank(classId))
                .distinct()
                .toList();
        Map<String, MajorClassDictionary> classItems = classIds.isEmpty()
                ? Map.of()
                : majorClassDictionaryMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(MajorClassDictionary::getId, Function.identity()));
        return SaResult.data(toPageEntity(
                pageNum,
                pageSize,
                result.getTotal(),
                result.getRecords().stream().map(application -> toApplicationDto(
                        application,
                        users.stream().filter(user -> user.getId().equals(application.getUserId())).findFirst().orElse(null),
                        courses.get(application.getCourseId()),
                        classNumber(courses.get(application.getCourseId()), classItems)
                )).toList()
        ));
    }

    @Override
    @Transactional
    public SaResult withdrawApplication(String applicationId) {
        int updated = applicationMapper.update(null, new UpdateWrapper<CourseJoinApplication>()
                .eq("id", applicationId)
                .eq("user_id", StpUtil.getLoginIdAsString())
                .eq("status", PENDING_APPLICATION)
                .set("status", "WITHDRAWN"));
        if (updated != 1) {
            return CourseResponseCodes.error("仅可撤回本人待审核的加入申请");
        }
        return SaResult.data(true);
    }

    @Override
    public SaResult applications(String courseId, Long pageNum, Long pageSize, String status) {
        if (!isValidPage(pageNum, pageSize)) {
            return CourseResponseCodes.error("分页参数无效");
        }
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (!isBlank(status) && !List.of(PENDING_APPLICATION, APPROVED_APPLICATION, REJECTED_APPLICATION)
                .contains(status.trim().toUpperCase())) {
            return CourseResponseCodes.error("申请状态无效");
        }
        QueryWrapper<CourseJoinApplication> query = new QueryWrapper<CourseJoinApplication>()
                .eq("course_id", courseId)
                .orderByDesc("created_at", "id");
        if (!isBlank(status)) {
            query.eq("status", status.trim().toUpperCase());
        }
        IPage<CourseJoinApplication> result = applicationMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<String> userIds = result.getRecords().stream()
                .map(CourseJoinApplication::getUserId).distinct().toList();
        List<SysUser> users = userIds.isEmpty() ? List.of() : userMapper.selectBatchIds(userIds);
        String classNumber = findClassNumber(course.getClassId());
        return SaResult.data(toPageEntity(
                pageNum,
                pageSize,
                result.getTotal(),
                result.getRecords().stream().map(application -> toApplicationDto(
                        application,
                        users.stream().filter(user -> user.getId().equals(application.getUserId())).findFirst().orElse(null),
                        course,
                        classNumber
                )).toList()
        ));
    }

    @Override
    @Transactional
    public SaResult reviewApplication(String courseId, String applicationId, CourseJoinApplication request) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (!PUBLISHED.equals(course.getStatus())) {
            return CourseResponseCodes.error("只有已发布课程可以审核加入申请");
        }
        CourseJoinApplication application = applicationMapper.selectOne(new QueryWrapper<CourseJoinApplication>()
                .eq("id", applicationId)
                .eq("course_id", courseId));
        if (application == null) {
            return CourseResponseCodes.error("加入申请不存在");
        }
        if (!PENDING_APPLICATION.equals(application.getStatus())) {
            return CourseResponseCodes.error("该申请已处理");
        }
        String decision = request == null || request.getStatus() == null
                ? "" : request.getStatus().trim().toUpperCase();
        if (!List.of("APPROVE", "APPROVED", "REJECT", "REJECTED").contains(decision)) {
            return CourseResponseCodes.error("审核决定必须为 APPROVE 或 REJECT");
        }
        boolean approved = decision.startsWith("APPROV");
        LocalDateTime now = LocalDateTime.now();
        application.setStatus(approved ? APPROVED_APPLICATION : REJECTED_APPLICATION);
        application.setReviewedAt(now);
        application.setReviewerId(StpUtil.getLoginIdAsString());
        if (applicationMapper.updateById(application) != 1) {
            return CourseResponseCodes.error("加入申请审核失败");
        }
        if (approved) {
            CourseMember member = memberMapper.selectOne(new QueryWrapper<CourseMember>()
                    .eq("course_id", courseId)
                    .eq("user_id", application.getUserId()));
            if (member == null) {
                member = new CourseMember();
                member.setCourseId(courseId);
                member.setUserId(application.getUserId());
                member.setStatus(ACTIVE_MEMBER);
                member.setJoinedAt(now);
                if (memberMapper.insert(member) != 1) {
                    throw new IllegalStateException("Failed to add approved course member");
                }
            } else {
                member.setStatus(ACTIVE_MEMBER);
                member.setJoinedAt(now);
                if (memberMapper.update(null, new UpdateWrapper<CourseMember>()
                        .eq("course_id", courseId)
                        .eq("user_id", application.getUserId())
                        .set("status", ACTIVE_MEMBER)
                        .set("joined_at", now)) != 1) {
                    throw new IllegalStateException("Failed to activate approved course member");
                }
            }
        }
        eventPublisher.publishEvent(new UserNotificationEvent(
                application.getUserId(),
                "COURSE_APPLICATION",
                "加入申请审核结果",
                "你申请加入课程「" + course.getName() + "」已" + (approved ? "通过。" : "未通过。"),
                "/pages/courses"
        ));
        return SaResult.ok();
    }

    @Override
    @Transactional
    public SaResult archive(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (ARCHIVED.equals(course.getStatus())) {
            return SaResult.ok();
        }
        if (!List.of("DRAFT", "PUBLISHED", "REJECTED").contains(course.getStatus())) {
            return CourseResponseCodes.error("当前课程状态不能归档");
        }
        course.setStatus(ARCHIVED);
        course.setUpdatedAt(LocalDateTime.now());
        return courseMapper.updateById(course) == 1
                ? SaResult.ok() : CourseResponseCodes.error("课程归档失败");
    }

    @Override
    @Transactional
    public SaResult restore(String courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (!ARCHIVED.equals(course.getStatus())) {
            return CourseResponseCodes.error("只有已归档课程可以恢复");
        }
        course.setStatus("DRAFT");
        course.setReviewReason(null);
        course.setUpdatedAt(LocalDateTime.now());
        if (courseMapper.updateById(course) != 1) {
            return CourseResponseCodes.error("课程恢复失败");
        }
        return SaResult.data(toCourseDto(
                course, findClassNumber(course.getClassId()), teacher(course.getTeacherId()), true));
    }

    @Override
    public SaResult members(String courseId, Long pageNum, Long pageSize, String keyword) {
        if (!isValidPage(pageNum, pageSize)) {
            return CourseResponseCodes.error("分页参数无效");
        }
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        QueryWrapper<CourseMember> query = new QueryWrapper<CourseMember>()
                .eq("course_id", courseId)
                .eq("status", ACTIVE_MEMBER)
                .orderByAsc("joined_at", "user_id");
        if (!isBlank(keyword)) {
            List<String> matchingUserIds = userMapper.selectList(new QueryWrapper<SysUser>()
                            .select("id")
                            .and(condition -> condition.like("name", keyword.trim())
                                    .or().like("account", keyword.trim())))
                    .stream().map(SysUser::getId).toList();
            if (matchingUserIds.isEmpty()) {
                return SaResult.data(toPageEntity(pageNum, pageSize, 0, List.of()));
            }
            query.in("user_id", matchingUserIds);
        }
        IPage<CourseMember> result = memberMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<String> userIds = result.getRecords().stream().map(CourseMember::getUserId).toList();
        List<SysUser> users = userIds.isEmpty() ? List.of() : userMapper.selectBatchIds(userIds);
        List<Member> data = result.getRecords().stream().map(member -> {
            SysUser user = users.stream().filter(item -> item.getId().equals(member.getUserId())).findFirst().orElse(null);
            return new Member(member.getUserId(), user == null ? null : user.getName(), member.getJoinedAt(), member.getStatus());
        }).toList();
        return SaResult.data(toPageEntity(pageNum, pageSize, result.getTotal(), data));
    }

    @Override
    @Transactional
    public SaResult importMembers(String courseId, MultipartFile file) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (file == null || file.isEmpty() || file.getSize() > MAX_IMPORT_BYTES) {
            return CourseResponseCodes.error("请上传不超过 10 MB 的 UTF-8 CSV 文件");
        }
        String csv;
        try {
            csv = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(file.getBytes())).toString();
        } catch (IOException exception) {
            log.warn("Member CSV import rejected: invalid UTF-8, courseId={}", courseId);
            return CourseResponseCodes.error("CSV 文件不是有效的 UTF-8 编码");
        }
        if (!csv.isEmpty() && csv.charAt(0) == '\uFEFF') {
            csv = csv.substring(1);
        }
        List<CsvRecords.Row> rows;
        try {
            rows = CsvRecords.parse(csv);
        } catch (CsvRecords.CsvParseException exception) {
            log.warn("Member CSV import rejected: malformed CSV, courseId={}, line={}",
                    courseId, exception.lineNumber());
            return CourseResponseCodes.error(
                    "CSV 第 " + exception.lineNumber() + " 行格式错误");
        }
        boolean hasHeader = !rows.isEmpty() && !rows.get(0).fields().isEmpty()
                && "account".equalsIgnoreCase(rows.get(0).fields().get(0).trim());
        long nonEmptyDataRows = rows.stream().skip(hasHeader ? 1 : 0)
                .filter(row -> !row.fields().isEmpty() && !row.fields().get(0).isBlank()).count();
        if (nonEmptyDataRows > MAX_IMPORT_ROWS) {
            return CourseResponseCodes.error("单次最多导入 500 行");
        }
        List<ImportError> errors = new ArrayList<>();
        int successCount = 0;
        LocalDateTime now = LocalDateTime.now();
        for (int index = 0; index < rows.size(); index++) {
            CsvRecords.Row row = rows.get(index);
            if (index == 0 && hasHeader) {
                continue;
            }
            String account = row.fields().isEmpty() ? "" : row.fields().get(0).trim();
            if (account.isEmpty()) {
                continue;
            }
            SysUser user = userMapper.selectOne(new QueryWrapper<SysUser>().eq("account", account));
            if (user == null) {
                errors.add(new ImportError(row.lineNumber(), account, "账号不存在"));
                continue;
            }
            if (user.getId().equals(course.getTeacherId())) {
                errors.add(new ImportError(row.lineNumber(), account, "课程负责人不需要导入为成员"));
                continue;
            }
            List<String> roles = authorizationService.rolesFor(user.getId());
            if (!roles.contains("student") || roles.contains("teacher") || roles.contains("admin")) {
                errors.add(new ImportError(row.lineNumber(), account, "仅学生账号可以导入为课程成员"));
                continue;
            }
            CourseMember member = memberMapper.selectOne(new QueryWrapper<CourseMember>()
                    .eq("course_id", courseId)
                    .eq("user_id", user.getId()));
            if (member != null && ACTIVE_MEMBER.equals(member.getStatus())) {
                errors.add(new ImportError(row.lineNumber(), account, "已是课程成员"));
                continue;
            }
            try {
                if (member == null) {
                    member = new CourseMember();
                    member.setCourseId(courseId);
                    member.setUserId(user.getId());
                    member.setStatus(ACTIVE_MEMBER);
                    member.setJoinedAt(now);
                    memberMapper.insert(member);
                } else {
                    memberMapper.update(null, new UpdateWrapper<CourseMember>()
                            .eq("course_id", courseId)
                            .eq("user_id", user.getId())
                            .set("status", ACTIVE_MEMBER)
                            .set("joined_at", now));
                }
                successCount++;
            } catch (DuplicateKeyException exception) {
                errors.add(new ImportError(row.lineNumber(), account, "成员关系已存在"));
            }
        }
        log.info("Member CSV import completed: courseId={}, imported={}, rejected={}",
                courseId, successCount, errors.size());
        return SaResult.data(new ImportResult(successCount, errors));
    }

    @Override
    public SaResult removeMember(String courseId, String userId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        if (!canManage(course)) {
            return forbidden();
        }
        if (course.getTeacherId().equals(userId)) {
            return CourseResponseCodes.error("不能移除课程负责人");
        }
        int affected = memberMapper.update(null, new UpdateWrapper<CourseMember>()
                .eq("course_id", courseId)
                .eq("user_id", userId)
                .eq("status", ACTIVE_MEMBER)
                .set("status", REMOVED_MEMBER));
        return affected == 1 ? SaResult.ok() : CourseResponseCodes.error("有效课程成员不存在");
    }

    @Override
    @Transactional
    public SaResult leaveCourse(String courseId) {
        if (!StpUtil.hasRole("student") || StpUtil.hasRole("teacher") || isAdmin()) {
            return forbidden();
        }
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            return CourseResponseCodes.error("课程不存在");
        }
        String userId = StpUtil.getLoginIdAsString();
        int affected = memberMapper.update(null, new UpdateWrapper<CourseMember>()
                .eq("course_id", courseId)
                .eq("user_id", userId)
                .eq("status", ACTIVE_MEMBER)
                .set("status", REMOVED_MEMBER));
        if (affected != 1) {
            return CourseResponseCodes.error("你不是该课程的有效成员");
        }
        eventPublisher.publishEvent(new UserNotificationEvent(
                course.getTeacherId(), "COURSE_MEMBER_LEFT", "学生退出课程",
                "一名学生已退出课程“" + course.getName() + "”。",
                "/pages/course-members?courseId=" + courseId));
        return SaResult.ok();
    }

    private boolean validCatalogItem(String id, String kind) {
        if (isBlank(id)) return false;
        if ("DEPARTMENT".equals(kind)) {
            return departmentDictionaryMapper.selectCount(
                    new QueryWrapper<com.tshh.classCore.course.entity.DepartmentDictionary>()
                            .eq("id", id.trim()).eq("status", 1)) == 1;
        }
        CatalogItem item = catalogItemMapper.selectOne(new QueryWrapper<CatalogItem>()
                .eq("id", id.trim())
                .eq("kind", kind)
                .eq("status", 1));
        return item != null;
    }

    private boolean validAssessmentMethod(String assessmentMethod) {
        if (isBlank(assessmentMethod)) {
            return true;
        }
        return catalogItemMapper.selectCount(new QueryWrapper<CatalogItem>()
                .eq("kind", "ASSESSMENT_METHOD")
                .eq("name", assessmentMethod.trim())
                .eq("status", 1)) == 1;
    }

    private MajorDictionary findValidMajor(String courseNo, String majorCode, String departmentId) {
        if (isBlank(courseNo) || !courseNo.trim().matches("\\d{6}")
                || isBlank(majorCode) || !majorCode.trim().matches("(\\d{4}|\\d{6})")
                || isBlank(departmentId)) {
            return null;
        }
        String normalizedCode = majorCode.trim();
        String expectedCourseNo = normalizedCode.length() == 4 ? normalizedCode + "00" : normalizedCode;
        if (!expectedCourseNo.equals(courseNo.trim())) {
            return null;
        }
        return majorDictionaryMapper.selectOne(new QueryWrapper<MajorDictionary>()
                .eq("code", normalizedCode)
                .eq("course_no", expectedCourseNo)
                .eq("department_id", departmentId.trim())
                .eq("status", 1)
                .last("LIMIT 1"));
    }

    private MajorClassDictionary findValidClass(String classId, String majorId, boolean activeOnly) {
        if (isBlank(classId) || isBlank(majorId)) {
            return null;
        }
        QueryWrapper<MajorClassDictionary> query = new QueryWrapper<MajorClassDictionary>()
                .eq("id", classId.trim())
                .eq("major_id", majorId.trim());
        if (activeOnly) {
            query.eq("status", 1);
        }
        return majorClassDictionaryMapper.selectOne(query.last("LIMIT 1"));
    }

    private void insertWithGeneratedJoinCode(Course course) {
        for (int attempt = 0; attempt < JOIN_CODE_ATTEMPTS; attempt++) {
            course.setJoinCode(generateJoinCode());
            try {
                if (courseMapper.insert(course) != 1) {
                    throw new IllegalStateException("Failed to create course");
                }
                return;
            } catch (DuplicateKeyException ignored) {
                // Retry a new code when another course claimed the same candidate concurrently.
            }
        }
        throw new IllegalStateException("Failed to generate a unique course join code");
    }

    private String generateJoinCode() {
        StringBuilder code = new StringBuilder(JOIN_CODE_LENGTH);
        for (int index = 0; index < JOIN_CODE_LENGTH; index++) {
            code.append(JOIN_CODE_ALPHABET[SECURE_RANDOM.nextInt(JOIN_CODE_ALPHABET.length)]);
        }
        return code.toString();
    }

    private String findClassNumber(String classId) {
        if (isBlank(classId)) {
            return null;
        }
        MajorClassDictionary classItem = majorClassDictionaryMapper.selectById(classId);
        return classItem == null ? null : classItem.getClassNumber();
    }

    private String classNumber(Course course, Map<String, MajorClassDictionary> classItems) {
        if (course == null || isBlank(course.getClassId())) {
            return null;
        }
        MajorClassDictionary classItem = classItems.get(course.getClassId());
        return classItem == null ? null : classItem.getClassNumber();
    }

    private String validateCourse(Course request) {
        if (request == null || isBlank(request.getName()) || isBlank(request.getSemester())) {
            return "课程名称和学期不能为空";
        }
        if (request.getName().trim().length() > 200 || request.getSemester().trim().length() > 50
                || exceedsLength(request.getAssessmentMethod(), 100)) {
            return "课程字段超出长度限制";
        }
        return null;
    }

    private boolean isTeacherOrAdmin() {
        return StpUtil.hasRole("teacher") || StpUtil.hasRole("admin");
    }

    private boolean canManage(Course course) {
        return isAdmin() || (StpUtil.hasRole("teacher") && isOwner(course));
    }

    private boolean isOwner(Course course) {
        return course != null && StpUtil.getLoginIdAsString().equals(course.getTeacherId());
    }

    private boolean isActiveMember(String courseId) {
        return memberMapper.selectOne(new QueryWrapper<CourseMember>()
                .eq("course_id", courseId)
                .eq("user_id", StpUtil.getLoginIdAsString())
                .eq("status", ACTIVE_MEMBER)
                .last("LIMIT 1")) != null;
    }

    private boolean isAdmin() {
        return StpUtil.hasRole("admin");
    }

    private String normalizeCourseCode(String courseCode) {
        if (isBlank(courseCode)) return null;
        String normalized = courseCode.trim().toUpperCase(java.util.Locale.ROOT);
        return normalized.matches("[2-9A-HJ-NP-Z]{8}") ? normalized : null;
    }

    private SaResult forbidden() {
        return CourseResponseCodes.error("无权执行此操作");
    }

    private List<com.tshh.classCore.course.entity.dto.CourseDtos.Course> toCourseDtos(List<Course> courses) {
        List<String> classIds = courses.stream()
                .map(Course::getClassId)
                .filter(classId -> !isBlank(classId))
                .distinct()
                .toList();
        Map<String, MajorClassDictionary> classItems = classIds.isEmpty()
                ? Map.of()
                : majorClassDictionaryMapper.selectBatchIds(classIds).stream()
                .collect(Collectors.toMap(MajorClassDictionary::getId, Function.identity()));
        List<String> teacherIds = courses.stream()
                .map(Course::getTeacherId)
                .filter(teacherId -> !isBlank(teacherId))
                .distinct()
                .toList();
        Map<String, SysUser> teachers = teacherIds.isEmpty()
                ? Map.of()
                : userMapper.selectBatchIds(teacherIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        return courses.stream().map(course -> {
            MajorClassDictionary classItem = isBlank(course.getClassId())
                    ? null : classItems.get(course.getClassId());
            return toCourseDto(course, classItem == null ? null : classItem.getClassNumber(),
                    teachers.get(course.getTeacherId()), false);
        }).toList();
    }

    private com.tshh.classCore.course.entity.dto.CourseDtos.Course toCourseDto(
            Course course, String classNumber, SysUser teacher, boolean includeJoinCode) {
        return new com.tshh.classCore.course.entity.dto.CourseDtos.Course(
                course.getId(),
                course.getName(),
                course.getCourseNo(),
                course.getMajorCode(),
                course.getClassId(),
                classNumber,
                course.getSemester(),
                course.getDepartmentId(),
                course.getCategoryId(),
                course.getAssessmentMethod(),
                course.getTeacherId(),
                teacher == null || isBlank(teacher.getName()) ? "未设置姓名" : teacher.getName(),
                teacher == null ? null : teacher.getDepartment(),
                teacher == null ? null : teacher.getTitle(),
                teacher == null ? null : teacher.getContact(),
                course.getStatus(),
                includeJoinCode ? course.getJoinCode() : null,
                course.getCreatedAt(),
                course.getReviewReason()
        );
    }

    private SysUser teacher(String teacherId) {
        if (isBlank(teacherId)) {
            return null;
        }
        return userMapper.selectById(teacherId);
    }

    private JoinApplication toApplicationDto(
            CourseJoinApplication application, SysUser user, Course course, String classNumber) {
        return new JoinApplication(
                application.getId(),
                application.getCourseId(),
                course == null ? null : course.getName(),
                classNumber,
                application.getUserId(),
                user == null ? null : user.getName(),
                application.getStatus(),
                application.getReason(),
                application.getCreatedAt(),
                application.getReviewedAt()
        );
    }

    private boolean isValidPage(Long pageNum, Long pageSize) {
        return pageNum != null && pageNum > 0 && pageSize != null
                && pageSize >= 1 && pageSize <= 100 && pageNum <= Long.MAX_VALUE / pageSize;
    }

    private <T> PageEntity<T> toPageEntity(Long pageNum, Long pageSize, long total, List<T> data) {
        PageEntity<T> page = new PageEntity<>();
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setTotal(total);
        page.setData(data);
        return page;
    }

    private boolean exceedsLength(String value, int maxLength) {
        return value != null && value.trim().length() > maxLength;
    }

    private String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
