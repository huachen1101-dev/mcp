package com.example.mcp.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientRegistrationRequest {
    @JsonProperty("redirect_uris")
    private List<String> redirectUris;
    
    @JsonProperty("grant_types")
    private List<String> grantTypes;
    
    @JsonProperty("response_types")
    private List<String> responseTypes;
    
    @JsonProperty("token_endpoint_auth_method")
    private String tokenEndpointAuthMethod;
    
    @JsonProperty("scope")
    private String scope;
    
    @JsonProperty("client_name")
    private String clientName;
}

