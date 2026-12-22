package com.tshh.classCore.administration.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.tshh.classCore.administration.entity.Backup;
import com.tshh.classCore.administration.entity.SystemOperation;
import com.tshh.classCore.administration.mapper.BackupMapper;
import com.tshh.classCore.administration.mapper.SystemOperationMapper;
import com.tshh.classCore.common.maintenance.RestoreMaintenanceGuard;
import com.tshh.classCore.common.storage.LocalStorageDirectories;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
public class BackupJobService {
    private static final Duration PROCESS_TIMEOUT = Duration.ofMinutes(30);
    private final BackupMapper backupMapper;
    private final SystemOperationMapper operationMapper;
    private final RestoreMaintenanceGuard maintenanceGuard;
    private final Environment environment;
    private final Path backupRoot;
    private final Path materialRoot;
    private final String mysqlClient;
    private final String dumpClient;

    public BackupJobService(BackupMapper backupMapper, SystemOperationMapper operationMapper,
                            RestoreMaintenanceGuard maintenanceGuard,
                            Environment environment,
                            @Value("${classcore.storage.root:./resource}") String storageDirectory,
                            @Value("mysql") String mysqlClient,
                            @Value("mysqldump") String dumpClient) {
        this.backupMapper = backupMapper;
        this.operationMapper = operationMapper;
        this.maintenanceGuard = maintenanceGuard;
        this.environment = environment;
        LocalStorageDirectories storageDirectories = new LocalStorageDirectories(storageDirectory);
        this.backupRoot = storageDirectories.backups();
        this.materialRoot = storageDirectories.materials();
        if (this.backupRoot.getParent() == null || this.materialRoot.getParent() == null
                || this.backupRoot.startsWith(this.materialRoot)
                || this.materialRoot.startsWith(this.backupRoot)) {
            throw new IllegalArgumentException("Backup and material directories must not overlap");
        }
        this.mysqlClient = mysqlClient;
        this.dumpClient = dumpClient;
    }

    @Async("backupTaskExecutor")
    public void createBackup(String backupId, String operationId) {
        Path sqlFile = null;
        Path archive = backupPath(backupId);
        try {
            markOperation(operationId, "IN_PROGRESS", "备份正在执行");
            Files.createDirectories(backupRoot);
            sqlFile = Files.createTempFile(backupRoot, "classcore-", ".sql");
            execute(databaseCommand(dumpClient, true), null, sqlFile);
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
                addFile(zip, sqlFile, "database.sql");
                addMaterialFiles(zip);
            }
            backupMapper.update(null, new UpdateWrapper<Backup>().eq("id", backupId)
                    .set("status", "SUCCEEDED").set("storage_key", archive.getFileName().toString())
                    .set("completed_at", LocalDateTime.now()));
            markOperation(operationId, "SUCCEEDED", "数据库与课程资料备份完成");
            log.info("Database and materials backup completed: backupId={}", backupId);
        } catch (Exception exception) {
            deleteQuietly(archive);
            try {
                failBackup(backupId, operationId, exception);
            } finally {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
            }
        } finally {
            if (sqlFile != null) {
                deleteQuietly(sqlFile);
            }
        }
    }

    @Async("backupTaskExecutor")
    public void restoreBackup(String backupId, String storageKey, String operationId) {
        Path archive = null;
        Path sqlFile = null;
        Path rollbackSql = null;
        Path staging = null;
        Path previous = materialRoot.resolveSibling(materialRoot.getFileName() + ".restore-" + UUID.randomUUID());
        boolean materialSwapped = false;
        boolean previousMoved = false;
        boolean restoreCompleted = false;
        boolean databaseRestoreStarted = false;
        boolean rollbackFailed = false;
        try {
            markOperation(operationId, "IN_PROGRESS", "备份恢复正在执行");
            maintenanceGuard.awaitWritesDrained(operationId, PROCESS_TIMEOUT);
            archive = backupPath(storageKey);
            Files.createDirectories(backupRoot);
            Files.createDirectories(materialRoot.getParent());
            sqlFile = Files.createTempFile(backupRoot, "classcore-restore-", ".sql");
            staging = Files.createTempDirectory(materialRoot.getParent(), "classcore-materials-restore-");
            extractArchive(archive, sqlFile, staging);

            rollbackSql = Files.createTempFile(backupRoot, "classcore-before-restore-", ".sql");
            execute(databaseCommand(dumpClient, true), null, rollbackSql);

            if (Files.exists(materialRoot)) {
                moveDirectory(materialRoot, previous);
                previousMoved = true;
            }
            moveDirectory(staging, materialRoot);
            materialSwapped = true;
            databaseRestoreStarted = true;
            execute(databaseCommand(mysqlClient, false), sqlFile, null);

            markOperation(operationId, "SUCCEEDED", "数据库与课程资料恢复完成");
            restoreCompleted = true;
            log.info("Backup restore completed: backupId={}, operationId={}", backupId, operationId);
        } catch (Exception exception) {
            if (databaseRestoreStarted && rollbackSql != null && Files.exists(rollbackSql)) {
                try {
                    execute(databaseCommand(mysqlClient, false), rollbackSql, null);
                } catch (Exception rollbackException) {
                    rollbackFailed = true;
                    log.error("Database rollback after restore failure also failed: backupId={}", backupId,
                            rollbackException);
                }
            }
            if (previousMoved || materialSwapped) {
                try {
                    deleteTree(materialRoot);
                    if (previousMoved && Files.exists(previous)) {
                        moveDirectory(previous, materialRoot);
                    }
                } catch (Exception rollbackException) {
                    rollbackFailed = true;
                    log.error("Material rollback after restore failure also failed: backupId={}", backupId,
                            rollbackException);
                }
            }
            try {
                failOperation(operationId, exception, rollbackFailed);
            } finally {
                if (exception instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
            }
        } finally {
            deleteQuietly(sqlFile);
            deleteQuietly(rollbackSql);
            deleteQuietly(staging);
            if (restoreCompleted && previousMoved) {
                deleteQuietly(previous);
            }
            if (!rollbackFailed) {
                try {
                    maintenanceGuard.endMaintenance(operationId);
                } catch (RuntimeException exception) {
                    log.error("Restore maintenance lock could not be released: operationId={}",
                            operationId, exception);
                    markOperation(operationId, "FAILED",
                            "恢复已停止，但系统写保护未能释放，请联系运维人员");
                    throw exception;
                }
            } else {
                log.error("Restore maintenance lock remains enabled after an unsuccessful rollback: "
                        + "operationId={}", operationId);
            }
        }
    }

    public void deleteBackupArtifact(String storageKey) {
        try {
            Path artifact = backupPath(storageKey);
            if (Files.exists(artifact, LinkOption.NOFOLLOW_LINKS)) {
                deleteQuietly(artifact);
            }
        } catch (IllegalArgumentException exception) {
            log.error("Refusing to delete backup with invalid storage key", exception);
        }
    }

    private void addMaterialFiles(ZipOutputStream zip) throws IOException {
        if (!Files.isDirectory(materialRoot)) {
            return;
        }
        try (var paths = Files.walk(materialRoot)) {
            for (Path path : paths.filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)).toList()) {
                Path realPath = path.toRealPath(LinkOption.NOFOLLOW_LINKS);
                if (!realPath.startsWith(materialRoot)) {
                    throw new IOException("Material file escapes configured storage directory");
                }
                String name = "materials/" + materialRoot.relativize(path).toString().replace('\\', '/');
                addFile(zip, path, name);
            }
        }
    }

    private void extractArchive(Path archive, Path sqlFile, Path staging) throws IOException {
        boolean foundDatabase = false;
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if ("database.sql".equals(name)) {
                    if (foundDatabase || entry.isDirectory()) {
                        throw new IOException("Invalid backup archive");
                    }
                    Files.copy(zip, sqlFile, StandardCopyOption.REPLACE_EXISTING);
                    foundDatabase = true;
                } else if (name.startsWith("materials/")) {
                    Path relative = Path.of(name.substring("materials/".length())).normalize();
                    if (relative.isAbsolute() || relative.startsWith("..")) {
                        throw new IOException("Invalid material path in backup archive");
                    }
                    if (!relative.toString().isEmpty()) {
                        Path target = staging.resolve(relative).normalize();
                        if (!target.startsWith(staging)) {
                            throw new IOException("Invalid material path in backup archive");
                        }
                        if (entry.isDirectory()) {
                            Files.createDirectories(target);
                        } else {
                            Files.createDirectories(target.getParent());
                            Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                } else {
                    throw new IOException("Unexpected entry in backup archive");
                }
                zip.closeEntry();
            }
        }
        if (!foundDatabase) {
            throw new IOException("Backup archive does not contain a database dump");
        }
    }

    private DatabaseCommand databaseCommand(String executable, boolean dump) {
        String url = environment.getProperty("spring.datasource.url");
        String username = environment.getProperty("spring.datasource.username");
        String password = environment.getProperty("spring.datasource.password", "");
        if (url == null || username == null || username.isBlank()) {
            throw new IllegalStateException("Database connection settings are incomplete");
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(
                "^jdbc:mysql://([^/:?#]+)(?::([0-9]+))?/([^?;]+)").matcher(url);
        if (!matcher.find()) {
            throw new IllegalStateException("Backup supports MySQL JDBC URLs only");
        }
        String host = matcher.group(1);
        String port = matcher.group(2) == null ? "3306" : matcher.group(2);
        String database = matcher.group(3);
        List<String> command = new ArrayList<>(List.of(executable,
                "--host=" + host, "--port=" + port, "--user=" + username,
                "--default-character-set=utf8mb4"));
        if (dump) {
            command.addAll(List.of("--single-transaction", "--routines", "--triggers", "--events",
                    "--hex-blob", "--ignore-table=" + database + ".system_maintenance",
                    "--ignore-table=" + database + ".system_operation",
                    "--ignore-table=" + database + ".audit_log", "--databases", database));
        } else {
            command.addAll(List.of("--database", database));
        }
        return new DatabaseCommand(List.copyOf(command), password);
    }

    private void execute(DatabaseCommand configuredCommand, Path input, Path output) throws IOException,
            InterruptedException {
        Path errorLog = Files.createTempFile(backupRoot, "classcore-client-", ".log");
        try {
            ProcessBuilder builder = new ProcessBuilder(configuredCommand.arguments()).redirectError(errorLog.toFile());
            if (input != null) {
                builder.redirectInput(input.toFile());
            }
            if (output != null) {
                builder.redirectOutput(output.toFile());
            }
            builder.environment().put("MYSQL_PWD", configuredCommand.password());
            Process process = builder.start();
            try {
                if (!process.waitFor(PROCESS_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly();
                    throw new IOException("Database client timed out");
                }
            } catch (InterruptedException exception) {
                process.destroyForcibly();
                throw exception;
            }

            if (process.exitValue() != 0) {
                throw new IOException("Database client failed with exit code " + process.exitValue());
            }
        } finally {
            deleteQuietly(errorLog);
        }
    }

    private record DatabaseCommand(List<String> arguments, String password) {
    }

    private void addFile(ZipOutputStream zip, Path file, String name) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        Files.copy(file, zip);
        zip.closeEntry();
    }

    private Path backupPath(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}(\\.zip)?")) {
            throw new IllegalArgumentException("Invalid backup storage key");
        }
        String filename = key.endsWith(".zip") ? key : key + ".zip";
        Path path = backupRoot.resolve(filename).normalize();
        if (!path.startsWith(backupRoot)) {
            throw new IllegalArgumentException("Backup storage key escapes storage directory");
        }
        return path;
    }

    private void markOperation(String id, String status, String message) {
        operationMapper.update(null, new UpdateWrapper<SystemOperation>().eq("id", id)
                .set("status", status).set("message", message)
                .set("completed_at", "SUCCEEDED".equals(status) || "FAILED".equals(status)
                        ? LocalDateTime.now() : null));
    }

    private void failBackup(String backupId, String operationId, Exception exception) {
        backupMapper.update(null, new UpdateWrapper<Backup>().eq("id", backupId)
                .set("status", "FAILED").set("completed_at", LocalDateTime.now()));
        log.error("Backup failed: backupId={}", backupId, exception);
        markOperation(operationId, "FAILED", "备份执行失败，请检查服务端日志和数据库客户端配置");
    }

    private void failOperation(String operationId, Exception exception, boolean rollbackFailed) {
        log.error("Backup restore failed: operationId={}", operationId, exception);
        markOperation(operationId, "FAILED", rollbackFailed
                ? "恢复失败且回滚未完成，系统写保护已保留，请联系运维人员"
                : "恢复执行失败，请检查服务端日志和数据库客户端配置");
    }

    private void deleteTree(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (var paths = Files.walk(path)) {
            for (Path item : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(item);
            }
        }
    }

    private void moveDirectory(Path source, Path destination) throws IOException {
        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
            Files.move(source, destination);
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            deleteTree(path);
        } catch (IOException exception) {
            log.warn("Failed to remove temporary backup file: path={}", path, exception);
        }
    }
}
