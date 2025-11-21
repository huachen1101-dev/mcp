package com.example.mcp.server.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/.well-known")
public class AuthorizationServerMetadataController {

    @GetMapping("/oauth-authorization-server")
    public ResponseEntity<?> getAuthorizationServerMetadata() {
        // OAuth2 Authorization Server Metadata (RFC 8414)
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                    {
                        "issuer": "http://localhost:8080",
                        "authorization_endpoint": "http://localhost:8080/oauth2/authorize",
                        "token_endpoint": "http://localhost:8080/oauth2/token",
                        "registration_endpoint": "http://localhost:8080/register",
                        "jwks_uri": "http://localhost:8080/oauth2/jwks",
                        "response_types_supported": ["code"],
                        "grant_types_supported": ["authorization_code", "refresh_token"],
                        "code_challenge_methods_supported": ["S256"],
                        "scopes_supported": ["mcp:tools", "mcp:resources"],
                        "token_endpoint_auth_methods_supported": ["client_secret_basic", "client_secret_post"]
                    }
                    """);
    }
}

