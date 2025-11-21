package com.example.mcp.server.mcp.service;

import com.example.mcp.server.mcp.model.McpTool;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class McpToolService {

    public List<McpTool> getAvailableTools() {
        // Demo tool 1: Calculator
        Map<String, Object> calculatorSchema = new HashMap<>();
        calculatorSchema.put("type", "object");
        Map<String, Object> calcProperties = new HashMap<>();
        
        Map<String, Object> operation = new HashMap<>();
        operation.put("type", "string");
        operation.put("enum", List.of("add", "subtract", "multiply", "divide"));
        calcProperties.put("operation", operation);
        
        Map<String, String> a = new HashMap<>();
        a.put("type", "number");
        calcProperties.put("a", a);
        
        Map<String, String> b = new HashMap<>();
        b.put("type", "number");
        calcProperties.put("b", b);
        
        calculatorSchema.put("properties", calcProperties);
        calculatorSchema.put("required", List.of("operation", "a", "b"));
        
        McpTool calculator = McpTool.builder()
                .name("calculate")
                .description("Performs basic mathematical calculations")
                .inputSchema(calculatorSchema)
                .build();
        
        // Demo tool 2: User Lookup
        Map<String, Object> lookupSchema = new HashMap<>();
        lookupSchema.put("type", "object");
        Map<String, Object> lookupProperties = new HashMap<>();
        
        Map<String, String> userId = new HashMap<>();
        userId.put("type", "string");
        lookupProperties.put("userId", userId);
        
        lookupSchema.put("properties", lookupProperties);
        lookupSchema.put("required", List.of("userId"));
        
        McpTool userLookup = McpTool.builder()
                .name("lookup_user")
                .description("Looks up user information by user ID")
                .inputSchema(lookupSchema)
                .build();
        
        // Demo tool 3: String Reverse
        Map<String, Object> reverseSchema = new HashMap<>();
        reverseSchema.put("type", "object");
        Map<String, Object> reverseProperties = new HashMap<>();
        
        Map<String, String> text = new HashMap<>();
        text.put("type", "string");
        reverseProperties.put("text", text);
        
        reverseSchema.put("properties", reverseProperties);
        reverseSchema.put("required", List.of("text"));
        
        McpTool reverse = McpTool.builder()
                .name("reverse_string")
                .description("Reverses a given string")
                .inputSchema(reverseSchema)
                .build();
        
        return List.of(calculator, userLookup, reverse);
    }

    public Object executeTool(String toolName, Map<String, Object> arguments) {
        return switch (toolName) {
            case "calculate" -> executeCalculate(arguments);
            case "lookup_user" -> executeUserLookup(arguments);
            case "reverse_string" -> executeReverse(arguments);
            default -> Map.of("error", "Unknown tool: " + toolName);
        };
    }

    private Object executeCalculate(Map<String, Object> arguments) {
        String operation = (String) arguments.get("operation");
        Number a = ((Number) arguments.get("a")).doubleValue();
        Number b = ((Number) arguments.get("b")).doubleValue();
        
        double result = switch (operation) {
            case "add" -> a.doubleValue() + b.doubleValue();
            case "subtract" -> a.doubleValue() - b.doubleValue();
            case "multiply" -> a.doubleValue() * b.doubleValue();
            case "divide" -> {
                if (b.doubleValue() == 0) {
                    throw new IllegalArgumentException("Division by zero");
                }
                yield a.doubleValue() / b.doubleValue();
            }
            default -> throw new IllegalArgumentException("Unknown operation: " + operation);
        };
        
        return Map.of(
                "result", result,
                "operation", operation,
                "a", a,
                "b", b
        );
    }

    private Object executeUserLookup(Map<String, Object> arguments) {
        String userId = (String) arguments.get("userId");
        // Demo user data
        return Map.of(
                "userId", userId,
                "name", "Demo User " + userId,
                "email", "user" + userId + "@example.com",
                "role", "USER",
                "active", true
        );
    }

    private Object executeReverse(Map<String, Object> arguments) {
        String text = (String) arguments.get("text");
        String reversed = new StringBuilder(text).reverse().toString();
        return Map.of(
                "original", text,
                "reversed", reversed
        );
    }
}

