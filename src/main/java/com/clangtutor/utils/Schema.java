package com.clangtutor.utils;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Structured Output Schemas
 * 
 * These classes define the expected output format for each agent.
 * They serve as the "contract" between agents, similar to Zod schemas in TypeScript.
 * Using Java validation annotations ensures structural integrity.
 * 
 * This is Layer 1 of the quality judgment system: STRUCTURAL VALIDATION
 */
public class Schema {

    // ==================== Lecturer Output ====================
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LectureContent {
        @NotBlank(message = "Topic is required")
        private String topic;
        
        @NotBlank(message = "Concept explanation is required")
        @Size(min = 50, message = "Explanation should be at least 50 characters")
        private String conceptExplanation;
        
        @NotNull(message = "Key points are required")
        @Size(min = 2, message = "At least 2 key points required")
        private List<String> keyPoints;
        
        private String codeExample;
        
        private String codeExplanation;
        
        @Size(min = 1, message = "At least 1 common mistake required")
        private List<String> commonMistakes;
        
        private String bestPractices;
    }

    // ==================== Examiner Output ====================
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Exercise {
        @NotBlank(message = "Exercise title is required")
        private String title;
        
        @NotBlank(message = "Difficulty is required")
        private String difficulty; // easy, medium, hard
        
        @NotBlank(message = "Description is required")
        private String description;
        
        @NotBlank(message = "Starter code is required")
        private String starterCode;
        
        private String hint;
        
        @NotBlank(message = "Expected output description is required")
        private String expectedOutputDescription;
        
        @NotNull(message = "Test cases are required")
        private List<TestCase> testCases;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TestCase {
        @NotBlank(message = "Input is required")
        private String input;
        
        @NotBlank(message = "Expected output is required")
        private String expectedOutput;
        
        private String description;
    }

    // ==================== Reviewer Output ====================
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CodeReview {
        private boolean correct;
        
        private int score; // 0-100
        
        private String overallFeedback;
        
        private List<ReviewItem> issues;
        
        private String correctedCode;
        
        private String explanation;
        
        private List<String> learningPoints;
        
        private String nextTopicSuggestion;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewItem {
        private String type; // syntax, logic, style, best_practice
        
        private String severity; // low, medium, high
        
        private String description;
        
        private String suggestion;
        
        private Integer lineNumber;
    }

    // ==================== Quality Check Result ====================
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QualityCheckResult {
        private boolean passed;
        
        private String layer; // structural, objective, llm_review
        
        private int score;
        
        private List<String> issues;
        
        private String feedback;
    }

    // ==================== Learning Context ====================
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LearningContext {
        private String currentTopic;
        
        private int sessionNumber;
        
        private double overallMastery;
        
        private List<String> masteredTopics;
        
        private List<String> weakTopics;
        
        private String lastExercise;
        
        private int consecutiveCorrect;
    }
}
