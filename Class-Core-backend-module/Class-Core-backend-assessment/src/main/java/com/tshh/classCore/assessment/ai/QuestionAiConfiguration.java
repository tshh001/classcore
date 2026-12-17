package com.tshh.classCore.assessment.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(QuestionAiProperties.class)
public class QuestionAiConfiguration {
    @Bean
    @ConditionalOnProperty(prefix = "classcore.ai", name = "enabled", havingValue = "true")
    QuestionAiClient questionAiClient(RestClient.Builder builder, QuestionAiProperties properties) {
        if (!StringUtils.hasText(properties.getApiKey()) || !StringUtils.hasText(properties.getModel())
                || !StringUtils.hasText(properties.getBaseUrl())) {
            throw new IllegalStateException(
                    "AI is enabled but CLASSCORE_AI_API_KEY, CLASSCORE_AI_MODEL, or CLASSCORE_AI_BASE_URL is missing");
        }
        RestClient restClient = builder
                .baseUrl(properties.getBaseUrl().trim())
                .defaultHeader("Authorization", "Bearer " + properties.getApiKey().trim())
                .build();
        return new OpenAiCompatibleQuestionAiClient(restClient, properties.getModel().trim());
    }
}
