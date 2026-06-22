package com.clangtutor.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * LLM Bean Configuration
 * 
 * Creates the ChatLanguageModel Spring bean using properties from LlmProperties.
 * Works with any OpenAI-compatible API endpoint.
 */
@Configuration
@RequiredArgsConstructor
public class LlmConfig {

    private final LlmProperties llmProperties;

    /**
     * Creates a ChatLanguageModel bean from configured properties.
     * 
     * Compatible with any OpenAI-compatible API:
     * - OpenAI (gpt-4o, gpt-4o-mini, etc.)
     * - SiliconFlow (Qwen, Yi, DeepSeek, etc.)
     * - Zhipu AI (glm-4, etc.)
     * - Local models via Ollama / vLLM
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .apiKey(llmProperties.getApiKey())
                .baseUrl(llmProperties.getBaseUrl())
                .modelName(llmProperties.getModel())
                .temperature(llmProperties.getTemperature())
                .timeout(Duration.ofSeconds(llmProperties.getTimeoutSeconds()))
                .build();
    }
}
