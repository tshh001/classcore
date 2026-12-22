package com.tshh.classCore.common.event;

public record SystemAuditEvent(String userId, String type, String targetType, String targetId, String result) {
}
