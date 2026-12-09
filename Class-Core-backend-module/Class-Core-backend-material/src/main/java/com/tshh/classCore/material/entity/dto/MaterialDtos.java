package com.tshh.classCore.material.entity.dto;

import java.time.LocalDateTime;

public final class MaterialDtos {
    private MaterialDtos() {}

    public record Id(String id) {}
    public record Material(String id,
                           String courseId,
                           String name,
                           Long size,
                           String contentType,
                           String visibility,
                           Boolean downloadable,
                           LocalDateTime createdAt) {}
    public record MaterialUpdate(String name, String visibility, Boolean downloadable) {}

}
