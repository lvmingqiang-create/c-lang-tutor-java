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
 * Examiner Agent
 * 
 * Responsible for creating exercises and test cases for the student.
 * 
 * Core responsibilities:
 * - Generate appropriate exercises based on topic and difficulty
 * - Create starter code to guide the student
 * - Design test cases to verify correctness
 * - Provide hints if needed
 * 
 * This agent's outputs go through Layer 2 quality check (objective validation)
 * to ensure the exercises are actually solvable and test cases are correct.
 */
@Component
@RequiredArgsConstructor
public class ExaminerAgent {

    private final ChatLanguageModel chatModel;
    private final ToolRegistry toolRegistry;
    private final CodeExecutor codeExecutor;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
        You are a C programming exam creator. Your job is to create high-quality
        programming exercises that test understanding of specific concepts.
        
        Your exercise design principles:
        - Match exercise difficulty to learner level
        - Start simple, progressively increase complexity
        - Provide clear requirements and expected output
        - Include starter code with hints but not the solution
        - Create multiple test cases covering edge cases
        - Ensure exercises are practical and build real skills
        - Include one hint that guides without giving away the answer
        
        All code must be valid, compilable C code.
        """;

    /**
     * Generate an exercise for a given topic
     * 
     * @param topic The C language topic to test
     * @param difficulty Difficulty level (easy, medium, hard)
     * @param learningContext Optional learner context
     * @return Structured exercise with test cases
     */
    public Exercise createExercise(String topic, String difficulty,
                                    LearningContext learningContext) {
        String contextStr = "";
        if (learningContext != null) {
            contextStr = String.format("""
                Learner context:
                - Current mastery of this topic: %.1f%%
                - Overall mastery: %.1f%%
                - Session number: %d
                """,
                    learningContext.getOverallMastery(),
                    learningContext.getOverallMastery(),
                    learningContext.getSessionNumber()
            );
        }

        String prompt = String.format("""
            %s
            
            %s
            
            Create a %s difficulty exercise on the topic: "%s"
            
            The exercise should:
            - Test understanding of the core concept
            - Require writing a complete C program
            - Have 2-3 test cases with specific inputs and outputs
            - Include a helpful hint (but not the solution)
            - Include starter code with the basic structure
            
            Respond with ONLY a JSON object in this exact format:
            {
              "title": "Exercise title",
              "difficulty": "easy|medium|hard",
              "description": "Clear description of what the program should do",
              "starterCode": "C code with blanks/hints for the student to fill in",
              "hint": "A helpful hint that guides without giving the answer",
              "expectedOutputDescription": "Description of what output to expect",
              "testCases": [
                {
                  "input": "sample input 1",
                  "expectedOutput": "expected output 1",
                  "description": "what this test case checks"
                },
                {
                  "input": "sample input 2",
                  "expectedOutput": "expected output 2",
                  "description": "what this test case checks"
                }
              ]
            }
            """,
                SYSTEM_PROMPT,
                contextStr,
                difficulty,
                topic
        );

        String response = chatModel.generate(prompt);
        return parseExerciseResponse(response, topic, difficulty);
    }

    /**
     * Simplified exercise creation
     */
    public Exercise createExercise(String topic) {
        return createExercise(topic, "easy", null);
    }

    /**
     * Verify that the exercise has a valid solution
     * Uses code execution to ensure test cases are correct
     * 
     * @param exercise The exercise to verify
     * @param solutionCode A reference solution
     * @return true if solution passes all test cases
     */
    public boolean verifyExercise(Exercise exercise, String solutionCode) {
        if (exercise.getTestCases() == null || exercise.getTestCases().isEmpty()) {
            return true; // No tests to verify
        }

        for (TestCase tc : exercise.getTestCases()) {
            CodeExecutor.ExecutionResult result = 
                    codeExecutor.execute(solutionCode, tc.getInput());
            
            if (!result.isSuccess()) {
                return false;
            }
            
            String expected = tc.getExpectedOutput().trim().toLowerCase();
            String actual = result.getOutput().trim().toLowerCase();
            
            if (!actual.contains(expected) && !expected.contains(actual)) {
                return false;
            }
        }
        
        return true;
    }

    /**
     * Parse LLM response into Exercise object
     */
    private Exercise parseExerciseResponse(String response, String topic, String difficulty) {
        try {
            String jsonStr = extractJson(response);
            Exercise exercise = objectMapper.readValue(jsonStr, Exercise.class);
            
            // Validate and ensure defaults
            if (exercise.getDifficulty() == null) {
                exercise.setDifficulty(difficulty);
            }
            
            return exercise;
        } catch (Exception e) {
            // Fallback exercise
            return Exercise.builder()
                    .title(topic + " Practice")
                    .difficulty(difficulty)
                    .description("Write a C program to demonstrate " + topic)
                    .starterCode("""
                        #include <stdio.h>
                        
                        int main() {
                            // Your code here
                            
                            return 0;
                        }
                        """)
                    .hint("Think about the basic structure of a C program")
                    .expectedOutputDescription("Program should run without errors")
                    .testCases(List.of(
                            TestCase.builder()
                                    .input("")
                                    .expectedOutput("")
                                    .description("Basic compilation test")
                                    .build()
                    ))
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
