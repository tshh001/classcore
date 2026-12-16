package com.tshh.classCore.common.storage;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LocalStorageDirectoriesTest {
    @Test
    void usesSeparateResourceSubdirectoriesByDefault() {
        LocalStorageDirectories directories = new LocalStorageDirectories("./resource");
        Path root = Path.of("./resource").toAbsolutePath().normalize();

        assertEquals(root.resolve("materials"), directories.materials());
        assertEquals(root.resolve("backups"), directories.backups());
    }

    @Test
    void resolvesBothDirectoriesUnderConfiguredRoot() {
        LocalStorageDirectories directories = new LocalStorageDirectories("D:/classcore-data");
        Path root = Path.of("D:/classcore-data").toAbsolutePath().normalize();

        assertEquals(root.resolve("materials"), directories.materials());
        assertEquals(root.resolve("backups"), directories.backups());
    }
}
