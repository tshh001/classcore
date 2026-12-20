package com.tshh.classCore.ai.provider;

public interface AiProvider {
    String name();
    boolean configured();
    boolean supportsImages();
    AiResult complete(AiPrompt prompt);
}
