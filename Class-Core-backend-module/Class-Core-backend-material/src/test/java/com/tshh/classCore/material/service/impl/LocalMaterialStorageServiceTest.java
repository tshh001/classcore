package com.tshh.classCore.material.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalMaterialStorageServiceTest {
    @TempDir
    Path storageDirectory;

    @Test
    void storesLoadsAndDeletesMaterialByGeneratedKey() throws Exception {
        LocalMaterialStorageService storage = new LocalMaterialStorageService(storageDirectory.toString());

        String key = storage.store(new MockMultipartFile("file", "lesson.pdf", "application/pdf",
                "lesson content".getBytes()));
        Path storedFile = storageDirectory.resolve(key);

        assertTrue(Files.isRegularFile(storedFile));
        assertTrue(storage.resource(key).exists());
        assertTrue(storage.deleteIfExists(key));
        assertFalse(Files.exists(storedFile));
    }

    @Test
    void rejectsPathsThatAreNotUuidStorageKeys() {
        LocalMaterialStorageService storage = new LocalMaterialStorageService(storageDirectory.toString());

        assertThrows(IllegalStateException.class, () -> storage.resource("../outside"));
        assertThrows(IllegalStateException.class, () -> storage.delete("../outside"));
    }
}
