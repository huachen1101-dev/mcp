package com.example.mcp.server.mcp.service;

import com.example.mcp.server.mcp.model.McpResource;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class McpResourceService {

    public List<McpResource> getAvailableResources() {
        McpResource userProfile = McpResource.builder()
                .uri("mcp://demo/user_profile")
                .name("User Profile")
                .description("Current authenticated user's profile information")
                .mimeType("application/json")
                .build();
        
        McpResource systemStatus = McpResource.builder()
                .uri("mcp://demo/system_status")
                .name("System Status")
                .description("Current system status and health information")
                .mimeType("application/json")
                .build();
        
        return List.of(userProfile, systemStatus);
    }

    public Object readResource(String uri) {
        return switch (uri) {
            case "mcp://demo/user_profile" -> readUserProfile();
            case "mcp://demo/system_status" -> readSystemStatus();
            default -> Map.of("error", "Unknown resource: " + uri);
        };
    }

    private Object readUserProfile() {
        Map<String, Object> profile = new HashMap<>();
        profile.put("username", "demo_user");
        profile.put("email", "demo@example.com");
        profile.put("role", "USER");
        profile.put("createdAt", Instant.now().minusSeconds(86400).toString());
        profile.put("lastLogin", Instant.now().minusSeconds(3600).toString());
        return profile;
    }

    private Object readSystemStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("status", "healthy");
        status.put("uptime", "24h 15m 30s");
        status.put("version", "1.0.0");
        status.put("timestamp", Instant.now().toString());
        status.put("services", List.of(
                Map.of("name", "MCP Server", "status", "running"),
                Map.of("name", "OAuth Server", "status", "running"),
                Map.of("name", "Database", "status", "connected")
        ));
        return status;
    }
}

