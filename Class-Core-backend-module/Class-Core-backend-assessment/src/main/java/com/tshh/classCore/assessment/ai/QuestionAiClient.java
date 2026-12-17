package com.tshh.classCore.assessment.ai;

public interface QuestionAiClient {
    String complete(String systemPrompt, String prompt);
}
