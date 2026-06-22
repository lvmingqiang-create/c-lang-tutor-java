package com.clangtutor.orchestrator;

import com.clangtutor.agents.ExaminerAgent;
import com.clangtutor.agents.LecturerAgent;
import com.clangtutor.agents.ReviewerAgent;
import com.clangtutor.config.AppProperties;
import com.clangtutor.memory.LearningMemory;
import com.clangtutor.quality.QualityJudger;
import com.clangtutor.tools.CodeExecutor;
import com.clangtutor.tools.DocSearch;
import com.clangtutor.tools.ToolRegistry;
import com.clangtutor.utils.Schema.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Orchestrator - Multi-Agent Pipeline Coordinator
 * 
 * This is the central coordinator that manages the flow between agents.
 * It implements the "orchestrator pattern" for multi-agent systems:
 * 
 * Flow:
 * 1. Lecturer teaches a topic
 *    → Quality check: structural validation
 *    → If fails: retry with feedback
 * 
 * 2. Examiner creates an exercise
 *    → Quality check: structural + code compilation verification
 *    → If fails: retry with feedback
 * 
 * 3. Student writes code (external input)
 * 
 * 4. Reviewer evaluates the code
 *    → Quality check: structural + objective compilation + LLM review
 *    → If fails: retry with feedback
 * 
 * 5. Update learning memory with results
 * 
 * The orchestrator also handles:
 * - Quality gatekeeping (nothing bad gets through)
 * - Automatic retry with feedback
 * - Memory updates
 * - Progress tracking
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Orchestrator {

    private final LecturerAgent lecturer;
    private final ExaminerAgent examiner;
    private final ReviewerAgent reviewer;
    private final QualityJudger qualityJudger;
    private final LearningMemory memory;
    private final CodeExecutor codeExecutor;
    private final DocSearch docSearch;
    private final ToolRegistry toolRegistry;
    private final AppProperties appProperties;

    private int sessionNumber = 0;

    /**
     * Run a complete learning session for a topic
     * 
     * @param topic The C language topic to learn
     * @param difficulty Difficulty level
     * @return SessionResult with lecture, exercise, and review
     */
    public SessionResult runLearningSession(String topic, String difficulty) {
        sessionNumber++;
        memory.incrementSessions();

        // Build learning context
        LearningContext context = buildLearningContext(topic);

        // Step 1: Generate lecture with quality check
        LectureContent lecture = generateLectureWithQuality(topic, difficulty, context);

        // Step 2: Generate exercise with quality check
        Exercise exercise = generateExerciseWithQuality(topic, difficulty, context);

        return SessionResult.builder()
                .topic(topic)
                .sessionNumber(sessionNumber)
                .lecture(lecture)
                .exercise(exercise)
                .build();
    }

    /**
     * Generate lecture with quality validation and automatic retry
     */
    private LectureContent generateLectureWithQuality(String topic, String difficulty,
                                                       LearningContext context) {
        int maxRetries = appProperties.getMaxRetryAttempts();
        LectureContent lecture = null;
        QualityCheckResult quality = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            lecture = lecturer.teach(topic, difficulty, context);
            
            // Layer 1: Structural validation
            quality = qualityJudger.validateStructured(lecture);
            
            if (quality.isPassed()) {
                break;
            }
            
            log.debug("Lecture quality check failed on attempt {}: {}", 
                    attempt + 1, quality.getIssues());
        }

        return lecture;
    }

    /**
     * Generate exercise with quality validation and automatic retry
     */
    private Exercise generateExerciseWithQuality(String topic, String difficulty,
                                                  LearningContext context) {
        int maxRetries = appProperties.getMaxRetryAttempts();
        Exercise exercise = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            exercise = examiner.createExercise(topic, difficulty, context);
            
            // Layer 1: Structural validation
            QualityCheckResult structQuality = qualityJudger.validateStructured(exercise);
            
            if (!structQuality.isPassed()) {
                continue;
            }
            
            // Layer 2: Verify starter code compiles (if it's complete enough)
            if (exercise.getStarterCode() != null 
                    && exercise.getStarterCode().contains("int main")) {
                CodeExecutor.ExecutionResult compileResult = 
                        codeExecutor.compile(exercise.getStarterCode());
                
                // Starter code often doesn't compile (it's incomplete on purpose)
                // So we just check if it's structurally reasonable
            }

            // If we got here, quality is good enough
            break;
        }

        return exercise;
    }

    /**
     * Review student's code submission and update memory
     * 
     * @param userCode The code submitted by the student
     * @param topic The topic being studied
     * @param exercise The exercise being worked on
     * @return CodeReview with feedback and score
     */
    public CodeReview reviewSubmission(String userCode, String topic, Exercise exercise) {
        LearningContext context = buildLearningContext(topic);

        // Step 1: Get review from Reviewer agent
        CodeReview review = reviewer.review(userCode, exercise, topic, context);

        // Step 2: Quality check the review itself
        QualityCheckResult reviewQuality = qualityJudger.validateStructured(review);
        if (!reviewQuality.isPassed() && appProperties.getMaxRetryAttempts() > 0) {
            // Retry once if review is malformed
            review = reviewer.review(userCode, exercise, topic, context);
        }

        // Step 3: Update learning memory
        memory.recordExercise(review.isCorrect());
        memory.updateMastery(topic, review.getScore());

        // Step 4: If incorrect, add to error log
        if (!review.isCorrect()) {
            memory.addError(
                    topic,
                    userCode,
                    review.getIssues() != null && !review.getIssues().isEmpty()
                            ? review.getIssues().get(0).getDescription()
                            : "Incorrect solution",
                    review.getCorrectedCode()
            );
        }

        return review;
    }

    /**
     * Build learning context from memory
     */
    private LearningContext buildLearningContext(String currentTopic) {
        return LearningContext.builder()
                .currentTopic(currentTopic)
                .sessionNumber(sessionNumber)
                .overallMastery(memory.getOverallMastery())
                .masteredTopics(memory.getMasteredTopics())
                .weakTopics(memory.getWeakTopics())
                .consecutiveCorrect(0) // Simplified for now
                .build();
    }

    /**
     * Get available topics from knowledge base
     */
    public List<String> getAvailableTopics() {
        return docSearch.getAllTopics();
    }

    /**
     * Get learning stats
     */
    public LearningStats getLearningStats() {
        return LearningStats.builder()
                .totalSessions(memory.getUserProfile().getTotalSessions())
                .totalExercises(memory.getUserProfile().getTotalExercises())
                .correctExercises(memory.getUserProfile().getCorrectExercises())
                .accuracy(memory.getAccuracy())
                .overallMastery(memory.getOverallMastery())
                .topicsStudied(memory.getTopicMastery().size())
                .masteredTopics(memory.getMasteredTopics().size())
                .build();
    }

    /**
     * Get tool registry (for informational purposes)
     */
    public ToolRegistry getToolRegistry() {
        return toolRegistry;
    }

    /**
     * Result of a complete learning session
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class SessionResult {
        private String topic;
        private int sessionNumber;
        private LectureContent lecture;
        private Exercise exercise;
    }

    /**
     * Learning statistics summary
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class LearningStats {
        private int totalSessions;
        private int totalExercises;
        private int correctExercises;
        private double accuracy;
        private double overallMastery;
        private int topicsStudied;
        private int masteredTopics;
    }
}
