package com.tshh.classCore.administration.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tshh.classCore.administration.entity.Backup;
import com.tshh.classCore.administration.entity.SystemOperation;
import com.tshh.classCore.administration.entity.SystemSetting;
import com.tshh.classCore.administration.entity.dto.AdministrationDtos.BackupPolicy;
import com.tshh.classCore.administration.mapper.BackupMapper;
import com.tshh.classCore.administration.mapper.SystemOperationMapper;
import com.tshh.classCore.administration.mapper.SystemSettingMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BackupScheduler {
    private static final String POLICY_KEY = "backup.policy";
    private static final String LAST_EVALUATION_KEY = "backup.scheduler.last-evaluation-at";
    private static final String SCHEDULER_LOCK = "classcore:backup:scheduler";
    private static final String RETENTION_LOCK = "classcore:backup:retention";
    private static final int CLEANUP_BATCH_SIZE = 100;

    private final DataSource dataSource;
    private final BackupMapper backupMapper;
    private final SystemOperationMapper operationMapper;
    private final SystemSettingMapper settingMapper;
    private final BackupJobService backupJobService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelayString = "${classcore.backup.schedule-poll-interval-ms:30000}",
            initialDelayString = "${classcore.backup.schedule-initial-delay-ms:10000}")
    public void scheduleBackupIfDue() {
        withLock(SCHEDULER_LOCK, () -> {
            BackupPolicy policy = readPolicy();
            if (policy == null || !Boolean.TRUE.equals(policy.enabled())) {
                return;
            }

            LocalDateTime now = LocalDateTime.now();
            SystemSetting lastEvaluationSetting = settingMapper.selectById(LAST_EVALUATION_KEY);
            if (lastEvaluationSetting == null) {
                saveSetting(LAST_EVALUATION_KEY, now.toString());
                return;
            }
            String lastEvaluationValue = readJsonString(lastEvaluationSetting.getSettingValue());
            LocalDateTime lastEvaluation = LocalDateTime.parse(lastEvaluationValue);
            if (BackupSchedulingRules.nextDueAt(policy.cron(), lastEvaluation, now) == null) {
                return;
            }

            String backupId = UUID.randomUUID().toString();
            transactionTemplate.executeWithoutResult(status -> {
                LocalDateTime createdAt = LocalDateTime.now();
                Backup backup = new Backup();
                backup.setId(backupId);
                backup.setStatus("PENDING");
                backup.setCreatedAt(createdAt);
                if (backupMapper.insert(backup) != 1) {
                    throw new IllegalStateException("Failed to create scheduled backup record");
                }

                SystemOperation operation = new SystemOperation();
                operation.setId(backupId);
                operation.setType("BACKUP");
                operation.setStatus("PENDING");
                operation.setMessage("定时备份任务已排队");
                operation.setCreatedAt(createdAt);
                if (operationMapper.insert(operation) != 1) {
                    throw new IllegalStateException("Failed to create scheduled backup operation");
                }
                saveSetting(LAST_EVALUATION_KEY, now.toString());
            });

            try {
                backupJobService.createBackup(backupId, backupId);
                log.info("Scheduled backup task accepted: backupId={}, cron={}", backupId, policy.cron());
            } catch (TaskRejectedException exception) {
                markBackupFailed(backupId);
                log.error("Backup executor rejected scheduled task: backupId={}", backupId, exception);
            }
        });
    }

    @Scheduled(fixedDelayString = "${classcore.backup.retention-poll-interval-ms:3600000}",
            initialDelayString = "${classcore.backup.retention-initial-delay-ms:120000}")
    public void removeBackupsBeyondRetention() {
        withLock(RETENTION_LOCK, () -> {
            BackupPolicy policy = readPolicy();
            int retentionCount = policy == null || policy.retentionCount() == null
                    ? 7 : policy.retentionCount();
            if (retentionCount < 1 || retentionCount > 100) {
                throw new IllegalStateException("Backup retention count must be between 1 and 100");
            }
            while (true) {
                RetentionBatch batch = transactionTemplate.execute(status -> {
                    List<Backup> obsolete = backupMapper.selectList(
                            new QueryWrapper<Backup>().eq("status", "SUCCEEDED")
                                    .orderByDesc("created_at", "id")
                                    .last("LIMIT " + retentionCount + ", " + CLEANUP_BATCH_SIZE + " FOR UPDATE"));
                    if (obsolete.isEmpty()) {
                        return new RetentionBatch(true, false, List.of());
                    }
                    if (hasActiveRestore()) {
                        return new RetentionBatch(false, true, List.of());
                    }

                    List<String> deletedKeys = new ArrayList<>();
                    for (Backup backup : obsolete) {
                        if (backupMapper.deleteById(backup.getId()) == 1) {
                            if (backup.getStorageKey() != null) {
                                deletedKeys.add(backup.getStorageKey());
                            }
                        }
                    }
                    return new RetentionBatch(false, false, deletedKeys);
                });
                if (batch == null) {
                    throw new IllegalStateException("Backup retention transaction returned no result");
                }
                if (batch.deferred()) {
                    log.info("Backup retention cleanup deferred while a restore operation is active");
                    return;
                }
                if (batch.complete()) {
                    return;
                }
                batch.storageKeys().forEach(backupJobService::deleteBackupArtifact);
                log.info("Removed {} expired backup artifacts", batch.storageKeys().size());
            }
        });
    }

    private record RetentionBatch(boolean complete, boolean deferred, List<String> storageKeys) {
    }

    private BackupPolicy readPolicy() {
        SystemSetting setting = settingMapper.selectById(POLICY_KEY);
        if (setting == null) {
            return null;
        }
        try {
            return objectMapper.readValue(setting.getSettingValue(), BackupPolicy.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored backup policy is invalid", exception);
        }
    }

    private String readJsonString(String value) {
        try {
            return objectMapper.readValue(value, String.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored backup scheduler timestamp is invalid", exception);
        }
    }

    private void saveSetting(String key, String value) {
        SystemSetting setting = new SystemSetting();
        setting.setSettingKey(key);
        try {
            setting.setSettingValue(objectMapper.writeValueAsString(value));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize backup scheduler timestamp", exception);
        }
        if (settingMapper.selectById(key) == null) {
            if (settingMapper.insert(setting) != 1) {
                throw new IllegalStateException("Failed to save backup scheduler timestamp");
            }
        } else if (settingMapper.updateById(setting) != 1) {
            throw new IllegalStateException("Failed to update backup scheduler timestamp");
        }
    }

    private boolean hasActiveRestore() {
        return operationMapper.selectCount(new QueryWrapper<SystemOperation>()
                .eq("type", "RESTORE").in("status", "PENDING", "IN_PROGRESS")) > 0;
    }

    private void markBackupFailed(String backupId) {
        transactionTemplate.executeWithoutResult(status -> {
            backupMapper.update(null, new UpdateWrapper<Backup>().eq("id", backupId)
                    .set("status", "FAILED").set("completed_at", LocalDateTime.now()));
            operationMapper.update(null, new UpdateWrapper<SystemOperation>().eq("id", backupId)
                    .set("status", "FAILED").set("message", "备份任务队列已满，请稍后重试")
                    .set("completed_at", LocalDateTime.now()));
        });
    }

    private void withLock(String lockName, Runnable action) {
        try (Connection connection = dataSource.getConnection()) {
            if (!acquireLock(connection, lockName)) {
                return;
            }
            try {
                action.run();
            } finally {
                releaseLock(connection, lockName);
            }
        } catch (Exception exception) {
            log.error("Backup scheduler task failed: lock={}", lockName, exception);
        }
    }

    private boolean acquireLock(Connection connection, String lockName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT GET_LOCK(?, 0)")) {
            statement.setString(1, lockName);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) == 1;
            }
        }
    }

    private void releaseLock(Connection connection, String lockName) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
            statement.setString(1, lockName);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next() && result.getObject(1) == null) {
                    log.warn("Backup scheduler lock was not held when release was attempted: lock={}", lockName);
                }
            }
        } catch (SQLException exception) {
            log.error("Failed to release backup scheduler lock: lock={}", lockName, exception);
        }
    }
}
