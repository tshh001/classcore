package com.tshh.classCore.ai.provider;

import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.ai.vision.McpVisionClient;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public class AiGateway {
    private final AiProperties properties;
    private final AiProvider qwen;
    private final AiProvider deepseek;
    private final McpVisionClient visionClient;

    public AiGateway(AiProperties properties, AiProvider qwen, AiProvider deepseek,
                     McpVisionClient visionClient) {
        this.properties = properties;
        this.qwen = qwen;
        this.deepseek = deepseek;
        this.visionClient = visionClient;
    }

    public AiResult complete(AiPrompt prompt) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("AI 功能未启用");
        }
        String recognized = null;
        if (prompt.hasImage()) {
            try {
                recognized = visionClient.recognize(prompt.imageBase64(), prompt.imageMimeType());
            } catch (RuntimeException exception) {
                log.warn("Optional MCP vision tool failed, continuing with configured model, reason={}",
                        exception.getMessage());
            }
        }
        List<AiProvider> providers = new ArrayList<>();
        if (prompt.hasImage() && qwen.configured()) {
            providers.add(qwen);
            if (recognized != null && deepseek.configured()) providers.add(deepseek);
        } else if ("qwen-first".equalsIgnoreCase(properties.getProviderOrder())) {
            providers.add(qwen);
            providers.add(deepseek);
        } else {
            providers.add(deepseek);
            providers.add(qwen);
        }
        RuntimeException last = null;
        for (AiProvider provider : providers) {
            if (!provider.configured()) continue;
            if (prompt.hasImage() && !provider.supportsImages() && recognized == null) continue;
            try {
                return provider.complete(provider.supportsImages() ? prompt : prompt.withoutImage(recognized));
            } catch (RuntimeException exception) {
                last = exception;
                log.warn("AI provider failed, provider={}, reason={}", provider.name(), exception.getMessage());
            }
        }
        throw new IllegalStateException("AI 服务暂时不可用，请检查本地 DeepSeek 或千问配置", last);
    }
}
