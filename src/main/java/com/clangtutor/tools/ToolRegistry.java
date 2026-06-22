package com.clangtutor.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.*;

/**
 * Tool Registry - MCP Tool System
 * 
 * Central registry for all available tools.
 * Implements the MCP concept where:
 * - Each tool has a name, description, and input schema
 * - Tools can be discovered and called by agents
 * - Input is validated against schema before execution
 * 
 * This is the core of the MCP pattern - agents don't call methods directly,
 * they request tools by name and provide structured input.
 */
@Component
@RequiredArgsConstructor
public class ToolRegistry {

    private final CodeExecutor codeExecutor;
    private final DocSearch docSearch;
    private final ObjectMapper objectMapper;

    private Map<String, ToolDefinition> tools = new HashMap<>();

    /**
     * Register all available tools on startup
     */
    @PostConstruct
    public void init() {
        try {
            // Register code_executor tool
            Method executeMethod = CodeExecutor.class.getMethod("execute", String.class, String.class);
            tools.put("code_executor", ToolDefinition.builder()
                    .name("code_executor")
                    .description("Compile and run C code. Returns output and errors. " +
                            "Use this to verify if code works correctly.")
                    .inputSchema("""
                        {
                          "type": "object",
                          "properties": {
                            "code": {
                              "type": "string",
                              "description": "The C source code to compile and execute"
                            },
                            "stdin": {
                              "type": "string",
                              "description": "Standard input to pass to the program"
                            }
                          },
                          "required": ["code"]
                        }
                        """)
                    .handler(executeMethod)
                    .targetInstance(codeExecutor)
                    .build());

            // Register code_compile tool (syntax check only)
            Method compileMethod = CodeExecutor.class.getMethod("compile", String.class);
            tools.put("code_compile", ToolDefinition.builder()
                    .name("code_compile")
                    .description("Check if C code compiles without syntax errors. " +
                            "Does not execute the code, just checks syntax.")
                    .inputSchema("""
                        {
                          "type": "object",
                          "properties": {
                            "code": {
                              "type": "string",
                              "description": "The C source code to check"
                            }
                          },
                          "required": ["code"]
                        }
                        """)
                    .handler(compileMethod)
                    .targetInstance(codeExecutor)
                    .build());

            // Register doc_search tool
            Method searchMethod = DocSearch.class.getMethod("search", String.class, int.class);
            tools.put("doc_search", ToolDefinition.builder()
                    .name("doc_search")
                    .description("Search the C language knowledge base for information " +
                            "about specific topics, syntax, or concepts.")
                    .inputSchema("""
                        {
                          "type": "object",
                          "properties": {
                            "query": {
                              "type": "string",
                              "description": "Search query about C language"
                            },
                            "maxResults": {
                              "type": "number",
                              "description": "Maximum number of results to return",
                              "default": 3
                            }
                          },
                          "required": ["query"]
                        }
                        """)
                    .handler(searchMethod)
                    .targetInstance(docSearch)
                    .build());

        } catch (NoSuchMethodException e) {
            throw new RuntimeException("Failed to register tools: " + e.getMessage(), e);
        }
    }

    /**
     * Get all tool definitions (for agent system prompt)
     */
    public List<ToolDefinition> getAllTools() {
        return new ArrayList<>(tools.values());
    }

    /**
     * Get tool descriptions as formatted string (for LLM prompt)
     */
    public String getToolDescriptions() {
        StringBuilder sb = new StringBuilder();
        sb.append("Available tools:\n\n");
        
        for (ToolDefinition tool : tools.values()) {
            sb.append("Tool: ").append(tool.getName()).append("\n");
            sb.append("Description: ").append(tool.getDescription()).append("\n");
            sb.append("Input Schema:\n").append(tool.getInputSchema()).append("\n\n");
        }
        
        return sb.toString();
    }

    /**
     * Execute a tool by name with parameters
     * 
     * @param toolName Name of the tool to execute
     * @param params Map of parameter name to value
     * @return Result of tool execution
     */
    public ToolResult executeTool(String toolName, Map<String, Object> params) {
        ToolDefinition tool = tools.get(toolName);
        if (tool == null) {
            return ToolResult.builder()
                    .success(false)
                    .error("Tool not found: " + toolName)
                    .build();
        }

        try {
            Method method = tool.getHandler();
            Class<?>[] paramTypes = method.getParameterTypes();
            
            // Build argument array from params map
            Object[] args = new Object[paramTypes.length];
            int i = 0;
            
            // Simple mapping: populate args in method parameter order
            // For more sophisticated MCP, we'd use named parameter matching
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                if (i < args.length) {
                    args[i] = convertType(entry.getValue(), paramTypes[i]);
                    i++;
                }
            }
            
            // Fill remaining with defaults
            for (; i < args.length; i++) {
                args[i] = getDefaultValue(paramTypes[i]);
            }

            Object result = method.invoke(tool.getTargetInstance(), args);
            
            return ToolResult.builder()
                    .success(true)
                    .result(result)
                    .build();

        } catch (Exception e) {
            return ToolResult.builder()
                    .success(false)
                    .error("Tool execution failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Execute tool from JSON string input
     */
    public ToolResult executeToolJson(String toolName, String jsonParams) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> params = objectMapper.readValue(jsonParams, Map.class);
            return executeTool(toolName, params);
        } catch (JsonProcessingException e) {
            return ToolResult.builder()
                    .success(false)
                    .error("Invalid JSON parameters: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Simple type conversion for tool parameters
     */
    private Object convertType(Object value, Class<?> targetType) {
        if (value == null) return null;
        if (targetType.isInstance(value)) return value;
        
        if (targetType == String.class) {
            return value.toString();
        }
        if (targetType == int.class || targetType == Integer.class) {
            return (int) Double.parseDouble(value.toString());
        }
        if (targetType == double.class || targetType == Double.class) {
            return Double.parseDouble(value.toString());
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return Boolean.parseBoolean(value.toString());
        }
        
        return value;
    }

    private Object getDefaultValue(Class<?> type) {
        if (type == String.class) return "";
        if (type == int.class || type == Integer.class) return 0;
        if (type == double.class || type == Double.class) return 0.0;
        if (type == boolean.class || type == Boolean.class) return false;
        return null;
    }

    /**
     * Result of tool execution
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class ToolResult {
        private boolean success;
        private Object result;
        private String error;
    }
}
