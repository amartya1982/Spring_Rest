package com.example.demo.security;

import org.springframework.core.convert.converter.Converter;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Convert JWT claims to Spring Security GrantedAuthority instances.
 * Looks for roles in common claim locations: realm_access.roles, roles, and scope.
 */
public class JwtRoleConverter implements Converter<org.springframework.security.oauth2.jwt.Jwt, java.util.Collection<org.springframework.security.core.GrantedAuthority>> {

    @Override
    public java.util.Collection<org.springframework.security.core.GrantedAuthority> convert(org.springframework.security.oauth2.jwt.Jwt jwt) {
        if (jwt == null) {
            return Collections.emptySet();
        }

        Set<String> roles = new HashSet<>();

        Map<String, Object> claims = jwt.getClaims();

        // Keycloak style: { "realm_access": { "roles": [ "role1", "role2" ] } }
        Object realmAccess = claims.get("realm_access");
        if (realmAccess instanceof Map<?, ?>) {
            Object r = ((Map<?, ?>) realmAccess).get("roles");
            if (r instanceof Collection<?>) {
                for (Object role : (Collection<?>) r) {
                    if (role != null) roles.add(String.valueOf(role));
                }
            }
        }

        // Generic 'roles' claim (array)
        Object rolesClaim = claims.get("roles");
        if (rolesClaim instanceof Collection<?>) {
            for (Object role : (Collection<?>) rolesClaim) {
                if (role != null) roles.add(String.valueOf(role));
            }
        }

        // 'scope' claim as space-separated string
        Object scopeObj = claims.get("scope");
        if (scopeObj instanceof String) {
            String scope = (String) scopeObj;
            if (!scope.isBlank()) {
                String[] parts = scope.split(" ");
                for (String p : parts) if (!p.isBlank()) roles.add(p.trim());
            }
        }

        // Map collected role names to ROLE_<NAME> granted authorities
        return roles.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(r -> new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_" + r.toUpperCase(Locale.ROOT)))
                .collect(Collectors.toSet());
    }
}
