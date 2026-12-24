package com.tshh.classCore.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "classcore.ai")
public class AiProperties {
    private boolean enabled = true;
    private String providerOrder = "local-first";
    private int maxMaterialChars = 60000;
    private int maxImageBytes = 5 * 1024 * 1024;
    private Provider qwen = new Provider();
    private Provider deepseek = new Provider();
    private Mcp mcp = new Mcp();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getProviderOrder() { return providerOrder; }
    public void setProviderOrder(String providerOrder) { this.providerOrder = providerOrder; }
    public int getMaxMaterialChars() { return maxMaterialChars; }
    public void setMaxMaterialChars(int maxMaterialChars) { this.maxMaterialChars = maxMaterialChars; }
    public int getMaxImageBytes() { return maxImageBytes; }
    public void setMaxImageBytes(int maxImageBytes) { this.maxImageBytes = maxImageBytes; }
    public Provider getQwen() { return qwen; }
    public void setQwen(Provider qwen) { this.qwen = qwen; }
    public Provider getDeepseek() { return deepseek; }
    public void setDeepseek(Provider deepseek) { this.deepseek = deepseek; }
    public Mcp getMcp() { return mcp; }
    public void setMcp(Mcp mcp) { this.mcp = mcp; }

    public static class Provider {
        private String baseUrl = "";
        private String apiKey = "";
        private String model = "";
        private int maxTokens = 8192;
        private int timeoutSeconds = 420;
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
        public int getMaxTokens() { return maxTokens; }
        public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
        public int getTimeoutSeconds() { return timeoutSeconds; }
        public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    }

    public static class Mcp {
        private boolean enabled;
        private String endpoint = "";
        private String apiKey = "";
        private String toolName = "extract_text";
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
        public String getToolName() { return toolName; }
        public void setToolName(String toolName) { this.toolName = toolName; }
    }
}
