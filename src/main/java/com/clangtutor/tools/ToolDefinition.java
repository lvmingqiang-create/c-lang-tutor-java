package com.clangtutor.tools;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * MCP (Model Context Protocol) Style Tool System
 * 
 * This implements the MCP concept where tools are defined with:
 * - name: unique identifier
 * - description: what the tool does (for LLM understanding)
 * - inputSchema: JSON Schema of expected inputs
 * - handler: the actual function to execute
 * 
 * This is a simplified implementation using local function calls.
 * Can be upgraded to full MCP protocol (stdio/SSE) later.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ToolDefinition {
    
    /** Unique tool name */
    private String name;
    
    /** Human-readable description for the LLM */
    private String description;
    
    /** JSON Schema of input parameters */
    private String inputSchema;
    
    /** The method to invoke when tool is called */
    private Method handler;
    
    /** Target object instance for method invocation */
    private Object targetInstance;
}
