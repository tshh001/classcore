package com.tshh.classCore.ai.config;

import com.tshh.classCore.ai.provider.AiGateway;
import com.tshh.classCore.ai.provider.OpenAiCompatibleProvider;
import com.tshh.classCore.ai.vision.McpVisionClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiConfiguration {
    @Bean
    McpVisionClient mcpVisionClient(AiProperties properties) {
        return new McpVisionClient(properties.getMcp());
    }

    @Bean
    AiGateway aiGateway(AiProperties properties, McpVisionClient visionClient) {
        return new AiGateway(
                properties,
                new OpenAiCompatibleProvider("qwen4-max", properties.getQwen(), true),
                new OpenAiCompatibleProvider("local-deepseek", properties.getDeepseek(), false),
                visionClient);
    }
}
