package com.tshh.classCore.ai.provider;

import com.tshh.classCore.ai.config.AiProperties;
import com.tshh.classCore.ai.vision.McpVisionClient;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiGatewayTest {
    @Test
    void usesLocalProviderFirstForText() {
        AiProperties properties = enabledProperties();
        StubProvider qwen = new StubProvider("qwen", true, false);
        StubProvider local = new StubProvider("local", false, false);
        AiGateway gateway = new AiGateway(properties, qwen, local, disabledVision(properties));

        AiResult result = gateway.complete(new AiPrompt("system", "question", null, null));

        assertEquals("local", result.provider());
        assertEquals(1, local.calls);
        assertEquals(0, qwen.calls);
    }

    @Test
    void fallsBackToQwenWhenLocalFails() {
        AiProperties properties = enabledProperties();
        StubProvider qwen = new StubProvider("qwen", true, false);
        StubProvider local = new StubProvider("local", false, true);
        AiGateway gateway = new AiGateway(properties, qwen, local, disabledVision(properties));

        AiResult result = gateway.complete(new AiPrompt("system", "question", null, null));

        assertEquals("qwen", result.provider());
        assertEquals(1, local.calls);
        assertEquals(1, qwen.calls);
    }

    @Test
    void sendsImagesToMultimodalProviderFirst() {
        AiProperties properties = enabledProperties();
        StubProvider qwen = new StubProvider("qwen", true, false);
        StubProvider local = new StubProvider("local", false, false);
        AiGateway gateway = new AiGateway(properties, qwen, local, disabledVision(properties));

        AiResult result = gateway.complete(new AiPrompt("system", "question", "aGVsbG8=", "image/png"));

        assertEquals("qwen", result.provider());
        assertEquals(1, qwen.calls);
        assertEquals(0, local.calls);
    }

    @Test
    void rejectsCallsWhenFeatureIsDisabled() {
        AiProperties properties = enabledProperties();
        properties.setEnabled(false);
        AiGateway gateway = new AiGateway(properties,
                new StubProvider("qwen", true, false),
                new StubProvider("local", false, false),
                disabledVision(properties));

        assertThrows(IllegalStateException.class,
                () -> gateway.complete(new AiPrompt("system", "question", null, null)));
    }

    private AiProperties enabledProperties() {
        AiProperties properties = new AiProperties();
        properties.setEnabled(true);
        properties.setProviderOrder("local-first");
        return properties;
    }

    private McpVisionClient disabledVision(AiProperties properties) {
        properties.getMcp().setEnabled(false);
        return new McpVisionClient(properties.getMcp());
    }

    private static class StubProvider implements AiProvider {
        private final String name;
        private final boolean images;
        private final boolean fail;
        private int calls;

        private StubProvider(String name, boolean images, boolean fail) {
            this.name = name;
            this.images = images;
            this.fail = fail;
        }

        @Override public String name() { return name; }
        @Override public boolean configured() { return true; }
        @Override public boolean supportsImages() { return images; }
        @Override public AiResult complete(AiPrompt prompt) {
            calls++;
            if (fail) throw new IllegalStateException("failed");
            return new AiResult("ok", name);
        }
    }
}
