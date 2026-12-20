package com.tshh.classCore.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.material.entity.Material;
import com.tshh.classCore.material.mapper.MaterialMapper;
import com.tshh.classCore.material.service.impl.LocalMaterialStorageService;
import lombok.RequiredArgsConstructor;
import org.apache.tika.exception.WriteLimitReachedException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CourseMaterialContextService {
    private static final int MAX_FILES = 8;
    private static final int MAX_FILE_CHARS = 30000;

    private final MaterialMapper materialMapper;
    private final LocalMaterialStorageService storageService;
    private final AiProperties properties;

    public MaterialContext load(String courseId, String query, boolean teacher) {
        QueryWrapper<Material> wrapper = new QueryWrapper<Material>()
                .eq("course_id", courseId)
                .orderByDesc("created_at", "id");
        if (!teacher) {
            wrapper.eq("visibility", "ALL");
        }
        List<Document> documents = materialMapper.selectList(wrapper).stream()
                .map(this::read)
                .filter(document -> document.text() != null && !document.text().isBlank())
                .sorted(Comparator.comparingInt((Document document) -> score(document, query)).reversed())
                .limit(MAX_FILES)
                .toList();
        int remaining = Math.max(1000, properties.getMaxMaterialChars());
        StringBuilder context = new StringBuilder();
        List<String> sources = new ArrayList<>();
        for (Document document : documents) {
            if (remaining <= 0) break;
            String header = "\n\n[资料：" + document.name() + "]\n";
            int allowed = Math.min(remaining, document.text().length());
            context.append(header).append(document.text(), 0, allowed);
            remaining -= allowed;
            sources.add(document.name());
        }
        return new MaterialContext(context.toString(), sources);
    }

    private Document read(Material material) {
        if (!isExtractableMaterial(material)) {
            return new Document(material.getName(), null);
        }
        Resource resource = storageService.resource(material.getStorageKey());
        if (resource == null) {
            return new Document(material.getName(), null);
        }
        try (var input = resource.getInputStream()) {
            Metadata metadata = new Metadata();
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, material.getName());
            if (material.getContentType() != null) {
                metadata.set(Metadata.CONTENT_TYPE, material.getContentType());
            }
            BodyContentHandler handler = new BodyContentHandler(MAX_FILE_CHARS);
            try {
                new AutoDetectParser().parse(input, handler, metadata, new ParseContext());
            } catch (Exception exception) {
                if (!WriteLimitReachedException.isWriteLimitReached(exception)) {
                    throw exception;
                }
            }
            String text = handler.toString().replace("\u0000", "").trim();
            return new Document(material.getName(), text);
        } catch (Exception exception) {
            return new Document(material.getName(), null);
        }
    }

    private boolean isExtractableMaterial(Material material) {
        String contentType = material.getContentType() == null ? "" : material.getContentType().toLowerCase(Locale.ROOT);
        String name = material.getName() == null ? "" : material.getName().toLowerCase(Locale.ROOT);
        return contentType.startsWith("text/")
                || contentType.contains("json")
                || contentType.contains("xml")
                || contentType.contains("pdf")
                || contentType.contains("word")
                || contentType.contains("officedocument")
                || contentType.contains("spreadsheet")
                || contentType.contains("presentation")
                || name.endsWith(".md")
                || name.endsWith(".txt")
                || name.endsWith(".csv")
                || name.endsWith(".json")
                || name.endsWith(".html")
                || name.endsWith(".pdf")
                || name.endsWith(".doc")
                || name.endsWith(".docx")
                || name.endsWith(".ppt")
                || name.endsWith(".pptx")
                || name.endsWith(".xls")
                || name.endsWith(".xlsx");
    }

    private int score(Document document, String query) {
        if (query == null || query.isBlank()) return 0;
        String haystack = (document.name() + "\n" + document.text()).toLowerCase(Locale.ROOT);
        Set<String> terms = new LinkedHashSet<>(List.of(query.toLowerCase(Locale.ROOT).split("[\\s,，。；;：:!?！？]+")));
        return terms.stream().filter(term -> term.length() > 1 && haystack.contains(term))
                .mapToInt(String::length).sum();
    }

    private record Document(String name, String text) {}
    public record MaterialContext(String text, List<String> sources) {}
}
