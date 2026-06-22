package com.clangtutor.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * LLM Configuration Properties
 * 
 * Reads from application.properties with "llm" prefix.
 * All values have sensible defaults that can be overridden in config.
 * 
 * Supports any OpenAI-compatible API provider:
 * - OpenAI
 * - SiliconFlow (Qwen, Yi, etc.)
 * - Zhipu AI (ChatGLM)
 * - Local models via Ollama
 * - etc.
 */
@Data
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {
    
    /** LLM provider name (informational label only) */
    private String provider = "openai";
    
    /** API key for authentication */
    private String apiKey = "";
    
    /** Base URL of the API endpoint */
    private String baseUrl = "https://api.openai.com/v1";
    
    /** Model identifier to use */
    private String model = "gpt-4o-mini";
    
    /** Sampling temperature (0.0-1.0, lower = more deterministic) */
    private double temperature = 0.7;

    /** Request timeout in seconds */
    private int timeoutSeconds = 120;
}
