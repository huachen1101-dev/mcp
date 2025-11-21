package com.example.mcp.client.service;

import com.example.mcp.client.model.ClientRegistrationRequest;
import com.example.mcp.client.model.ClientRegistrationResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.List;

@Service
public class ClientRegistrationService {

    private static final Logger logger = LoggerFactory.getLogger(ClientRegistrationService.class);
    
    private final ObjectMapper objectMapper;
    private final String registrationEndpoint;
    private final String redirectUri;
    private final String scope;
    
    private ClientRegistrationResponse registrationResponse;

    public ClientRegistrationService(
            ObjectMapper objectMapper,
            @Value("${mcp.server.registration-endpoint}") String registrationEndpoint,
            @Value("${mcp.client.redirect-uri}") String redirectUri,
            @Value("${mcp.client.scope}") String scope) {
        this.objectMapper = objectMapper;
        this.registrationEndpoint = registrationEndpoint;
        this.redirectUri = redirectUri;
        this.scope = scope;
    }

    @PostConstruct
    public void registerClient() {
        try {
            logger.info("Starting client registration with MCP server at: {}", registrationEndpoint);
            
            ClientRegistrationRequest request = ClientRegistrationRequest.builder()
                    .redirectUris(List.of(redirectUri))
                    .grantTypes(List.of("authorization_code", "refresh_token"))
                    .responseTypes(List.of("code"))
                    .tokenEndpointAuthMethod("client_secret_basic")
                    .scope(scope)
                    .clientName("MCP Demo Client")
                    .build();
            
            String requestBody = objectMapper.writeValueAsString(request);
            
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(registrationEndpoint))
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();
            
            HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 201 || response.statusCode() == 200) {
                registrationResponse = objectMapper.readValue(response.body(), ClientRegistrationResponse.class);
                logger.info("Client registered successfully. Client ID: {}", registrationResponse.getClientId());
                logger.debug("Client Secret: {}", registrationResponse.getClientSecret());
            } else {
                logger.error("Failed to register client. Status: {}, Body: {}", response.statusCode(), response.body());
                throw new RuntimeException("Client registration failed with status: " + response.statusCode());
            }
        } catch (Exception e) {
            logger.error("Error during client registration", e);
            throw new RuntimeException("Failed to register client", e);
        }
    }

    public ClientRegistrationResponse getRegistrationResponse() {
        return registrationResponse;
    }

    public boolean isRegistered() {
        return registrationResponse != null;
    }
}

