package com.clangtutor.tools;

import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Document Search Tool - MCP Tool Implementation
 * 
 * Searches the C language knowledge base for relevant information.
 * Currently uses keyword-based search (BM25-like scoring).
 * Can be upgraded to vector search (RAG) for better semantics.
 * 
 * This is the knowledge retrieval component used by the Lecturer agent
 * to ensure accurate, referenced information delivery.
 */
@Component
public class DocSearch {

    @Value("${app.knowledge-path:./knowledge}")
    private String knowledgePath;

    private Map<String, String> documents = new HashMap<>();

    /**
     * Load all knowledge base documents on startup
     */
    @PostConstruct
    public void loadDocuments() {
        Path path = Paths.get(knowledgePath);
        if (!Files.exists(path)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(path)) {
            paths.filter(Files::isRegularFile)
                 .filter(p -> p.toString().endsWith(".md"))
                 .forEach(p -> {
                     try {
                         String content = Files.readString(p);
                         String title = p.getFileName().toString().replace(".md", "");
                         documents.put(title, content);
                     } catch (IOException e) {
                         // Skip unreadable files
                     }
                 });
        } catch (IOException e) {
            // Knowledge base loading failed, will work with empty docs
        }
    }

    /**
     * Search knowledge base for relevant content
     * Uses simple TF-IDF-like scoring based on keyword matching
     * 
     * @param query Search query string
     * @param maxResults Maximum number of results to return
     * @return List of search results with relevance score
     */
    public List<SearchResult> search(String query, int maxResults) {
        if (documents.isEmpty()) {
            return Collections.emptyList();
        }

        String[] queryTerms = query.toLowerCase().split("\\s+");
        List<SearchResult> results = new ArrayList<>();

        for (Map.Entry<String, String> entry : documents.entrySet()) {
            String title = entry.getKey();
            String content = entry.getValue();
            String lowerContent = content.toLowerCase();

            // Calculate relevance score
            double score = 0;
            for (String term : queryTerms) {
                if (term.length() < 2) continue;
                
                // Title match has higher weight
                if (title.toLowerCase().contains(term)) {
                    score += 3.0;
                }
                
                // Count occurrences in content
                long count = lowerContent.lines()
                        .filter(line -> line.contains(term))
                        .count();
                score += count * 1.0;
            }

            if (score > 0) {
                // Get the most relevant snippet
                String snippet = extractRelevantSnippet(content, queryTerms);
                
                results.add(SearchResult.builder()
                        .title(title)
                        .snippet(snippet)
                        .score(score)
                        .build());
            }
        }

        // Sort by score descending
        results.sort((a, b) -> Double.compare(b.getScore(), a.getScore()));

        return results.stream()
                .limit(maxResults)
                .collect(Collectors.toList());
    }

    /**
     * Search with default max results
     */
    public List<SearchResult> search(String query) {
        return search(query, 3);
    }

    /**
     * Get full document by title
     */
    public String getDocument(String title) {
        return documents.getOrDefault(title, "");
    }

    /**
     * Get all available topics
     */
    public List<String> getAllTopics() {
        return new ArrayList<>(documents.keySet());
    }

    /**
     * Extract the most relevant snippet from a document
     * Finds the paragraph containing the most query terms
     */
    private String extractRelevantSnippet(String content, String[] queryTerms) {
        String[] paragraphs = content.split("\\n\\n");
        
        String bestParagraph = "";
        int bestScore = 0;

        for (String paragraph : paragraphs) {
            int score = 0;
            String lowerPara = paragraph.toLowerCase();
            
            for (String term : queryTerms) {
                if (lowerPara.contains(term)) {
                    score++;
                }
            }

            if (score > bestScore) {
                bestScore = score;
                bestParagraph = paragraph;
            }
        }

        // Truncate if too long
        if (bestParagraph.length() > 500) {
            return bestParagraph.substring(0, 500) + "...";
        }
        
        return bestParagraph;
    }

    /**
     * Search result with relevance information
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SearchResult {
        private String title;
        private String snippet;
        private double score;
    }
}
