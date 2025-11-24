package com.example.demo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.Scopes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI(
            @Value("${spring.security.oauth2.client.provider.myprovider.authorization-uri:}") String authorizationUri,
            @Value("${spring.security.oauth2.client.provider.myprovider.token-uri:}") String tokenUri,
            @Value("${spring.security.oauth2.client.registration.myclient.client-id:}") String clientId) {

        // If the provider doesn't expose explicit authorization/token URLs in properties,
        // Swagger will still render the security scheme but UI may require manual config.

        OAuthFlow authCode = new OAuthFlow();
        if (authorizationUri != null && !authorizationUri.isEmpty()) {
            authCode.setAuthorizationUrl(authorizationUri);
        }
        if (tokenUri != null && !tokenUri.isEmpty()) {
            authCode.setTokenUrl(tokenUri);
        }
        // minimal scopes
        Scopes scopes = new Scopes();
        scopes.addString("openid", "OpenID Connect scope");
        scopes.addString("profile", "Profile scope");
        authCode.setScopes(scopes);

        OAuthFlows flows = new OAuthFlows();
        flows.authorizationCode(authCode);

        SecurityScheme oauth2Scheme = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .flows(flows);

        Components components = new Components()
                .addSecuritySchemes("oauth2scheme", oauth2Scheme);

        OpenAPI openAPI = new OpenAPI()
                .components(components)
                .addSecurityItem(new SecurityRequirement().addList("oauth2scheme", Arrays.asList("openid", "profile")));

        return openAPI;
    }
}

