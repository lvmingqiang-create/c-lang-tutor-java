package com.clangtutor.mcp;

import com.clangtutor.tools.ToolDefinition;
import com.clangtutor.tools.ToolRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * MCP (Model Context Protocol) Server
 * 
 * Implements the MCP protocol for exposing tools to LLMs.
 * Currently provides the protocol interface (JSON format),
 * but tools are executed locally rather than over stdio/SSE.
 * 
 * Can be upgraded to a full MCP server by adding:
 * - Stdio transport (for CLI-based MCP clients)
 * - SSE transport (for web-based MCP clients)
 * - Proper JSON-RPC 2.0 message handling
 * 
 * @see <a href="https://modelcontextprotocol.io/">MCP Specification</a>
 */
@Component
@RequiredArgsConstructor
public class McpServer {

    private final ToolRegistry toolRegistry;
    private final ObjectMapper objectMapper;

    /**
     * Handle an MCP request (JSON-RPC 2.0 format)
     * 
     * @param requestJson JSON-RPC request string
     * @return JSON-RPC response string
     */
    public String handleRequest(String requestJson) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> request = objectMapper.readValue(requestJson, Map.class);
            
            String method = (String) request.get("method");
            Object id = request.get("id");
            @SuppressWarnings("unchecked")
            Map<String, Object> params = (Map<String, Object>) request.get("params");

            return switch (method) {
                case "initialize" -> handleInitialize(id);
                case "tools/list" -> handleToolsList(id);
                case "tools/call" -> handleToolsCall(id, params);
                default -> createErrorResponse(id, -32601, "Method not found: " + method);
            };

        } catch (Exception e) {
            return createErrorResponse(null, -32700, "Parse error: " + e.getMessage());
        }
    }

    /**
     * Handle MCP initialize request
     */
    private String handleInitialize(Object id) {
        Map<String, Object> result = Map.of(
            "protocolVersion", "2024-11-05",
            "capabilities", Map.of(
                "tools", Map.of("listChanges", false)
            ),
            "serverInfo", Map.of(
                "name", "c-lang-tutor-mcp",
                "version", "1.0.0"
            )
        );
        return createSuccessResponse(id, result);
    }

    /**
     * Handle tools/list request
     * Returns all available tools with their schemas
     */
    private String handleToolsList(Object id) {
        List<ToolDefinition> tools = toolRegistry.getAllTools();
        
        List<Map<String, Object>> toolList = tools.stream()
                .map(tool -> Map.of(
                    "name", tool.getName(),
                    "description", tool.getDescription(),
                    "inputSchema", parseSchema(tool.getInputSchema())
                ))
                .toList();

        Map<String, Object> result = Map.of("tools", toolList);
        return createSuccessResponse(id, result);
    }

    /**
     * Handle tools/call request
     * Executes a tool by name with arguments
     */
    @SuppressWarnings("unchecked")
    private String handleToolsCall(Object id, Map<String, Object> params) {
        String toolName = (String) params.get("name");
        Map<String, Object> arguments = (Map<String, Object>) params.get("arguments");

        ToolRegistry.ToolResult result = toolRegistry.executeTool(toolName, arguments);

        if (result.isSuccess()) {
            Map<String, Object> content = Map.of(
                "content", List.of(
                    Map.of(
                        "type", "text",
                        "text", result.getResult() != null ? result.getResult().toString() : ""
                    )
                ),
                "isError", false
            );
            return createSuccessResponse(id, content);
        } else {
            Map<String, Object> content = Map.of(
                "content", List.of(
                    Map.of(
                        "type", "text",
                        "text", result.getError() != null ? result.getError() : "Unknown error"
                    )
                ),
                "isError", true
            );
            return createSuccessResponse(id, content);
        }
    }

    /**
     * Create a JSON-RPC 2.0 success response
     */
    private String createSuccessResponse(Object id, Object result) {
        Map<String, Object> response = Map.of(
            "jsonrpc", "2.0",
            "result", result
        );
        if (id != null) {
            response = new java.util.HashMap<>(response);
            response.put("id", id);
        }
        try {
            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            return "{\"jsonrpc\":\"2.0\",\"error\":{\"code\":-32603,\"message\":\"Internal error\"}}";
        }
    }

    /**
     * Create a JSON-RPC 2.0 error response
     */
    private String createErrorResponse(Object id, int code, String message) {
        Map<String, Object> response = Map.of(
            "jsonrpc", "2.0",
            "error", Map.of(
                "code", code,
                "message", message
            )
        );
        if (id != null) {
            response = new java.util.HashMap<>(response);
            response.put("id", id);
        }
        try {
            return objectMapper.writeValueAsString(response);
        } catch (Exception e) {
            return "{\"jsonrpc\":\"2.0\",\"error\":{\"code\":-32603,\"message\":\"Internal error\"}}";
        }
    }

    /**
     * Parse JSON schema string to Map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseSchema(String schemaStr) {
        try {
            return objectMapper.readValue(schemaStr, Map.class);
        } catch (Exception e) {
            return Map.of("type", "object", "properties", Map.of());
        }
    }

    /**
     * Get a list of all available tools (for LLM prompt injection)
     */
    public String getToolsPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("## Available Tools (MCP Protocol)\n\n");
        
        for (ToolDefinition tool : toolRegistry.getAllTools()) {
            sb.append("### ").append(tool.getName()).append("\n");
            sb.append(tool.getDescription()).append("\n\n");
            sb.append("**Input Schema:**\n");
            sb.append("```json\n").append(tool.getInputSchema()).append("\n```\n\n");
        }
        
        sb.append("To call a tool, use the tool registry's executeTool method.\n");
        return sb.toString();
    }
}
