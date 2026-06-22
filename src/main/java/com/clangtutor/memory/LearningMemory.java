package com.clangtutor.memory;

import com.clangtutor.config.AppProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Learning Memory System
 * 
 * Tracks the user's learning progress, including:
 * - User profile (level, goals)
 * - Topic mastery levels (moving average algorithm)
 * - Error log (mistakes made and corrections)
 * - Learning streaks and session history
 * 
 * Uses file-based storage for simplicity.
 * Can be upgraded to a database for production use.
 */
@Component
@RequiredArgsConstructor
public class LearningMemory {

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    private UserProfile userProfile;
    private Map<String, TopicMastery> topicMastery;
    private List<ErrorEntry> errorLog;
    private List<SessionRecord> sessionHistory;

    private Path dataPath;

    @PostConstruct
    public void init() {
        dataPath = Paths.get(appProperties.getDataPath());
        
        try {
            Files.createDirectories(dataPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create data directory", e);
        }

        loadAll();
    }

    /**
     * Load all memory data from files
     */
    private void loadAll() {
        // Load user profile
        userProfile = loadJson("profile.json", UserProfile.class);
        if (userProfile == null) {
            userProfile = UserProfile.builder()
                    .userId("default")
                    .level("beginner")
                    .totalSessions(0)
                    .totalExercises(0)
                    .correctExercises(0)
                    .streakDays(0)
                    .build();
        }

        // Load topic mastery
        List<TopicMastery> masteryList = loadJsonList(
                "mastery.json", 
                new TypeReference<List<TopicMastery>>() {}
        );
        topicMastery = new HashMap<>();
        if (masteryList != null) {
            for (TopicMastery tm : masteryList) {
                topicMastery.put(tm.getTopic(), tm);
            }
        }

        // Load error log
        errorLog = loadJsonList("errors.json", new TypeReference<List<ErrorEntry>>() {});
        if (errorLog == null) {
            errorLog = new ArrayList<>();
        }

        // Load session history
        sessionHistory = loadJsonList("sessions.json", 
                new TypeReference<List<SessionRecord>>() {});
        if (sessionHistory == null) {
            sessionHistory = new ArrayList<>();
        }
    }

    /**
     * Save all memory data to files
     */
    public void saveAll() {
        saveJson("profile.json", userProfile);
        saveJson("mastery.json", new ArrayList<>(topicMastery.values()));
        saveJson("errors.json", errorLog);
        saveJson("sessions.json", sessionHistory);
    }

    // ==================== Topic Mastery Methods ====================

    /**
     * Update mastery level for a topic using moving average
     * 
     * @param topic Topic name
     * @param score Score from 0-100
     */
    public void updateMastery(String topic, double score) {
        TopicMastery tm = topicMastery.get(topic);
        if (tm == null) {
            tm = TopicMastery.builder()
                    .topic(topic)
                    .masteryLevel(0)
                    .attempts(0)
                    .lastPracticed(new Date())
                    .build();
            topicMastery.put(topic, tm);
        }

        // Exponential moving average (alpha = 0.3)
        // New scores have 30% weight, history has 70% weight
        double newMastery;
        if (tm.getAttempts() == 0) {
            newMastery = score;
        } else {
            double alpha = 0.3;
            newMastery = alpha * score + (1 - alpha) * tm.getMasteryLevel();
        }

        tm.setMasteryLevel(newMastery);
        tm.setAttempts(tm.getAttempts() + 1);
        tm.setLastPracticed(new Date());

        saveAll();
    }

    /**
     * Get mastery level for a topic
     */
    public double getMastery(String topic) {
        TopicMastery tm = topicMastery.get(topic);
        return tm != null ? tm.getMasteryLevel() : 0;
    }

    /**
     * Get overall mastery across all topics
     */
    public double getOverallMastery() {
        if (topicMastery.isEmpty()) return 0;
        return topicMastery.values().stream()
                .mapToDouble(TopicMastery::getMasteryLevel)
                .average()
                .orElse(0);
    }

    /**
     * Get weak topics (mastery below threshold)
     */
    public List<String> getWeakTopics() {
        return topicMastery.values().stream()
                .filter(tm -> tm.getMasteryLevel() < 60)
                .map(TopicMastery::getTopic)
                .toList();
    }

    /**
     * Get mastered topics (mastery above threshold)
     */
    public List<String> getMasteredTopics() {
        return topicMastery.values().stream()
                .filter(tm -> tm.getMasteryLevel() >= 80)
                .map(TopicMastery::getTopic)
                .toList();
    }

    // ==================== Error Log Methods ====================

    /**
     * Add an error entry to the error log
     */
    public void addError(String topic, String userCode, String error, String correction) {
        ErrorEntry entry = ErrorEntry.builder()
                .id(UUID.randomUUID().toString())
                .topic(topic)
                .userCode(userCode)
                .error(error)
                .correction(correction)
                .timestamp(new Date())
                .reviewed(false)
                .build();
        
        errorLog.add(entry);
        saveAll();
    }

    /**
     * Get recent errors for review
     */
    public List<ErrorEntry> getRecentErrors(int limit) {
        return errorLog.stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .limit(limit)
                .toList();
    }

    // ==================== User Profile Methods ====================

    public void incrementSessions() {
        userProfile.setTotalSessions(userProfile.getTotalSessions() + 1);
        saveAll();
    }

    public void recordExercise(boolean correct) {
        userProfile.setTotalExercises(userProfile.getTotalExercises() + 1);
        if (correct) {
            userProfile.setCorrectExercises(userProfile.getCorrectExercises() + 1);
        }
        saveAll();
    }

    public double getAccuracy() {
        if (userProfile.getTotalExercises() == 0) return 0;
        return (double) userProfile.getCorrectExercises() / userProfile.getTotalExercises() * 100;
    }

    // ==================== Getters ====================

    public UserProfile getUserProfile() {
        return userProfile;
    }

    public Map<String, TopicMastery> getTopicMastery() {
        return topicMastery;
    }

    public List<ErrorEntry> getErrorLog() {
        return errorLog;
    }

    public List<SessionRecord> getSessionHistory() {
        return sessionHistory;
    }

    // ==================== Helper Methods ====================

    private <T> T loadJson(String filename, Class<T> clazz) {
        Path file = dataPath.resolve(filename);
        if (!Files.exists(file)) return null;
        
        try {
            return objectMapper.readValue(file.toFile(), clazz);
        } catch (IOException e) {
            return null;
        }
    }

    private <T> List<T> loadJsonList(String filename, TypeReference<List<T>> typeRef) {
        Path file = dataPath.resolve(filename);
        if (!Files.exists(file)) return null;
        
        try {
            return objectMapper.readValue(file.toFile(), typeRef);
        } catch (IOException e) {
            return null;
        }
    }

    private void saveJson(String filename, Object data) {
        Path file = dataPath.resolve(filename);
        try {
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(file.toFile(), data);
        } catch (IOException e) {
            // Silently fail - memory is nice to have but not critical
        }
    }

    // ==================== Data Classes ====================

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserProfile {
        private String userId;
        private String level;
        private int totalSessions;
        private int totalExercises;
        private int correctExercises;
        private int streakDays;
        private Date lastActive;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopicMastery {
        private String topic;
        private double masteryLevel; // 0-100
        private int attempts;
        private Date lastPracticed;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorEntry {
        private String id;
        private String topic;
        private String userCode;
        private String error;
        private String correction;
        private Date timestamp;
        private boolean reviewed;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SessionRecord {
        private String id;
        private Date date;
        private String topic;
        private int exercisesCompleted;
        private double averageScore;
    }
}
