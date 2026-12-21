package com.tshh.auth.config;

import com.tshh.auth.service.UserAuthorizationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class ApiPermissionInterceptor implements HandlerInterceptor {
    private final UserAuthorizationService authorizationService;

    public ApiPermissionInterceptor(UserAuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String permission = ApiPermissionRegistry.permissionFor(request.getMethod(), request.getServletPath());
        if (permission == null) {
            return true;
        }
        String userId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsString();
        if (authorizationService.hasApiAccessFor(userId, permission)) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":403,\"msg\":\"无接口操作权限\"}");
        return false;
    }
}
