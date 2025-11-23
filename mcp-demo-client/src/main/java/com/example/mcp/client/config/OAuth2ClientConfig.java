package com.example.mcp.client.config;

import com.example.mcp.client.service.ClientRegistrationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletRequest;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class OAuth2ClientConfig {

    private final ClientRegistrationService clientRegistrationService;
    private final String issuerUri;

    public OAuth2ClientConfig(
            ClientRegistrationService clientRegistrationService,
            @Value("${spring.security.oauth2.client.provider.mcp.issuer-uri}") String issuerUri) {
        this.clientRegistrationService = clientRegistrationService;
        this.issuerUri = issuerUri;
    }

    @Bean
    public ClientRegistrationRepository clientRegistrationRepository() {
        if (!clientRegistrationService.isRegistered()) {
            throw new IllegalStateException("Client not registered yet. Please check server is running and registration endpoint is accessible.");
        }
        
        var registrationResponse = clientRegistrationService.getRegistrationResponse();
        
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("mcp")
                .clientId(registrationResponse.getClientId())
                .clientSecret(registrationResponse.getClientSecret())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(registrationResponse.getRedirectUris()[0])
                .scope(registrationResponse.getScope().split("\\s+"))
                .authorizationUri(issuerUri + "/oauth2/authorize")
                .tokenUri(issuerUri + "/oauth2/token")
                .jwkSetUri(issuerUri + "/oauth2/jwks")
                .userInfoUri(issuerUri + "/userinfo")
                .userNameAttributeName("sub")
                .clientName("MCP Demo Client")
                .build();

        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    public OAuth2AuthorizedClientService authorizedClientService(ClientRegistrationRepository clientRegistrationRepository) {
        return new InMemoryOAuth2AuthorizedClientService(clientRegistrationRepository);
    }

    @Bean
    public HttpSessionOAuth2AuthorizationRequestRepository authorizationRequestRepository() {
        return new HttpSessionOAuth2AuthorizationRequestRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository clientRegistrationRepository,
            HttpSessionOAuth2AuthorizationRequestRepository authorizationRequestRepository) throws Exception {
        http
                .csrf((csrf) -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/error", "/webjars/**").permitAll()
                        .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()
                        .anyRequest().authenticated()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.IF_REQUIRED)
                )
                .oauth2Login(oauth2 -> oauth2
                        .defaultSuccessUrl("/", true)
                        .authorizationEndpoint(authorizationEndpoint -> authorizationEndpoint
                                .authorizationRequestResolver(
                                        new PkceAuthorizationRequestResolver(
                                                clientRegistrationRepository,
                                                "/oauth2/authorization"
                                        )
                                )
                                .authorizationRequestRepository(authorizationRequestRepository)
                        )
                );

        return http.build();
    }

    private static class PkceAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {
        private final OAuth2AuthorizationRequestResolver defaultResolver;
        private static final SecureRandom secureRandom = new SecureRandom();

        public PkceAuthorizationRequestResolver(
                ClientRegistrationRepository clientRegistrationRepository,
                String authorizationRequestBaseUri) {
            this.defaultResolver = new DefaultOAuth2AuthorizationRequestResolver(
                    clientRegistrationRepository,
                    authorizationRequestBaseUri
            );
        }

        @Override
        public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
            return resolve(request, null);
        }

        @Override
        public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
            // Extract registration ID from request path if not provided
            if (clientRegistrationId == null) {
                String requestPath = request.getRequestURI();
                if (requestPath != null && requestPath.startsWith("/oauth2/authorization/")) {
                    String[] pathParts = requestPath.split("/");
                    if (pathParts.length >= 4) {
                        clientRegistrationId = pathParts[3];
                    }
                }
            }
            
            OAuth2AuthorizationRequest authorizationRequest = defaultResolver.resolve(request, clientRegistrationId);
            if (authorizationRequest != null) {
                Map<String, Object> additionalParameters = new HashMap<>(authorizationRequest.getAdditionalParameters());
                Map<String, Object> attributes = new HashMap<>(authorizationRequest.getAttributes());
                
                // Ensure code_verifier is always in attributes (required for token exchange)
                // If it's not present, generate new PKCE parameters
                if (!attributes.containsKey(PkceParameterNames.CODE_VERIFIER)) {
                    // Generate PKCE code verifier and challenge
                    String codeVerifier = generateCodeVerifier();
                    String codeChallenge = generateCodeChallenge(codeVerifier);
                    
                    // Add PKCE parameters to the request
                    additionalParameters.put(PkceParameterNames.CODE_CHALLENGE, codeChallenge);
                    additionalParameters.put(PkceParameterNames.CODE_CHALLENGE_METHOD, "S256");
                    
                    // Store code_verifier in attributes - Spring Security will store this in the session
                    // and retrieve it during token exchange
                    attributes.put(PkceParameterNames.CODE_VERIFIER, codeVerifier);
                    
                    return OAuth2AuthorizationRequest.from(authorizationRequest)
                            .additionalParameters(additionalParameters)
                            .attributes(attributes)
                            .build();
                } else if (!additionalParameters.containsKey(PkceParameterNames.CODE_CHALLENGE)) {
                    // If code_verifier exists but challenge doesn't, regenerate challenge from verifier
                    String codeVerifier = (String) attributes.get(PkceParameterNames.CODE_VERIFIER);
                    String codeChallenge = generateCodeChallenge(codeVerifier);
                    additionalParameters.put(PkceParameterNames.CODE_CHALLENGE, codeChallenge);
                    additionalParameters.put(PkceParameterNames.CODE_CHALLENGE_METHOD, "S256");
                    
                    return OAuth2AuthorizationRequest.from(authorizationRequest)
                            .additionalParameters(additionalParameters)
                            .build();
                }
            }
            return authorizationRequest;
        }

        private String generateCodeVerifier() {
            byte[] codeVerifierBytes = new byte[32];
            secureRandom.nextBytes(codeVerifierBytes);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(codeVerifierBytes);
        }

        private String generateCodeChallenge(String codeVerifier) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] hash = digest.digest(codeVerifier.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            } catch (java.security.NoSuchAlgorithmException e) {
                throw new IllegalStateException("Failed to generate code challenge", e);
            }
        }
    }
}

