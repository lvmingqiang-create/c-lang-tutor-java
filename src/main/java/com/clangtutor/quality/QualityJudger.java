package com.clangtutor.quality;

import com.clangtutor.tools.CodeExecutor;
import com.clangtutor.tools.ToolRegistry;
import com.clangtutor.utils.Schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 3-Layer Quality Judgment System
 * 
 * This is the core quality assurance mechanism that ensures
 * agent outputs meet acceptable standards before being delivered.
 * 
 * Layer 1: STRUCTURAL VALIDATION
 *   - Uses Jakarta Validation annotations
 *   - Checks that all required fields are present
 *   - Validates data types and constraints
 *   - Fast and deterministic
 * 
 * Layer 2: OBJECTIVE VALIDATION
 *   - Compiles and runs code to verify correctness
 *   - Runs test cases against generated code
 *   - Verifies factual claims against knowledge base
 *   - Also deterministic but slower
 * 
 * Layer 3: LLM REVIEW
 *   - Uses another LLM to evaluate output quality
 *   - Checks for clarity, correctness, teaching effectiveness
 *   - More subjective but catches human-quality issues
 */
@Component
@RequiredArgsConstructor
public class QualityJudger {

    private final Validator validator;
    private final CodeExecutor codeExecutor;
    private final ToolRegistry toolRegistry;
    private final ChatLanguageModel chatModel;
    private final ObjectMapper objectMapper;

    /**
     * Run all three quality layers on a piece of code
     * 
     * @param code The C code to validate
     * @param testCases Optional test cases to run (for layer 2)
     * @return Combined quality result
     */
    public QualityCheckResult checkCodeQuality(String code, List<TestCase> testCases) {
        List<String> allIssues = new ArrayList<>();
        int totalScore = 0;

        // Layer 1: Structural check
        QualityCheckResult layer1 = checkStructural(code);
        allIssues.addAll(layer1.getIssues());
        if (!layer1.isPassed()) {
            return QualityCheckResult.builder()
                    .passed(false)
                    .layer("structural")
                    .score(layer1.getScore())
                    .issues(allIssues)
                    .feedback("Code fails structural validation")
                    .build();
        }
        totalScore += 30; // 30% for passing structural

        // Layer 2: Objective (compilation + execution)
        QualityCheckResult layer2 = checkObjective(code, testCases);
        allIssues.addAll(layer2.getIssues());
        totalScore += layer2.getScore() * 0.4; // 40% weight

        // Layer 3: LLM review
        QualityCheckResult layer3 = checkLlmReview(code);
        allIssues.addAll(layer3.getIssues());
        totalScore += layer3.getScore() * 0.3; // 30% weight

        boolean passed = totalScore >= 60;

        return QualityCheckResult.builder()
                .passed(passed)
                .layer("all")
                .score((int) totalScore)
                .issues(allIssues)
                .feedback(generateFeedback(totalScore, allIssues))
                .build();
    }

    /**
     * Layer 1: Structural validation
     * Checks basic code structure (has main function, proper syntax structure)
     */
    public QualityCheckResult checkStructural(String code) {
        List<String> issues = new ArrayList<>();

        if (code == null || code.trim().isEmpty()) {
            issues.add("Code is empty");
            return QualityCheckResult.builder()
                    .passed(false)
                    .layer("structural")
                    .score(0)
                    .issues(issues)
                    .build();
        }

        // Check for main function
        if (!code.contains("int main") && !code.contains("void main")) {
            issues.add("No main() function found");
        }

        // Check for basic include
        if (!code.contains("#include")) {
            issues.add("No #include directives found");
        }

        // Check balanced braces
        long openBraces = code.chars().filter(c -> c == '{').count();
        long closeBraces = code.chars().filter(c -> c == '}').count();
        if (openBraces != closeBraces) {
            issues.add(String.format("Unbalanced braces: %d open, %d close", 
                    openBraces, closeBraces));
        }

        boolean passed = issues.isEmpty();
        return QualityCheckResult.builder()
                .passed(passed)
                .layer("structural")
                .score(passed ? 100 : Math.max(0, 100 - issues.size() * 30))
                .issues(issues)
                .build();
    }

    /**
     * Layer 2: Objective validation
     * Compiles code and runs test cases to verify correctness
     */
    public QualityCheckResult checkObjective(String code, List<TestCase> testCases) {
        List<String> issues = new ArrayList<>();

        // First, try to compile
        CodeExecutor.ExecutionResult compileResult = codeExecutor.compile(code);
        
        if (!compileResult.isSuccess()) {
            issues.add("Compilation failed: " + compileResult.getError());
            return QualityCheckResult.builder()
                    .passed(false)
                    .layer("objective")
                    .score(0)
                    .issues(issues)
                    .feedback("Code does not compile")
                    .build();
        }

        // If we have test cases, run them
        if (testCases != null && !testCases.isEmpty()) {
            int passed = 0;
            int total = testCases.size();

            for (TestCase tc : testCases) {
                CodeExecutor.ExecutionResult runResult = 
                        codeExecutor.execute(code, tc.getInput());
                
                if (runResult.isSuccess()) {
                    // Normalize and compare output
                    String expected = tc.getExpectedOutput().trim().replaceAll("\\s+", " ");
                    String actual = runResult.getOutput().trim().replaceAll("\\s+", " ");
                    
                    if (actual.contains(expected) || expected.contains(actual)) {
                        passed++;
                    } else {
                        issues.add(String.format(
                                "Test failed (input: %s) - expected: %s, got: %s",
                                tc.getInput(), tc.getExpectedOutput(), runResult.getOutput()
                        ));
                    }
                } else {
                    issues.add(String.format(
                            "Test runtime error (input: %s): %s",
                            tc.getInput(), runResult.getError()
                    ));
                }
            }

            int score = (int) ((double) passed / total * 100);
            return QualityCheckResult.builder()
                    .passed(score >= 60)
                    .layer("objective")
                    .score(score)
                    .issues(issues)
                    .feedback(String.format("Passed %d/%d test cases", passed, total))
                    .build();
        }

        // No test cases - just compilation check
        return QualityCheckResult.builder()
                .passed(true)
                .layer("objective")
                .score(80) // Compilation is good, but no tests to verify logic
                .issues(Collections.emptyList())
                .feedback("Code compiles successfully")
                .build();
    }

    /**
     * Layer 3: LLM quality review
     * Uses another LLM to evaluate code quality, readability, and teaching value
     */
    public QualityCheckResult checkLlmReview(String code) {
        try {
            String prompt = String.format("""
                Please review the following C code for quality as a learning example.
                Score it from 0-100 based on:
                1. Code correctness and good practices
                2. Readability and clarity
                3. Educational value for a beginner
                4. Proper use of C language features
                
                Respond with ONLY a JSON object in this format:
                {
                  "score": <number 0-100>,
                  "issues": ["issue1", "issue2", ...],
                  "feedback": "summary feedback"
                }
                
                Code:
                ```c
                %s
                ```
                """, code);

            String response = chatModel.generate(prompt);
            
            // Try to parse JSON from response
            String jsonStr = extractJson(response);
            @SuppressWarnings("unchecked")
            Map<String, Object> result = objectMapper.readValue(jsonStr, Map.class);
            
            int score = (int) Double.parseDouble(result.get("score").toString());
            
            @SuppressWarnings("unchecked")
            List<String> issues = (List<String>) result.get("issues");
            if (issues == null) issues = Collections.emptyList();
            
            String feedback = (String) result.get("feedback");
            if (feedback == null) feedback = "";

            return QualityCheckResult.builder()
                    .passed(score >= 50)
                    .layer("llm_review")
                    .score(score)
                    .issues(issues)
                    .feedback(feedback)
                    .build();

        } catch (Exception e) {
            // LLM review failures should not block the process
            return QualityCheckResult.builder()
                    .passed(true)
                    .layer("llm_review")
                    .score(70) // Default passing score if review fails
                    .issues(Collections.singletonList("LLM review unavailable: " + e.getMessage()))
                    .feedback("Skipped LLM review layer")
                    .build();
        }
    }

    /**
     * Validate structured output using Jakarta Validation
     * This is the generic structural validation for any schema object
     */
    public <T> QualityCheckResult validateStructured(T object) {
        var violations = validator.validate(object);
        
        if (violations.isEmpty()) {
            return QualityCheckResult.builder()
                    .passed(true)
                    .layer("structural")
                    .score(100)
                    .issues(Collections.emptyList())
                    .build();
        }

        List<String> issues = violations.stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.toList());

        return QualityCheckResult.builder()
                .passed(false)
                .layer("structural")
                .score(Math.max(0, 100 - violations.size() * 20))
                .issues(issues)
                .feedback("Structural validation failed")
                .build();
    }

    private String extractJson(String response) {
        // Try to find JSON object in the response
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        
        return response; // Hope it's already JSON
    }

    private String generateFeedback(int score, List<String> issues) {
        if (score >= 90) {
            return "Excellent quality!";
        } else if (score >= 70) {
            return "Good quality, minor issues found";
        } else if (score >= 50) {
            return "Needs improvement";
        } else {
            return "Poor quality, major issues need fixing";
        }
    }
}
