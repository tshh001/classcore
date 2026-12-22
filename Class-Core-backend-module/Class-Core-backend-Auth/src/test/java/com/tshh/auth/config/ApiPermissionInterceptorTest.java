package com.tshh.auth.config;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.classCore.common.event.SystemAuditEvent;
import com.tshh.classCore.common.maintenance.RestoreMaintenanceGuard;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiPermissionInterceptorTest {

    @Test
    void deniesMappedOperationWhenRoleHasNoPermission() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                authorizationService, mock(RestoreMaintenanceGuard.class), eventPublisher);
        MockHttpServletRequest request = request("GET", "/courses/42/members");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authorizationService.hasApiAccessFor("teacher-1", "course.members.read")).thenReturn(false);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-1");

            assertFalse(interceptor.preHandle(request, response, new Object()));
        }

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("无接口操作权限"));
        verify(eventPublisher).publishEvent(new SystemAuditEvent("teacher-1", "AUTHZ_DENIED",
                "API_PERMISSION", "course.members.read", "DENIED"));
    }

    @Test
    void allowsAdminWithoutRolePermissionAssignment() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                authorizationService, mock(RestoreMaintenanceGuard.class), mock(ApplicationEventPublisher.class));
        when(authorizationService.hasApiAccessFor("admin-1", "course.members.read")).thenReturn(true);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("admin-1");

            assertTrue(interceptor.preHandle(request("GET", "/courses/42/members"),
                    new MockHttpServletResponse(), new Object()));
        }

        verify(authorizationService).hasApiAccessFor("admin-1", "course.members.read");
    }

    @Test
    void allowsRoleWithTheMappedPermission() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                authorizationService, mock(RestoreMaintenanceGuard.class), mock(ApplicationEventPublisher.class));
        when(authorizationService.hasApiAccessFor("teacher-1", "course.read")).thenReturn(true);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-1");

            assertTrue(interceptor.preHandle(request("GET", "/courses"), new MockHttpServletResponse(),
                    new Object()));
        }
    }

    @Test
    void rejectsAuthorizedWritesDuringRestoreMaintenance() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        RestoreMaintenanceGuard maintenanceGuard = mock(RestoreMaintenanceGuard.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                authorizationService, maintenanceGuard, mock(ApplicationEventPublisher.class));
        MockHttpServletRequest request = request("POST", "/courses");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authorizationService.hasApiAccessFor("teacher-1", "course.create")).thenReturn(true);
        when(maintenanceGuard.acquireWrite()).thenReturn(false);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-1");

            assertFalse(interceptor.preHandle(request, response, new Object()));
        }

        assertEquals(503, response.getStatus());
        assertTrue(response.getContentAsString().contains("数据恢复"));
        verify(maintenanceGuard).acquireWrite();
        verify(maintenanceGuard, never()).releaseWrite();
    }

    @Test
    void releasesWriteLeaseAfterMappedMutationCompletes() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        RestoreMaintenanceGuard maintenanceGuard = mock(RestoreMaintenanceGuard.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                authorizationService, maintenanceGuard, mock(ApplicationEventPublisher.class));
        MockHttpServletRequest request = request("POST", "/courses");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authorizationService.hasApiAccessFor("teacher-1", "course.create")).thenReturn(true);
        when(maintenanceGuard.acquireWrite()).thenReturn(true);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-1");

            assertTrue(interceptor.preHandle(request, response, new Object()));
        }
        interceptor.afterCompletion(request, response, new Object(), null);

        verify(maintenanceGuard).releaseWrite();
    }

    @Test
    void protectsUnmappedMutationEndpointsDuringRestore() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        RestoreMaintenanceGuard maintenanceGuard = mock(RestoreMaintenanceGuard.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                authorizationService, maintenanceGuard, mock(ApplicationEventPublisher.class));
        MockHttpServletRequest request = request("POST", "/admin/backups/backup-1/restore");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(maintenanceGuard.acquireWrite()).thenReturn(false);

        assertFalse(interceptor.preHandle(request, response, new Object()));

        assertEquals(503, response.getStatus());
        verify(maintenanceGuard).acquireWrite();
        verify(authorizationService, never()).hasApiAccessFor(any(), any());
    }

    @Test
    void leasesUnmappedMutationUntilRequestCompletes() throws Exception {
        RestoreMaintenanceGuard maintenanceGuard = mock(RestoreMaintenanceGuard.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(
                mock(UserAuthorizationService.class), maintenanceGuard, mock(ApplicationEventPublisher.class));
        MockHttpServletRequest request = request("POST", "/auth/logout");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(maintenanceGuard.acquireWrite()).thenReturn(true);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        interceptor.afterCompletion(request, response, new Object(), null);

        verify(maintenanceGuard).acquireWrite();
        verify(maintenanceGuard).releaseWrite();
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setServletPath(path);
        return request;
    }
}
