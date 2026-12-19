package com.tshh.auth.service.impl;

import com.tshh.auth.entity.SysRole;
import com.tshh.auth.entity.SysUser;
import com.tshh.auth.entity.SysUserRole;
import com.tshh.auth.entity.dto.UserDto;
import com.tshh.auth.entity.dto.AdminBootstrapRequest;
import com.tshh.auth.mapper.SysRoleMapper;
import com.tshh.auth.mapper.SysUserMapper;
import com.tshh.auth.mapper.SysUserRoleMapper;
import com.tshh.auth.mapper.ProfileCatalogMapper;
import com.tshh.auth.service.CaptchaService;
import com.tshh.classCore.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private CaptchaService captchaService;
    @Mock
    private SysUserMapper sysUserMapper;
    @Mock
    private SysRoleMapper sysRoleMapper;
    @Mock
    private SysUserRoleMapper sysUserRoleMapper;
    @Mock
    private ProfileCatalogMapper profileCatalogMapper;
    @Mock
    private PasswordEncoder passwordEncoder;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(
                captchaService, sysUserMapper, sysRoleMapper, sysUserRoleMapper,
                profileCatalogMapper, passwordEncoder);
    }

    @Test
    void registrationDefaultsToStudentWhenRoleIsOmitted() throws NoSuchMethodException {
        stubRegistrationChecks();
        stubRole("student", "student-role");

        registerAndAssertRole(null, "student-role");
        assertNotNull(UserServiceImpl.class.getMethod("registerUser", UserDto.class)
                .getAnnotation(Transactional.class));
    }

    @Test
    void registrationAssignsTeacherRoleWhenSelected() {
        stubRegistrationChecks();
        stubRole("teacher", "teacher-role");

        registerAndAssertRole("teacher", "teacher-role");
    }

    @Test
    void registrationStoresDepartmentTitleAndStudentClassFromOptionalFields() {
        stubRegistrationChecks();
        stubRole("teacher", "teacher-role");
        when(profileCatalogMapper.findEnabledDepartmentId("计算机学院")).thenReturn("department-id");
        when(profileCatalogMapper.findDepartmentName("department-id")).thenReturn("计算机学院");
        when(profileCatalogMapper.countEnabledItem("TITLE", "讲师")).thenReturn(1);

        userService.registerUser(new UserDto(
                "new-teacher", "password123", "captcha-key", "1234",
                "teacher", "计算机学院", "讲师", null));

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserMapper).insert(userCaptor.capture());
        assertEquals("计算机学院", userCaptor.getValue().getDepartment());
        assertEquals("讲师", userCaptor.getValue().getTitle());
        assertNull(userCaptor.getValue().getClassName());
    }

    @Test
    void studentRegistrationStoresMajorAndClassNumberFromSelectedDepartment() {
        stubRegistrationChecks();
        stubRole("student", "student-role");
        when(profileCatalogMapper.findEnabledDepartmentName("department-id")).thenReturn("计算机学院");
        when(profileCatalogMapper.findEnabledMajorName("major-id", "department-id")).thenReturn("软件工程");
        when(profileCatalogMapper.findEnabledClassId("major-id", "02")).thenReturn("class-id");

        userService.registerUser(new UserDto(
                "new-student", "password123", "captcha-key", "1234",
                "student", null, null, null, "department-id", "major-id", "02"));

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserMapper).insert(userCaptor.capture());
        assertEquals("department-id", userCaptor.getValue().getDepartmentId());
        assertEquals("major-id", userCaptor.getValue().getMajorId());
        assertEquals("class-id", userCaptor.getValue().getClassId());
        assertEquals("02", userCaptor.getValue().getClassNumber());
        assertEquals("软件工程 02班", userCaptor.getValue().getClassName());
    }

    @Test
    void studentRegistrationStoresOnlyAClassBelongingToTheSelectedMajor() {
        stubRegistrationChecks();
        stubRole("student", "student-role");
        when(profileCatalogMapper.findEnabledDepartmentName("department-id")).thenReturn("计算机学院");
        when(profileCatalogMapper.findEnabledMajorName("major-id", "department-id")).thenReturn("软件工程");
        when(profileCatalogMapper.findEnabledClassNumber("class-id", "major-id")).thenReturn("02");

        userService.registerUser(new UserDto(
                "new-student", "password123", "captcha-key", "1234",
                "student", null, null, null, "department-id", "major-id", null, "class-id"));

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserMapper).insert(userCaptor.capture());
        assertEquals("class-id", userCaptor.getValue().getClassId());
        assertEquals("02", userCaptor.getValue().getClassNumber());
    }

    @Test
    void studentRegistrationRejectsAClassFromAnotherMajor() {
        when(profileCatalogMapper.findEnabledDepartmentName("department-id")).thenReturn("计算机学院");
        when(profileCatalogMapper.findEnabledMajorName("major-id", "department-id")).thenReturn("软件工程");
        when(profileCatalogMapper.findEnabledClassNumber("other-class-id", "major-id")).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.registerUser(new UserDto(
                        "new-student", "password123", "captcha-key", "1234",
                        "student", null, null, null, "department-id", "major-id", null, "other-class-id")));

        assertEquals("所选班级不属于该专业或已停用", exception.getMessage());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    void studentRegistrationRejectsMajorOutsideSelectedDepartment() {
        when(profileCatalogMapper.findEnabledDepartmentName("department-id")).thenReturn("计算机学院");
        when(profileCatalogMapper.findEnabledMajorName("major-id", "department-id")).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.registerUser(new UserDto(
                        "new-student", "password123", "captcha-key", "1234",
                        "student", null, null, null, "department-id", "major-id", "02")));

        assertEquals("专业不属于所选学院或已停用", exception.getMessage());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    void registrationRejectsTitlesNotInTheDatabaseCatalog() {
        when(profileCatalogMapper.countEnabledItem("TITLE", "教授")).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.registerUser(new UserDto(
                        "new-teacher", "password123", "captcha-key", "1234",
                        "teacher", null, "教授", null)));

        assertEquals("职称目录项无效或已停用", exception.getMessage());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    void publicRegistrationCannotAssignAdminRole() {
        BusinessException exception = assertThrows(
                BusinessException.class, () -> userService.registerUser(registrationRequest("admin")));

        assertEquals("自助注册仅支持学生或教师角色", exception.getMessage());
        verify(sysRoleMapper, never()).selectOne(any());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
        verify(sysUserRoleMapper, never()).insert(any(SysUserRole.class));
    }

    @Test
    void bootstrapCreatesTheOnlyAdministratorAtomically() throws NoSuchMethodException {
        String token = "12345678901234567890123456789012";
        ReflectionTestUtils.setField(userService, "adminBootstrapToken", token);
        when(sysUserMapper.selectCount(null)).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(sysUserMapper.insert(any(SysUser.class))).thenReturn(1);
        when(sysUserRoleMapper.insert(any(SysUserRole.class))).thenReturn(1);
        stubRole("admin", "admin-role");

        userService.bootstrapAdmin(new AdminBootstrapRequest("first-admin", "password123"), token);

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        ArgumentCaptor<SysUserRole> roleCaptor = ArgumentCaptor.forClass(SysUserRole.class);
        verify(sysUserMapper).insert(userCaptor.capture());
        verify(sysUserRoleMapper).insert(roleCaptor.capture());
        assertEquals("first-admin", userCaptor.getValue().getAccount());
        assertEquals("admin-role", roleCaptor.getValue().getRoleId());
        Transactional transaction = UserServiceImpl.class
                .getMethod("bootstrapAdmin", AdminBootstrapRequest.class, String.class)
                .getAnnotation(Transactional.class);
        assertNotNull(transaction);
        assertEquals(org.springframework.transaction.annotation.Isolation.SERIALIZABLE, transaction.isolation());
    }

    @Test
    void bootstrapRejectsInvalidTokenWithoutInspectingUsers() {
        ReflectionTestUtils.setField(userService, "adminBootstrapToken",
                "12345678901234567890123456789012");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.bootstrapAdmin(
                        new AdminBootstrapRequest("first-admin", "password123"), "wrong-token"));

        assertEquals("管理员引导不可用", exception.getMessage());
        verify(sysUserMapper, never()).selectCount(any());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
    }

    @Test
    void bootstrapRejectsWhenAnyUserAlreadyExists() {
        String token = "12345678901234567890123456789012";
        ReflectionTestUtils.setField(userService, "adminBootstrapToken", token);
        when(sysUserMapper.selectCount(null)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.bootstrapAdmin(
                        new AdminBootstrapRequest("first-admin", "password123"), token));

        assertEquals("管理员引导不可用", exception.getMessage());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
        verify(sysUserRoleMapper, never()).insert(any(SysUserRole.class));
    }

    @Test
    void missingSelectedRoleFailsWithoutCreatingAUser() {
        when(captchaService.verifyAndConsume("captcha-key", "1234")).thenReturn(true);
        when(sysUserMapper.selectCount(any())).thenReturn(0L);
        when(sysRoleMapper.selectOne(any())).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> userService.registerUser(registrationRequest("teacher")));

        assertEquals("系统未配置所选注册角色，无法完成注册", exception.getMessage());
        verify(sysUserMapper, never()).insert(any(SysUser.class));
        verify(sysUserRoleMapper, never()).insert(any(SysUserRole.class));
    }

    @Test
    void roleAssignmentFailureFailsRegistration() {
        when(captchaService.verifyAndConsume("captcha-key", "1234")).thenReturn(true);
        when(sysUserMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(sysUserMapper.insert(any(SysUser.class))).thenReturn(1);
        when(sysUserRoleMapper.insert(any(SysUserRole.class))).thenReturn(0);
        stubRole("teacher", "teacher-role");

        assertThrows(IllegalStateException.class,
                () -> userService.registerUser(registrationRequest("teacher")));
        verify(sysUserMapper).insert(any(SysUser.class));
        verify(sysUserRoleMapper).insert(any(SysUserRole.class));
    }

    private void stubRegistrationChecks() {
        when(captchaService.verifyAndConsume("captcha-key", "1234")).thenReturn(true);
        when(sysUserMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(sysUserMapper.insert(any(SysUser.class))).thenReturn(1);
        when(sysUserRoleMapper.insert(any(SysUserRole.class))).thenReturn(1);
    }

    private void stubRole(String code, String id) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setCode(code);
        when(sysRoleMapper.selectOne(any())).thenReturn(role);
    }

    private void registerAndAssertRole(String requestedRole, String expectedRoleId) {
        userService.registerUser(registrationRequest(requestedRole));

        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        ArgumentCaptor<SysUserRole> roleCaptor = ArgumentCaptor.forClass(SysUserRole.class);
        verify(sysUserMapper).insert(userCaptor.capture());
        verify(sysUserRoleMapper).insert(roleCaptor.capture());
        assertEquals(userCaptor.getValue().getId(), roleCaptor.getValue().getUserId());
        assertEquals(expectedRoleId, roleCaptor.getValue().getRoleId());
    }

    private UserDto registrationRequest(String roleCode) {
        return new UserDto("new-user", "password123", "captcha-key", "1234", roleCode, null, null, null);
    }
}
