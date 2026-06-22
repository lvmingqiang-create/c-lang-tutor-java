package com.clangtutor;

import com.clangtutor.orchestrator.Orchestrator;
import com.clangtutor.orchestrator.Orchestrator.*;
import com.clangtutor.tools.ToolRegistry;
import com.clangtutor.utils.Schema.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Scanner;

/**
 * CLI Interface for C Language Tutor
 * 
 * Provides a command-line interface for interacting with the multi-agent system.
 * This is the entry point for users to interact with the learning system.
 * 
 * Commands:
 * - learn <topic> : Start a learning session on a topic
 * - topics        : List available topics
 * - stats         : Show learning statistics
 * - tools         : List available MCP tools
 * - help          : Show help message
 * - exit          : Exit the program
 */
@Component
public class CliRunner implements CommandLineRunner {

    private final Orchestrator orchestrator;
    private final Scanner scanner;

    public CliRunner(Orchestrator orchestrator) {
        this.orchestrator = orchestrator;
        this.scanner = new Scanner(System.in);
    }

    @Override
    public void run(String... args) {
        System.out.println("""
            ╔══════════════════════════════════════════╗
            ║        C Language AI Tutor               ║
            ║  Multi-Agent Learning System             ║
            ╚══════════════════════════════════════════╝
            
            Type 'help' for available commands.
            """);

        boolean running = true;
        while (running) {
            System.out.print("\n> ");
            String input = scanner.nextLine().trim();
            
            if (input.isEmpty()) continue;

            String[] parts = input.split("\\s+", 2);
            String command = parts[0].toLowerCase();
            String argument = parts.length > 1 ? parts[1] : "";

            switch (command) {
                case "learn" -> handleLearn(argument);
                case "topics" -> handleTopics();
                case "stats" -> handleStats();
                case "tools" -> handleTools();
                case "help" -> printHelp();
                case "exit", "quit" -> {
                    running = false;
                    System.out.println("\nGoodbye! Keep coding! 👋");
                }
                default -> System.out.println("Unknown command. Type 'help' for options.");
            }
        }
    }

    private void handleLearn(String topicInput) {
        String topic;
        if (topicInput == null || topicInput.isEmpty()) {
            // Interactive topic selection
            System.out.println("\nAvailable topics:");
            List<String> topics = orchestrator.getAvailableTopics();
            if (topics.isEmpty()) {
                System.out.println("(No topics found in knowledge base)");
                System.out.print("Enter a topic to learn: ");
                topic = scanner.nextLine().trim();
            } else {
                for (int i = 0; i < topics.size(); i++) {
                    System.out.printf("  %d. %s%n", i + 1, topics.get(i));
                }
                System.out.print("\nSelect a topic number or enter custom topic: ");
                String selection = scanner.nextLine().trim();
                
                try {
                    int idx = Integer.parseInt(selection) - 1;
                    if (idx >= 0 && idx < topics.size()) {
                        topic = topics.get(idx);
                    } else {
                        topic = selection;
                    }
                } catch (NumberFormatException e) {
                    topic = selection;
                }
            }
        } else {
            topic = topicInput;
        }

        // Ask for difficulty
        System.out.print("Difficulty (easy/medium/hard) [easy]: ");
        String difficulty = scanner.nextLine().trim().toLowerCase();
        if (difficulty.isEmpty()) difficulty = "easy";

        System.out.printf("%nStarting lesson on '%s'...%n%n", topic);

        // Run the learning session
        SessionResult session = orchestrator.runLearningSession(topic, difficulty);

        // Display lecture
        LectureContent lecture = session.getLecture();
        System.out.println("=".repeat(60));
        System.out.printf("  LESSON: %s%n", lecture.getTopic());
        System.out.println("=".repeat(60));
        System.out.println("\n📚 Concept:");
        System.out.println(lecture.getConceptExplanation());
        
        System.out.println("\n🔑 Key Points:");
        for (int i = 0; i < lecture.getKeyPoints().size(); i++) {
            System.out.printf("  %d. %s%n", i + 1, lecture.getKeyPoints().get(i));
        }
        
        System.out.println("\n💻 Code Example:");
        System.out.println("```c");
        System.out.println(lecture.getCodeExample());
        System.out.println("```");
        
        System.out.println("\n📝 Explanation:");
        System.out.println(lecture.getCodeExplanation());
        
        if (lecture.getCommonMistakes() != null && !lecture.getCommonMistakes().isEmpty()) {
            System.out.println("\n⚠️  Common Mistakes:");
            for (String mistake : lecture.getCommonMistakes()) {
                System.out.printf("  - %s%n", mistake);
            }
        }
        
        if (lecture.getBestPractices() != null && !lecture.getBestPractices().isEmpty()) {
            System.out.println("\n✨ Best Practices:");
            System.out.println(lecture.getBestPractices());
        }

        // Display exercise
        Exercise exercise = session.getExercise();
        System.out.println("\n" + "=".repeat(60));
        System.out.println("  🎯 EXERCISE");
        System.out.println("=".repeat(60));
        System.out.printf("%nTitle: %s%n", exercise.getTitle());
        System.out.printf("Difficulty: %s%n", exercise.getDifficulty());
        System.out.printf("%nDescription:%n%s%n", exercise.getDescription());
        
        System.out.println("\nStarter Code:");
        System.out.println("```c");
        System.out.println(exercise.getStarterCode());
        System.out.println("```");
        
        System.out.printf("%nExpected: %s%n", exercise.getExpectedOutputDescription());

        if (exercise.getHint() != null && !exercise.getHint().isEmpty()) {
            System.out.print("\n💡 Hint: ");
            System.out.println(exercise.getHint());
        }

        // Get user's code submission
        System.out.println("\n--- Your Turn ---");
        System.out.println("Enter your code (type 'done' on a new line when finished):");
        StringBuilder userCode = new StringBuilder();
        String line;
        while (!(line = scanner.nextLine()).equals("done")) {
            userCode.append(line).append("\n");
        }

        // Review the submission
        System.out.println("\n🔍 Reviewing your code...\n");
        
        CodeReview review = orchestrator.reviewSubmission(
                userCode.toString(), topic, exercise);

        // Display review
        System.out.println("=".repeat(60));
        System.out.println("  📊 CODE REVIEW");
        System.out.println("=".repeat(60));
        
        System.out.printf("%nScore: %d/100%n", review.getScore());
        System.out.printf("Correct: %s%n%n", review.isCorrect() ? "✅ Yes" : "❌ No");
        
        System.out.println("Feedback:");
        System.out.println(review.getOverallFeedback());
        
        if (review.getIssues() != null && !review.getIssues().isEmpty()) {
            System.out.println("\n🔍 Issues Found:");
            for (ReviewItem item : review.getIssues()) {
                String severityIcon = switch (item.getSeverity()) {
                    case "high" -> "🔴";
                    case "medium" -> "🟡";
                    case "low" -> "🟢";
                    default -> "⚪";
                };
                System.out.printf("  %s [%s] %s%n", severityIcon, item.getType(), item.getDescription());
                if (item.getSuggestion() != null) {
                    System.out.printf("     → %s%n", item.getSuggestion());
                }
            }
        }
        
        if (review.getCorrectedCode() != null && !review.getCorrectedCode().isEmpty()) {
            System.out.println("\n✅ Corrected Code:");
            System.out.println("```c");
            System.out.println(review.getCorrectedCode());
            System.out.println("```");
        }
        
        if (review.getExplanation() != null && !review.getExplanation().isEmpty()) {
            System.out.println("\n📖 Explanation:");
            System.out.println(review.getExplanation());
        }
        
        if (review.getLearningPoints() != null && !review.getLearningPoints().isEmpty()) {
            System.out.println("\n🎓 Key Learning Points:");
            for (String point : review.getLearningPoints()) {
                System.out.printf("  • %s%n", point);
            }
        }
        
        if (review.getNextTopicSuggestion() != null && !review.getNextTopicSuggestion().isEmpty()) {
            System.out.printf("%n🔮 Suggested next topic: %s%n", review.getNextTopicSuggestion());
        }
    }

    private void handleTopics() {
        List<String> topics = orchestrator.getAvailableTopics();
        System.out.println("\n📚 Available Topics:");
        if (topics.isEmpty()) {
            System.out.println("  (No topics in knowledge base)");
        } else {
            for (int i = 0; i < topics.size(); i++) {
                System.out.printf("  %d. %s%n", i + 1, topics.get(i));
            }
        }
    }

    private void handleStats() {
        LearningStats stats = orchestrator.getLearningStats();
        System.out.println("\n📊 Learning Statistics:");
        System.out.printf("  Sessions:        %d%n", stats.getTotalSessions());
        System.out.printf("  Exercises:       %d total, %d correct%n", 
                stats.getTotalExercises(), stats.getCorrectExercises());
        System.out.printf("  Accuracy:        %.1f%%%n", stats.getAccuracy());
        System.out.printf("  Overall Mastery: %.1f%%%n", stats.getOverallMastery());
        System.out.printf("  Topics Studied:  %d (%d mastered)%n", 
                stats.getTopicsStudied(), stats.getMasteredTopics());
    }

    private void handleTools() {
        ToolRegistry tools = orchestrator.getToolRegistry();
        System.out.println("\n🔧 Available MCP Tools:");
        System.out.println(tools.getToolDescriptions());
    }

    private void printHelp() {
        System.out.println("""
            
            📖 Available Commands:
            
              learn [topic]   Start a learning session
              topics          List available topics
              stats           Show your learning statistics
              tools           Show available MCP tools
              help            Show this help message
              exit            Exit the program
            
            Example:
              learn variables
              learn "if statements"
            """);
    }
}
