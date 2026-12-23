package com.healthboot.ai;

import java.io.IOException;
import java.util.function.Consumer;

/**
 * 可插拔 LLM 网关客户端抽象（支持同步调用、SSE 流式分片回调、软预算经济路由及 TTFT 采集）。
 */
public interface LlmGatewayClient {

    boolean isAvailable();

    LlmCallResult chat(String systemContent, String userContent) throws IOException;

    default LlmCallResult chat(String systemContent, String userContent, boolean preferBackup) throws IOException {
        return chat(systemContent, userContent);
    }

    LlmCallResult streamChat(String systemContent, String userContent, Consumer<String> onDelta) throws IOException;

    default LlmCallResult streamChat(String systemContent,
                                     String userContent,
                                     boolean preferBackup,
                                     Consumer<String> onDelta) throws IOException {
        return streamChat(systemContent, userContent, onDelta);
    }

    class LlmCallResult {
        private final String content;
        private final String providerName;
        private final String modelName;
        private final int promptTokens;
        private final int completionTokens;
        private final boolean fallbackUsed;
        private final int ttftMs;

        public LlmCallResult(String content,
                             String providerName,
                             String modelName,
                             int promptTokens,
                             int completionTokens,
                             boolean fallbackUsed) {
            this(content, providerName, modelName, promptTokens, completionTokens, fallbackUsed, 0);
        }

        public LlmCallResult(String content,
                             String providerName,
                             String modelName,
                             int promptTokens,
                             int completionTokens,
                             boolean fallbackUsed,
                             int ttftMs) {
            this.content = content;
            this.providerName = providerName;
            this.modelName = modelName;
            this.promptTokens = Math.max(0, promptTokens);
            this.completionTokens = Math.max(0, completionTokens);
            this.fallbackUsed = fallbackUsed;
            this.ttftMs = Math.max(0, ttftMs);
        }

        public String getContent() {
            return content;
        }

        public String getProviderName() {
            return providerName;
        }

        public String getModelName() {
            return modelName;
        }

        public int getPromptTokens() {
            return promptTokens;
        }

        public int getCompletionTokens() {
            return completionTokens;
        }

        public boolean isFallbackUsed() {
            return fallbackUsed;
        }

        public int getTtftMs() {
            return ttftMs;
        }
    }
}
