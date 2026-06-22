package com.clangtutor;

import com.clangtutor.config.AppProperties;
import com.clangtutor.config.LlmProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * C Language AI Tutor - Main Application
 * 
 * A multi-agent C language learning assistant featuring:
 * - 3 specialized agents (Lecturer, Examiner, Reviewer)
 * - MCP-style tool system (code execution, document search)
 * - 3-layer quality judgment (structural, objective, LLM review)
 * - Learning memory system (mastery tracking, error log)
 * 
 * @author C-Lang-Tutor Team
 */
@SpringBootApplication
@EnableConfigurationProperties({LlmProperties.class, AppProperties.class})
public class CLangTutorApplication {

    public static void main(String[] args) {
        SpringApplication.run(CLangTutorApplication.class, args);
    }
}
