package com.tshh.auth.config;

import cn.dev33.satoken.stp.StpUtil;
import com.tshh.auth.service.UserAuthorizationService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiPermissionInterceptorTest {

    @Test
    void deniesMappedOperationWhenRoleHasNoPermission() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(authorizationService);
        MockHttpServletRequest request = request("GET", "/courses/42/members");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authorizationService.hasApiAccessFor("teacher-1", "course.members.read")).thenReturn(false);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-1");

            assertFalse(interceptor.preHandle(request, response, new Object()));
        }

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("无接口操作权限"));
    }

    @Test
    void allowsAdminWithoutRolePermissionAssignment() throws Exception {
        UserAuthorizationService authorizationService = mock(UserAuthorizationService.class);
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(authorizationService);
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
        ApiPermissionInterceptor interceptor = new ApiPermissionInterceptor(authorizationService);
        when(authorizationService.hasApiAccessFor("teacher-1", "course.read")).thenReturn(true);

        try (var stpUtil = mockStatic(StpUtil.class)) {
            stpUtil.when(StpUtil::getLoginIdAsString).thenReturn("teacher-1");

            assertTrue(interceptor.preHandle(request("GET", "/courses"), new MockHttpServletResponse(),
                    new Object()));
        }
    }

    private MockHttpServletRequest request(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setServletPath(path);
        return request;
    }
}
