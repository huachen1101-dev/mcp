package com.example.mcp.server.controller;

import com.example.mcp.server.mcp.model.McpRequest;
import com.example.mcp.server.mcp.model.McpResponse;
import com.example.mcp.server.mcp.service.McpResourceService;
import com.example.mcp.server.mcp.service.McpToolService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/mcp")
public class McpServerController {

    private final McpToolService toolService;
    private final McpResourceService resourceService;
    private final ObjectMapper objectMapper;

    public McpServerController(McpToolService toolService, McpResourceService resourceService, ObjectMapper objectMapper) {
        this.toolService = toolService;
        this.resourceService = resourceService;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ResponseEntity<McpResponse> handleMcpRequest(
            @RequestBody McpRequest request,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401)
                    .body(McpResponse.builder()
                            .id(request.getId())
                            .error(McpResponse.McpError.builder()
                                    .code(-32000)
                                    .message("Unauthorized")
                                    .build())
                            .build());
        }
        
        try {
            Object result = handleRequest(request);
            return ResponseEntity.ok(McpResponse.builder()
                    .id(request.getId())
                    .result(result)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.ok(McpResponse.builder()
                    .id(request.getId())
                    .error(McpResponse.McpError.builder()
                            .code(-32603)
                            .message("Internal error: " + e.getMessage())
                            .build())
                    .build());
        }
    }

    private Object handleRequest(McpRequest request) {
        return switch (request.getMethod()) {
            case "initialize" -> handleInitialize(request);
            case "tools/list" -> handleToolsList(request);
            case "tools/call" -> handleToolCall(request);
            case "resources/list" -> handleResourcesList(request);
            case "resources/read" -> handleResourceRead(request);
            default -> throw new IllegalArgumentException("Unknown method: " + request.getMethod());
        };
    }

    private Object handleInitialize(McpRequest request) {
        Map<String, Object> capabilities = new HashMap<>();
        capabilities.put("tools", Map.of("listChanged", true));
        capabilities.put("resources", Map.of("subscribe", true, "listChanged", true));
        
        Map<String, Object> serverInfo = new HashMap<>();
        serverInfo.put("name", "mcp-demo-server");
        serverInfo.put("version", "1.0.0");
        
        Map<String, Object> result = new HashMap<>();
        result.put("protocolVersion", "2024-11-05");
        result.put("capabilities", capabilities);
        result.put("serverInfo", serverInfo);
        
        return result;
    }

    private Object handleToolsList(McpRequest request) {
        return Map.of("tools", toolService.getAvailableTools());
    }

    private Object handleToolCall(McpRequest request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getParams();
        
        String name = (String) params.get("name");
        @SuppressWarnings("unchecked")
        Map<String, Object> arguments = params.get("arguments") != null 
            ? (Map<String, Object>) params.get("arguments")
            : Map.of();
        
        Object result = toolService.executeTool(name, arguments);
        try {
            return Map.of(
                    "content", List.of(
                            Map.of(
                                    "type", "text",
                                    "text", objectMapper.writeValueAsString(result)
                            )
                    )
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize tool result", e);
        }
    }

    private Object handleResourcesList(McpRequest request) {
        return Map.of("resources", resourceService.getAvailableResources());
    }

    private Object handleResourceRead(McpRequest request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getParams();
        String uri = (String) params.get("uri");
        
        Object content = resourceService.readResource(uri);
        try {
            return Map.of(
                    "contents", List.of(
                            Map.of(
                                    "uri", uri,
                                    "mimeType", "application/json",
                                    "text", objectMapper.writeValueAsString(content)
                            )
                    )
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize resource content", e);
        }
    }
}

