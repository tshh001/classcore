package com.tshh.auth.config;

import com.tshh.auth.service.UserAuthorizationService;
import com.tshh.classCore.common.event.SystemAuditEvent;
import com.tshh.classCore.common.maintenance.RestoreMaintenanceGuard;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Slf4j
public class ApiPermissionInterceptor implements HandlerInterceptor {
    private static final String WRITE_LEASE_ATTRIBUTE = ApiPermissionInterceptor.class.getName() + ".writeLease";
    private final UserAuthorizationService authorizationService;
    private final RestoreMaintenanceGuard maintenanceGuard;
    private final ApplicationEventPublisher eventPublisher;

    public ApiPermissionInterceptor(UserAuthorizationService authorizationService,
                                    RestoreMaintenanceGuard maintenanceGuard,
                                    ApplicationEventPublisher eventPublisher) {
        this.authorizationService = authorizationService;
        this.maintenanceGuard = maintenanceGuard;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        boolean writeRequest = isWriteRequest(request);
        String permission = ApiPermissionRegistry.permissionFor(request.getMethod(), request.getServletPath());
        if (permission == null) {
            if (writeRequest && !acquireWriteLease(request, response)) return false;
            return true;
        }
        String userId = cn.dev33.satoken.stp.StpUtil.getLoginIdAsString();
        if (authorizationService.hasApiAccessFor(userId, permission)) {
            if (writeRequest && !acquireWriteLease(request, response)) return false;
            return true;
        }
        eventPublisher.publishEvent(new SystemAuditEvent(userId, "AUTHZ_DENIED",
                "API_PERMISSION", permission, "DENIED"));
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":403,\"msg\":\"无接口操作权限\"}");
        return false;
    }

    private boolean acquireWriteLease(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (maintenanceGuard.acquireWrite()) {
            request.setAttribute(WRITE_LEASE_ATTRIBUTE, Boolean.TRUE);
            return true;
        }
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":503,\"msg\":\"系统正在进行数据恢复，暂不接受写入请求\"}");
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception exception) {
        if (!Boolean.TRUE.equals(request.getAttribute(WRITE_LEASE_ATTRIBUTE))) return;
        try {
            maintenanceGuard.releaseWrite();
        } catch (RuntimeException releaseException) {
            log.error("Unable to release API write lease: method={}, path={}",
                    request.getMethod(), request.getServletPath(), releaseException);
        }
    }

    private boolean isWriteRequest(HttpServletRequest request) {
        return !("GET".equalsIgnoreCase(request.getMethod())
                || "HEAD".equalsIgnoreCase(request.getMethod())
                || "OPTIONS".equalsIgnoreCase(request.getMethod()));
    }
}
