package com.clangtutor.agents;

import com.clangtutor.tools.CodeExecutor;
import com.clangtutor.tools.ToolRegistry;
import com.clangtutor.utils.Schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Reviewer Agent
 * 
 * Responsible for reviewing student code and providing feedback.
 * 
 * Core responsibilities:
 * - Analyze student code for correctness
 * - Identify syntax errors, logic errors, and style issues
 * - Provide constructive feedback
 * - Suggest improvements and best practices
 * - Assign a score reflecting the quality
 * - Suggest next topics to learn
 * 
 * This is the most complex agent as it needs to evaluate code quality
 * and provide educational feedback.
 */
@Component
@RequiredArgsConstructor
public class ReviewerAgent {

    private final ChatLanguageModel chatModel;
    private final ToolRegistry toolRegistry;
    private final CodeExecutor codeExecutor;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
        You are a patient C programming tutor. Your job is to review student code
        and provide constructive, educational feedback.
        
        Your review style:
        - Start with what the student did well (positive reinforcement)
        - Clearly identify issues, categorized by type
        - Explain WHY something is wrong, not just that it's wrong
        - Provide corrected code with explanations
        - Highlight learning points for future improvement
        - Be encouraging but honest about quality
        - Suggest the next logical topic to learn
        
        Always think from a beginner's perspective - what would help them learn?
        """;

    /**
     * Review student code
     * 
     * @param userCode The code written by the student
     * @param exercise The exercise the student was working on
     * @param topic The topic being studied
     * @param learningContext Optional learner context
     * @return Structured code review
     */
    public CodeReview review(String userCode, Exercise exercise, String topic,
                             LearningContext learningContext) {
        // Step 1: Run the code objectively first
        CodeExecutor.ExecutionResult executionResult = 
                codeExecutor.execute(userCode, 
                    exercise != null && !exercise.getTestCases().isEmpty() 
                        ? exercise.getTestCases().get(0).getInput() 
                        : "");

        // Step 2: Build context for LLM review
        String contextStr = "";
        if (learningContext != null) {
            contextStr = String.format("""
                Learner context:
                - Current mastery level: %.1f%%
                - Overall accuracy: %.1f%%
                - Session number: %d
                """,
                    learningContext.getOverallMastery(),
                    learningContext.getOverallMastery(),
                    learningContext.getSessionNumber()
            );
        }

        String exerciseContext = "";
        if (exercise != null) {
            exerciseContext = String.format("""
                Exercise: %s
                Description: %s
                Difficulty: %s
                
                Expected behavior: %s
                """,
                    exercise.getTitle(),
                    exercise.getDescription(),
                    exercise.getDifficulty(),
                    exercise.getExpectedOutputDescription()
            );
        }

        String executionStr = String.format("""
            Code execution results:
            - Compilation successful: %b
            - Exit code: %d
            - Output: %s
            - Errors: %s
            """,
                executionResult.isSuccess(),
                executionResult.getExitCode(),
                executionResult.getOutput() == null ? "(none)" : executionResult.getOutput(),
                executionResult.getError() == null ? "(none)" : executionResult.getError()
        );

        // Step 3: Generate review
        String prompt = String.format("""
            %s
            
            %s
            
            Topic: %s
            
            %s
            
            %s
            
            Student's code:
            ```c
            %s
            ```
            
            Please provide a thorough code review. Consider:
            1. Is the code correct? Does it solve the problem?
            2. Are there syntax errors?
            3. Are there logical errors?
            4. Is the code style good?
            5. Are there best practices being followed or violated?
            6. What can the student learn from this?
            
            Respond with ONLY a JSON object in this exact format:
            {
              "correct": true/false,
              "score": <0-100>,
              "overallFeedback": "summary of the review",
              "issues": [
                {
                  "type": "syntax|logic|style|best_practice",
                  "severity": "low|medium|high",
                  "description": "description of the issue",
                  "suggestion": "how to fix it",
                  "lineNumber": <line number or null>
                }
              ],
              "correctedCode": "corrected version of the code",
              "explanation": "explanation of the key fixes and why they matter",
              "learningPoints": ["learning point 1", "learning point 2"],
              "nextTopicSuggestion": "suggested next topic to learn"
            }
            """,
                SYSTEM_PROMPT,
                contextStr,
                topic,
                exerciseContext,
                executionStr,
                userCode
        );

        String response = chatModel.generate(prompt);
        return parseReviewResponse(response, userCode, executionResult);
    }

    /**
     * Simplified review without exercise context
     */
    public CodeReview review(String userCode, String topic) {
        return review(userCode, null, topic, null);
    }

    /**
     * Parse LLM response into CodeReview object
     */
    private CodeReview parseReviewResponse(String response, String userCode,
                                           CodeExecutor.ExecutionResult execResult) {
        try {
            String jsonStr = extractJson(response);
            return objectMapper.readValue(jsonStr, CodeReview.class);
        } catch (Exception e) {
            // Fallback review
            int baseScore = execResult.isSuccess() ? 70 : 30;
            
            return CodeReview.builder()
                    .correct(execResult.isSuccess())
                    .score(baseScore)
                    .overallFeedback("Code analysis complete. " + 
                            (execResult.isSuccess() ? "Code runs successfully." : "Code has errors."))
                    .issues(List.of(
                            ReviewItem.builder()
                                    .type(execResult.isSuccess() ? "style" : "syntax")
                                    .severity(execResult.isSuccess() ? "low" : "high")
                                    .description(execResult.getError() != null 
                                            ? execResult.getError() 
                                            : "General feedback")
                                    .suggestion("Review and fix the issues")
                                    .build()
                    ))
                    .correctedCode(userCode)
                    .explanation(execResult.isSuccess() 
                            ? "Code compiles and runs." 
                            : "Code has compilation errors: " + execResult.getError())
                    .learningPoints(List.of("Practice makes perfect!"))
                    .nextTopicSuggestion("Continue with more practice")
                    .build();
        }
    }

    private String extractJson(String response) {
        int start = response.indexOf('{');
        int end = response.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return response.substring(start, end + 1);
        }
        return response;
    }
}
