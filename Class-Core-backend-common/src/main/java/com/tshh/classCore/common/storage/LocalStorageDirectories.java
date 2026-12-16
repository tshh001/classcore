package com.tshh.classCore.common.storage;

import java.nio.file.Path;

public final class LocalStorageDirectories {
    private final Path root;

    public LocalStorageDirectories(String rootDirectory) {
        this.root = Path.of(rootDirectory).toAbsolutePath().normalize();
    }

    public Path materials() {
        return root.resolve("materials").normalize();
    }

    public Path backups() {
        return root.resolve("backups").normalize();
    }
}
