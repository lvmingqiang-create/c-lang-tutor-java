package com.clangtutor.tools;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.util.UUID;

/**
 * Code Execution Tool - MCP Tool Implementation
 * 
 * Executes C code by:
 * 1. Writing code to a temporary .c file
 * 2. Compiling with gcc
 * 3. Running with optional input
 * 4. Capturing output and errors
 * 
 * This provides OBJECTIVE validation (Layer 2 of quality system):
 * Does the code actually compile and run correctly?
 */
@Component
public class CodeExecutor {

    private static final String TEMP_DIR = System.getProperty("java.io.tmpdir") + "/clang-tutor";

    /**
     * Execute C code with optional input
     * 
     * @param code The C source code to compile and run
     * @param stdin Input to pass to the program (optional)
     * @return ExecutionResult with output, errors, and exit code
     */
    public ExecutionResult execute(String code, String stdin) {
        // Ensure temp directory exists
        try {
            Files.createDirectories(Paths.get(TEMP_DIR));
        } catch (IOException e) {
            return ExecutionResult.builder()
                    .success(false)
                    .error("Failed to create temp directory: " + e.getMessage())
                    .build();
        }

        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        Path sourceFile = Paths.get(TEMP_DIR, "program_" + uniqueId + ".c");
        Path executableFile = Paths.get(TEMP_DIR, "program_" + uniqueId);

        try {
            // Step 1: Write source code to file
            Files.writeString(sourceFile, code);

            // Step 2: Compile with gcc
            ProcessBuilder compilePb = new ProcessBuilder(
                    "gcc", "-Wall", "-Werror", "-o", 
                    executableFile.toString(), sourceFile.toString()
            );
            Process compileProcess = compilePb.start();
            
            String compileError = readStream(compileProcess.getErrorStream());
            int compileExitCode = compileProcess.waitFor();

            if (compileExitCode != 0) {
                // Compilation failed
                return ExecutionResult.builder()
                        .success(false)
                        .compilationError(true)
                        .error(compileError)
                        .exitCode(compileExitCode)
                        .build();
            }

            // Step 3: Run the program
            ProcessBuilder runPb = new ProcessBuilder(executableFile.toString());
            Process runProcess = runPb.start();

            // Write stdin if provided
            if (stdin != null && !stdin.isEmpty()) {
                try (BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(runProcess.getOutputStream()))) {
                    writer.write(stdin);
                    writer.flush();
                }
            }

            String output = readStream(runProcess.getInputStream());
            String runError = readStream(runProcess.getErrorStream());
            int runExitCode = runProcess.waitFor();

            // Cleanup
            Files.deleteIfExists(sourceFile);
            Files.deleteIfExists(executableFile);

            return ExecutionResult.builder()
                    .success(runExitCode == 0)
                    .compilationError(false)
                    .output(output)
                    .error(runError)
                    .exitCode(runExitCode)
                    .build();

        } catch (IOException | InterruptedException e) {
            return ExecutionResult.builder()
                    .success(false)
                    .error("Execution error: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Simplified execution without stdin
     */
    public ExecutionResult execute(String code) {
        return execute(code, "");
    }

    /**
     * Just compile without running - for syntax checking
     */
    public ExecutionResult compile(String code) {
        try {
            Files.createDirectories(Paths.get(TEMP_DIR));
        } catch (IOException e) {
            return ExecutionResult.builder()
                    .success(false)
                    .error("Failed to create temp directory: " + e.getMessage())
                    .build();
        }

        String uniqueId = UUID.randomUUID().toString().substring(0, 8);
        Path sourceFile = Paths.get(TEMP_DIR, "check_" + uniqueId + ".c");
        Path executableFile = Paths.get(TEMP_DIR, "check_" + uniqueId);

        try {
            Files.writeString(sourceFile, code);

            ProcessBuilder compilePb = new ProcessBuilder(
                    "gcc", "-Wall", "-fsyntax-only", sourceFile.toString()
            );
            Process compileProcess = compilePb.start();
            
            String compileError = readStream(compileProcess.getErrorStream());
            int compileExitCode = compileProcess.waitFor();

            Files.deleteIfExists(sourceFile);
            Files.deleteIfExists(executableFile);

            return ExecutionResult.builder()
                    .success(compileExitCode == 0)
                    .compilationError(compileExitCode != 0)
                    .error(compileError)
                    .exitCode(compileExitCode)
                    .build();

        } catch (IOException | InterruptedException e) {
            return ExecutionResult.builder()
                    .success(false)
                    .error("Compilation error: " + e.getMessage())
                    .build();
        }
    }

    private String readStream(InputStream stream) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString().trim();
    }

    /**
     * Result of code execution
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExecutionResult {
        private boolean success;
        private boolean compilationError;
        private String output;
        private String error;
        private int exitCode;
    }
}
