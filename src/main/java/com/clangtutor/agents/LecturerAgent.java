package com.clangtutor.agents;

import com.clangtutor.tools.DocSearch;
import com.clangtutor.tools.ToolRegistry;
import com.clangtutor.utils.Schema.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Lecturer Agent
 * 
 * Responsible for explaining C language concepts clearly.
 * 
 * Core responsibilities:
 * - Search knowledge base for accurate information
 * - Explain concepts in clear, beginner-friendly language
 * - Provide code examples with explanations
 * - Highlight common mistakes and best practices
 * 
 * This agent uses the doc_search MCP tool to ensure accuracy.
 */
@Component
@RequiredArgsConstructor
public class LecturerAgent {

    private final ChatLanguageModel chatModel;
    private final ToolRegistry toolRegistry;
    private final DocSearch docSearch;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
        You are an experienced C programming teacher. Your job is to explain 
        C language concepts clearly and effectively to beginners.
        
        Your teaching style:
        - Start with simple, intuitive explanations before formal definitions
        - Use real-world analogies when helpful
        - Always provide practical, runnable code examples
        - Point out common mistakes beginners make
        - Highlight best practices
        - Keep explanations concise but thorough
        
        Structure your responses according to the required JSON format.
        """;

    /**
     * Generate a lecture on a given topic
     * 
     * @param topic The C language topic to teach
     * @param difficulty Difficulty level (beginner, intermediate, advanced)
     * @param learningContext Optional context about the learner's progress
     * @return Structured lecture content
     */
    public LectureContent teach(String topic, String difficulty, 
                                LearningContext learningContext) {
        // Step 1: Search knowledge base for reference material
        List<DocSearch.SearchResult> knowledge = docSearch.search(topic, 3);
        String knowledgeStr = knowledge.stream()
                .map(r -> "## " + r.getTitle() + "\n" + r.getSnippet())
                .collect(Collectors.joining("\n\n"));

        // Step 2: Build prompt with context
        String contextStr = "";
        if (learningContext != null) {
            contextStr = String.format("""
                Learner context:
                - Current mastery level: %.1f%%
                - Mastered topics: %s
                - Weak topics: %s
                - Session number: %d
                """,
                    learningContext.getOverallMastery(),
                    String.join(", ", learningContext.getMasteredTopics()),
                    String.join(", ", learningContext.getWeakTopics()),
                    learningContext.getSessionNumber()
            );
        }

        String prompt = String.format("""
            %s
            
            %s
            
            Reference material from knowledge base:
            %s
            
            Please create a %s-level lesson on the topic: "%s"
            
            Respond with ONLY a JSON object in this exact format:
            {
              "topic": "topic name",
              "conceptExplanation": "clear explanation of the concept",
              "keyPoints": ["point 1", "point 2", "point 3"],
              "codeExample": "complete, runnable C code example",
              "codeExplanation": "explanation of what the code does and why",
              "commonMistakes": ["mistake 1", "mistake 2"],
              "bestPractices": "summary of best practices for this topic"
            }
            """,
                SYSTEM_PROMPT,
                contextStr,
                knowledgeStr.isEmpty() ? "No reference material available." : knowledgeStr,
                difficulty,
                topic
        );

        // Step 3: Generate lecture
        String response = chatModel.generate(prompt);

        // Step 4: Parse structured output
        return parseLectureResponse(response, topic);
    }

    /**
     * Simplified teach method without learning context
     */
    public LectureContent teach(String topic) {
        return teach(topic, "beginner", null);
    }

    /**
     * Parse LLM response into LectureContent object
     * Includes fallback logic in case of malformed output
     */
    private LectureContent parseLectureResponse(String response, String topic) {
        try {
            // Try to extract and parse JSON
            String jsonStr = extractJson(response);
            return objectMapper.readValue(jsonStr, LectureContent.class);
        } catch (Exception e) {
            // Fallback: create a basic lecture
            return LectureContent.builder()
                    .topic(topic)
                    .conceptExplanation(response)
                    .keyPoints(List.of("Key concept 1", "Key concept 2"))
                    .codeExample("// Example code not available")
                    .codeExplanation("Code explanation not available")
                    .commonMistakes(List.of("Common mistake 1"))
                    .bestPractices("Follow standard C programming practices")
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
