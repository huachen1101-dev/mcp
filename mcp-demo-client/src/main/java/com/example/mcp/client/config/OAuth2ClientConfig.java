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
import org.springframework.security.web.SecurityFilterChain;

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
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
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
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/error", "/webjars/**").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/oauth2/authorization/mcp")
                        .defaultSuccessUrl("/", true)
                );

        return http.build();
    }
}

