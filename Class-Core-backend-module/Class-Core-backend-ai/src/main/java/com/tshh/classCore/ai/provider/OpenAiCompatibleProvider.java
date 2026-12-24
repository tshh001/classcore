package com.tshh.classCore.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.tshh.classCore.ai.config.AiProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OpenAiCompatibleProvider implements AiProvider {
    private final String name;
    private final AiProperties.Provider properties;
    private final boolean supportsImages;
    private final RestClient restClient;

    public OpenAiCompatibleProvider(String name, AiProperties.Provider properties, boolean supportsImages) {
        this.name = name;
        this.properties = properties;
        this.supportsImages = supportsImages;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(360, properties.getTimeoutSeconds())));
        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        if (StringUtils.hasText(properties.getBaseUrl())) {
            builder.baseUrl(properties.getBaseUrl().trim().replaceAll("/+$", "") + "/");
        }
        if (StringUtils.hasText(properties.getApiKey())) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey().trim());
        }
        this.restClient = builder.build();
    }

    @Override
    public String name() { return name; }

    @Override
    public boolean configured() {
        return StringUtils.hasText(properties.getBaseUrl()) && StringUtils.hasText(properties.getModel())
                && (!"qwen4-max".equals(name) || StringUtils.hasText(properties.getApiKey()));
    }

    @Override
    public boolean supportsImages() { return supportsImages; }

    @Override
    public AiResult complete(AiPrompt prompt) {
        if (!configured()) {
            throw new IllegalStateException(name + " is not configured");
        }
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", prompt.systemPrompt()));
        if (prompt.hasImage()) {
            List<Map<String, Object>> content = List.of(
                    Map.of("type", "text", "text", prompt.userPrompt()),
                    Map.of("type", "image_url", "image_url", Map.of(
                            "url", "data:" + prompt.imageMimeType() + ";base64," + prompt.imageBase64(),
                            "detail", "high")));
            messages.add(Map.of("role", "user", "content", content));
        } else {
            messages.add(Map.of("role", "user", "content", prompt.userPrompt()));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel().trim());
        body.put("messages", messages);
        body.put("temperature", 0.2);
        int maxTokens = prompt.maxTokens() == null
                ? properties.getMaxTokens()
                : Math.min(properties.getMaxTokens(), prompt.maxTokens());
        body.put("max_tokens", maxTokens);
        if ("qwen4-max".equals(name)) {
            body.put("enable_thinking", false);
        }
        JsonNode response = restClient.post()
                .uri("chat/completions")
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        String finishReason = response == null ? null
                : response.at("/choices/0/finish_reason").asText(null);
        if ("length".equals(finishReason)) {
            throw new IllegalStateException("AI 输出达到 token 上限，内容不完整；请减少题目数量或提高模型输出 token 配置");
        }
        String content = response == null ? null
                : response.at("/choices/0/message/content").asText(null);
        if (!StringUtils.hasText(content)) {
            throw new IllegalStateException(name + " returned no content");
        }
        return new AiResult(content.trim(), name);
    }
}
