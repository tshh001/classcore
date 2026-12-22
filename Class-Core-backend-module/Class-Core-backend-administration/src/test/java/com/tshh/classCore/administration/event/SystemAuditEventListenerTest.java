package com.tshh.classCore.administration.event;

import com.tshh.classCore.administration.entity.AuditLog;
import com.tshh.classCore.administration.mapper.AuditLogMapper;
import com.tshh.classCore.common.event.SystemAuditEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SystemAuditEventListenerTest {

    @Test
    void persistsAuthenticationAndAuthorizationEvents() {
        AuditLogMapper mapper = mock(AuditLogMapper.class);
        when(mapper.insert(any(AuditLog.class))).thenReturn(1);
        SystemAuditEventListener listener = new SystemAuditEventListener(mapper);

        listener.record(new SystemAuditEvent("user-1", "AUTHZ_DENIED",
                "API_PERMISSION", "course.manage", "DENIED"));

        ArgumentCaptor<AuditLog> entryCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(mapper).insert(entryCaptor.capture());
        assertEquals("user-1", entryCaptor.getValue().getUserId());
        assertEquals("AUTHZ_DENIED", entryCaptor.getValue().getType());
        assertEquals("course.manage", entryCaptor.getValue().getTargetId());
        assertEquals("DENIED", entryCaptor.getValue().getResult());
    }
}
