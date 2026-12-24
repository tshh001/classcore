package com.tshh.classCore.ai.provider;

public record AiPrompt(String systemPrompt,
                       String userPrompt,
                       String imageBase64,
                       String imageMimeType,
                       Integer maxTokens) {
    public AiPrompt(String systemPrompt, String userPrompt, String imageBase64, String imageMimeType) {
        this(systemPrompt, userPrompt, imageBase64, imageMimeType, null);
    }

    public boolean hasImage() {
        return imageBase64 != null && !imageBase64.isBlank();
    }

    public AiPrompt withoutImage(String extraText) {
        String suffix = extraText == null || extraText.isBlank() ? "" : "\n\n图像识别结果：\n" + extraText;
        return new AiPrompt(systemPrompt, userPrompt + suffix, null, null, maxTokens);
    }
}
