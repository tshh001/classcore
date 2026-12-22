package com.tshh.classCore.administration.event;

import com.tshh.classCore.administration.entity.AuditLog;
import com.tshh.classCore.administration.mapper.AuditLogMapper;
import com.tshh.classCore.common.event.SystemAuditEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class SystemAuditEventListener {
    private final AuditLogMapper auditLogMapper;

    @TransactionalEventListener(fallbackExecution = true)
    public void record(SystemAuditEvent event) {
        AuditLog entry = new AuditLog();
        entry.setId(UUID.randomUUID().toString());
        entry.setUserId(event.userId());
        entry.setType(event.type());
        entry.setTargetType(event.targetType());
        entry.setTargetId(event.targetId());
        entry.setResult(event.result());
        entry.setCreatedAt(LocalDateTime.now());
        try {
            if (auditLogMapper.insert(entry) != 1) {
                log.error("System audit event was not persisted: type={}, result={}",
                        event.type(), event.result());
            }
        } catch (DataAccessException exception) {
            log.error("System audit event persistence failed: type={}, result={}",
                    event.type(), event.result(), exception);
        }
    }
}
