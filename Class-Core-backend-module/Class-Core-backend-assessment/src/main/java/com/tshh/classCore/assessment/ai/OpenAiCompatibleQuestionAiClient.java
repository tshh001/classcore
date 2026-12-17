package com.tshh.classCore.assessment.ai;

import org.springframework.web.client.RestClient;

import java.util.List;

public class OpenAiCompatibleQuestionAiClient implements QuestionAiClient {
    private final RestClient restClient;
    private final String model;

    public OpenAiCompatibleQuestionAiClient(RestClient restClient, String model) {
        this.restClient = restClient;
        this.model = model;
    }

    @Override
    public String complete(String systemPrompt, String prompt) {
        if (systemPrompt == null || prompt == null) {
            throw new IllegalArgumentException("AI prompts must not be null");
        }
        ChatCompletionResponse response = restClient.post()
                .uri("/chat/completions")
                .body(new ChatCompletionRequest(model, List.of(
                        new ChatMessage("system", systemPrompt),
                        new ChatMessage("user", prompt))))
                .retrieve()
                .body(ChatCompletionResponse.class);
        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0).message() == null
                || response.choices().get(0).message().content() == null
                || response.choices().get(0).message().content().isBlank()) {
            throw new IllegalStateException("AI provider returned no completion content");
        }
        return response.choices().get(0).message().content();
    }

    private record ChatCompletionRequest(String model, List<ChatMessage> messages) {
    }

    private record ChatMessage(String role, String content) {
    }

    private record ChatCompletionResponse(List<ChatCompletionChoice> choices) {
    }

    private record ChatCompletionChoice(ChatMessage message) {
    }
}
