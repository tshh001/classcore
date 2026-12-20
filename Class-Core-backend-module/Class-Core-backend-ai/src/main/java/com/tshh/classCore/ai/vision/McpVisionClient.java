package com.tshh.classCore.ai.vision;

import com.fasterxml.jackson.databind.JsonNode;
import com.tshh.classCore.ai.config.AiProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class McpVisionClient {
    private final AiProperties.Mcp properties;
    private final RestClient restClient;

    public McpVisionClient(AiProperties.Mcp properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(45));
        RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
        if (StringUtils.hasText(properties.getApiKey())) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey().trim());
        }
        this.restClient = builder.build();
    }

    public String recognize(String imageBase64, String mimeType) {
        if (!properties.isEnabled() || !StringUtils.hasText(properties.getEndpoint())
                || !StringUtils.hasText(properties.getToolName())) {
            return null;
        }
        Map<String, Object> arguments = new LinkedHashMap<>();
        arguments.put("imageBase64", imageBase64);
        arguments.put("mimeType", mimeType);
        Map<String, Object> body = Map.of(
                "jsonrpc", "2.0",
                "id", UUID.randomUUID().toString(),
                "method", "tools/call",
                "params", Map.of("name", properties.getToolName(), "arguments", arguments));
        JsonNode response = restClient.post()
                .uri(properties.getEndpoint().trim())
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        JsonNode content = response == null ? null : response.at("/result/content/0/text");
        return content == null || content.isMissingNode() || content.asText().isBlank()
                ? null : content.asText().trim();
    }
}
