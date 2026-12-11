package com.tshh.classCore.common.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.util.SaResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.common.result.ResponseCodes;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void notLoggedInUsesSaTokenResponse() throws Exception {
        SaResult result = handler.handleNotLogin(new NotLoginException("请先登录", "login", "not-token"));
        JsonNode json = new ObjectMapper().valueToTree(result);

        assertEquals(ResponseCodes.UNAUTHENTICATED, json.get("code").asInt());
        assertEquals("请先登录", json.get("msg").asText());
        assertTrue(json.has("data"));
        assertFalse(json.has("message"));
    }

    @Test
    void permissionAndRoleFailuresAreNotInternalErrors() {
        assertEquals(ResponseCodes.FORBIDDEN, handler.handleNotPermission(new NotPermissionException("course:read")).getCode());
        assertEquals(ResponseCodes.FORBIDDEN, handler.handleNotPermission(new NotRoleException("teacher")).getCode());
    }

    @Test
    void notImplementedRetainsHttp501AndSaResultFormat() {
        ResponseEntity<SaResult> response = handler.handleNotImplemented(new FeatureNotImplementedException());

        assertEquals(HttpStatus.NOT_IMPLEMENTED, response.getStatusCode());
        assertEquals(ResponseCodes.NOT_IMPLEMENTED, response.getBody().getCode());
        assertEquals("功能尚未实现", response.getBody().getMsg());
    }

    @Test
    void businessExceptionPreservesItsCodeAndMessage() {
        SaResult result = handler.handleBusinessException(new BusinessException(1234, "业务错误"));

        assertEquals(1234, result.getCode());
        assertEquals("业务错误", result.getMsg());
    }
}
