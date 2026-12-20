package com.tshh.classCore.ai.service;

import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.material.entity.Material;
import com.tshh.classCore.material.mapper.MaterialMapper;
import com.tshh.classCore.material.service.impl.LocalMaterialStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseMaterialContextServiceTest {
    @Test
    void includesReadableTextAndSkipsBinaryMaterial() {
        MaterialMapper mapper = mock(MaterialMapper.class);
        LocalMaterialStorageService storage = mock(LocalMaterialStorageService.class);
        Material text = material("课程笔记.md", "text/markdown", "notes");
        Material image = material("示意图.png", "image/png", "image");
        when(mapper.selectList(any())).thenReturn(List.of(image, text));
        when(storage.resource("notes")).thenReturn(new ByteArrayResource(
                "牛顿第二定律 F=ma".getBytes(StandardCharsets.UTF_8)));

        AiProperties properties = new AiProperties();
        properties.setMaxMaterialChars(1000);
        CourseMaterialContextService service =
                new CourseMaterialContextService(mapper, storage, properties);

        CourseMaterialContextService.MaterialContext result =
                service.load("course", "牛顿 定律", false);

        assertTrue(result.text().contains("F=ma"));
        assertEquals(List.of("课程笔记.md"), result.sources());
        assertFalse(result.text().contains("示意图.png"));
    }

    private Material material(String name, String contentType, String storageKey) {
        Material material = new Material();
        material.setName(name);
        material.setContentType(contentType);
        material.setStorageKey(storageKey);
        return material;
    }
}
