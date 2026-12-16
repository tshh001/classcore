package com.tshh.classCore.material.service.impl;

import com.tshh.classCore.common.storage.LocalStorageDirectories;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class LocalMaterialStorageService {
    private final Path storageRoot;

    public LocalMaterialStorageService(
            @Value("${classcore.storage.root:./resource}") String storageDirectory) {
        this.storageRoot = new LocalStorageDirectories(storageDirectory).materials();
    }

    public String store(MultipartFile file) {
        String key = UUID.randomUUID().toString();
        Path target = resolve(key);
        try {
            Files.createDirectories(storageRoot);
            file.transferTo(target);
            return key;
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw new IllegalStateException("无法保存课程资料文件", exception);
        }
    }

    public Resource resource(String key) {
        Path path = resolve(key);
        return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) ? new FileSystemResource(path) : null;
    }

    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to remove stored material file", exception);
        }
    }

    public boolean deleteIfExists(String key) throws IOException {
        return Files.deleteIfExists(resolve(key));
    }

    private Path resolve(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}")) {
            throw new IllegalStateException("Invalid material storage key");
        }
        Path path = storageRoot.resolve(key).normalize();
        if (!path.startsWith(storageRoot)) {
            throw new IllegalStateException("Material storage key escapes storage root");
        }
        return path;
    }
}
