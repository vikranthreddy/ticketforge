package com.tf.api_gateway.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.Customizer;
import java.time.Duration;
import java.util.List;

@Configuration
@EnableWebFluxSecurity            // reactive version of @EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .cors(Customizer.withDefaults())  
                // Bearer tokens are sent in a header, not a cookie, so CSRF can't happen here
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/actuator/health/**").permitAll()          // for Docker/K8s health checks
                        .pathMatchers("/actuator/**").hasRole("ADMIN")            // gateway internals: admins only
                        .pathMatchers(HttpMethod.GET, "/api/events/**", "/api/venues/**").permitAll() // public browsing
                        .anyExchange().authenticated())                           // everything else needs a token
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    // Turns the token's "roles": ["ADMIN","ORGANIZER"] into authorities ROLE_ADMIN, ROLE_ORGANIZER
    private ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");   // default would be "scope"
        authorities.setAuthorityPrefix("ROLE_");        // default would be "SCOPE_"

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${ticketforge.cors.allowed-origins}") List<String> allowedOrigins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(
                "Authorization", "Content-Type",
                "Idempotency-Key",      // Phase 2: Order Service idempotent POSTs
                "X-Correlation-Id"));   // Lesson 4
        config.setExposedHeaders(List.of("X-Correlation-Id", "Location")); // headers JS is allowed to READ
        config.setMaxAge(Duration.ofHours(1));   // fewer preflights
        // allowCredentials stays false: we send bearer tokens in a header, not cookies

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}