package com.clangtutor.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Application Configuration Properties
 * 
 * Reads from application.properties with "app" prefix.
 * Contains application-level settings like file paths and behavior tuning.
 */
@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    
    /** Path to store user data and learning memory files */
    private String dataPath = "./data";
    
    /** Path to knowledge base markdown files */
    private String knowledgePath = "./knowledge";
    
    /** Maximum retry attempts when quality validation fails */
    private int maxRetryAttempts = 2;
}
