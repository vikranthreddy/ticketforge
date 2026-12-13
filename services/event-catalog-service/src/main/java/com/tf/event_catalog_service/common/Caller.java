package com.tf.event_catalog_service.common;

import org.springframework.security.core.Authentication;

/** Who is calling: the token's "sub" claim, and whether they are an admin. */
public record Caller(String id, boolean admin) {

    public static Caller from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return new Caller(authentication.getName(), admin);
    }
}
