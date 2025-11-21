package com.example.mcp.server.service;

import com.example.mcp.server.model.ClientRegistrationRequest;
import com.example.mcp.server.model.ClientRegistrationResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class ClientRegistrationService {

    private final RegisteredClientRepository registeredClientRepository;
    private final PasswordEncoder passwordEncoder;
    private final ClientSettings clientSettings;
    private final TokenSettings tokenSettings;

    public ClientRegistrationService(
            RegisteredClientRepository registeredClientRepository,
            PasswordEncoder passwordEncoder,
            ClientSettings clientSettings,
            TokenSettings tokenSettings) {
        this.registeredClientRepository = registeredClientRepository;
        this.passwordEncoder = passwordEncoder;
        this.clientSettings = clientSettings;
        this.tokenSettings = tokenSettings;
    }

    public ClientRegistrationResponse registerClient(ClientRegistrationRequest request) {
        // Generate client ID and secret
        String clientId = UUID.randomUUID().toString();
        String clientSecret = UUID.randomUUID().toString();
        
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(365, ChronoUnit.DAYS); // Client secret expires in 1 year
        
        // Build grant types set
        Set<AuthorizationGrantType> grantTypes = new HashSet<>();
        if (request.getGrantTypes() != null) {
            request.getGrantTypes().forEach(gt -> 
                grantTypes.add(new AuthorizationGrantType(gt))
            );
        } else {
            grantTypes.add(AuthorizationGrantType.AUTHORIZATION_CODE);
            grantTypes.add(AuthorizationGrantType.REFRESH_TOKEN);
        }
        
        // Build redirect URIs set
        Set<String> redirectUris = new HashSet<>();
        if (request.getRedirectUris() != null) {
            redirectUris.addAll(request.getRedirectUris());
        }
        
        // Build scopes set
        Set<String> scopes = new HashSet<>();
        if (request.getScope() != null) {
            String[] scopeArray = request.getScope().split("\\s+");
            for (String scope : scopeArray) {
                scopes.add(scope);
            }
        } else {
            scopes.add("mcp:tools");
            scopes.add("mcp:resources");
        }
        
        // Create RegisteredClient
        RegisteredClient registeredClient = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(clientId)
                .clientSecret(passwordEncoder.encode(clientSecret))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantTypes(grantTypesSet -> grantTypesSet.addAll(grantTypes))
                .redirectUris(uris -> uris.addAll(redirectUris))
                .scopes(scopeSet -> scopeSet.addAll(scopes))
                .clientSettings(clientSettings)
                .tokenSettings(tokenSettings)
                .clientIdIssuedAt(issuedAt)
                .clientSecretExpiresAt(expiresAt)
                .build();
        
        // Save the registered client
        registeredClientRepository.save(registeredClient);
        
        // Build response
        return ClientRegistrationResponse.builder()
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientIdIssuedAt(issuedAt.getEpochSecond())
                .clientSecretExpiresAt(expiresAt.getEpochSecond())
                .redirectUris(request.getRedirectUris() != null 
                    ? request.getRedirectUris().toArray(new String[0]) 
                    : new String[0])
                .grantTypes(request.getGrantTypes() != null 
                    ? request.getGrantTypes().toArray(new String[0]) 
                    : new String[]{"authorization_code", "refresh_token"})
                .responseTypes(request.getResponseTypes() != null 
                    ? request.getResponseTypes().toArray(new String[0]) 
                    : new String[]{"code"})
                .tokenEndpointAuthMethod(request.getTokenEndpointAuthMethod() != null 
                    ? request.getTokenEndpointAuthMethod() 
                    : "client_secret_basic")
                .scope(request.getScope() != null ? request.getScope() : "mcp:tools mcp:resources")
                .build();
    }
}

