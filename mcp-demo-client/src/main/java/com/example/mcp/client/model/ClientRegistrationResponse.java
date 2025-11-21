package com.example.mcp.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientRegistrationResponse {
    @JsonProperty("client_id")
    private String clientId;
    
    @JsonProperty("client_secret")
    private String clientSecret;
    
    @JsonProperty("client_id_issued_at")
    private Long clientIdIssuedAt;
    
    @JsonProperty("client_secret_expires_at")
    private Long clientSecretExpiresAt;
    
    @JsonProperty("redirect_uris")
    private String[] redirectUris;
    
    @JsonProperty("grant_types")
    private String[] grantTypes;
    
    @JsonProperty("response_types")
    private String[] responseTypes;
    
    @JsonProperty("token_endpoint_auth_method")
    private String tokenEndpointAuthMethod;
    
    @JsonProperty("scope")
    private String scope;
}

