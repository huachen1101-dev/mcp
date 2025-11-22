package com.example.mcp.client.service;

import com.example.mcp.client.mcp.model.McpRequest;
import com.example.mcp.client.mcp.model.McpResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class McpClientService {

    private static final Logger logger = LoggerFactory.getLogger(McpClientService.class);
    
    private final ObjectMapper objectMapper;
    private final String mcpServerUrl;
    private final OAuth2AuthorizedClientService authorizedClientService;

    public McpClientService(
            ObjectMapper objectMapper,
            @Value("${mcp.server.url}") String mcpServerUrl,
            OAuth2AuthorizedClientService authorizedClientService) {
        this.objectMapper = objectMapper;
        this.mcpServerUrl = mcpServerUrl;
        this.authorizedClientService = authorizedClientService;
    }

    private String getAccessToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof OAuth2AuthenticationToken oauthToken) {
            String clientRegistrationId = oauthToken.getAuthorizedClientRegistrationId();
            String principalName = oauthToken.getName();
            
            OAuth2AuthorizedClient authorizedClient = authorizedClientService.loadAuthorizedClient(
                    clientRegistrationId, principalName);
            
            if (authorizedClient != null && authorizedClient.getAccessToken() != null) {
                return authorizedClient.getAccessToken().getTokenValue();
            }
        }
        // Try to load OAuth2 client using principal name even if not OAuth2AuthenticationToken
        if (authentication != null && authentication.isAuthenticated()) {
            String principalName = authentication.getName();
            OAuth2AuthorizedClient authorizedClient = authorizedClientService.loadAuthorizedClient(
                    "mcp", principalName);
            
            if (authorizedClient != null && authorizedClient.getAccessToken() != null) {
                return authorizedClient.getAccessToken().getTokenValue();
            }
        }
        throw new IllegalStateException("No access token available. Please log in using OAuth2 to access MCP resources.");
    }

    private McpResponse sendRequest(McpRequest request) {
        try {
            String accessToken = getAccessToken();
            String requestBody = objectMapper.writeValueAsString(request);
            
            logger.debug("Sending MCP request: {} with token", request.getMethod());
            
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(mcpServerUrl + "/mcp"))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            
            HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                return objectMapper.readValue(response.body(), McpResponse.class);
            } else {
                throw new RuntimeException("MCP request failed with status: " + response.statusCode());
            }
        } catch (Exception e) {
            logger.error("Error sending MCP request", e);
            throw new RuntimeException("Failed to send MCP request", e);
        }
    }

    public Map<String, Object> initialize() {
        McpRequest request = McpRequest.builder()
                .id(UUID.randomUUID().toString())
                .method("initialize")
                .params(Map.of(
                        "protocolVersion", "2024-11-05",
                        "capabilities", Map.of(),
                        "clientInfo", Map.of(
                                "name", "mcp-demo-client",
                                "version", "1.0.0"
                        )
                ))
                .build();
        
        McpResponse response = sendRequest(request);
        if (response.getError() != null) {
            throw new RuntimeException("Initialize failed: " + response.getError().getMessage());
        }
        return (Map<String, Object>) response.getResult();
    }

    public Map<String, Object> listTools() {
        McpRequest request = McpRequest.builder()
                .id(UUID.randomUUID().toString())
                .method("tools/list")
                .build();
        
        McpResponse response = sendRequest(request);
        if (response.getError() != null) {
            throw new RuntimeException("List tools failed: " + response.getError().getMessage());
        }
        return (Map<String, Object>) response.getResult();
    }

    public Map<String, Object> callTool(String toolName, Map<String, Object> arguments) {
        Map<String, Object> params = new HashMap<>();
        params.put("name", toolName);
        params.put("arguments", arguments);
        
        McpRequest request = McpRequest.builder()
                .id(UUID.randomUUID().toString())
                .method("tools/call")
                .params(params)
                .build();
        
        McpResponse response = sendRequest(request);
        if (response.getError() != null) {
            throw new RuntimeException("Tool call failed: " + response.getError().getMessage());
        }
        return (Map<String, Object>) response.getResult();
    }

    public Map<String, Object> listResources() {
        McpRequest request = McpRequest.builder()
                .id(UUID.randomUUID().toString())
                .method("resources/list")
                .build();
        
        McpResponse response = sendRequest(request);
        if (response.getError() != null) {
            throw new RuntimeException("List resources failed: " + response.getError().getMessage());
        }
        return (Map<String, Object>) response.getResult();
    }

    public Map<String, Object> readResource(String uri) {
        McpRequest request = McpRequest.builder()
                .id(UUID.randomUUID().toString())
                .method("resources/read")
                .params(Map.of("uri", uri))
                .build();
        
        McpResponse response = sendRequest(request);
        if (response.getError() != null) {
            throw new RuntimeException("Read resource failed: " + response.getError().getMessage());
        }
        return (Map<String, Object>) response.getResult();
    }
}

