package com.tf.api_gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives every request a correlation ID, passes it downstream and back to the client,
 * and writes one access-log line per request. Runs before Spring Security, so 401s,
 * 403s and 404s are logged too.
 */
@Component
public class CorrelationIdFilter implements WebFilter, Ordered {

    public static final String HEADER = "X-Correlation-Id";

    // Accept a client-supplied ID only if it's short and harmless: no spaces, no newlines (log injection)
    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(HEADER);
        String correlationId = (incoming != null && VALID_ID.matcher(incoming).matches())
                ? incoming
                : UUID.randomUUID().toString();

        // Requests are immutable in WebFlux: mutate() builds a copy with the header set (replacing any invalid one)
        ServerWebExchange withId = exchange.mutate()
                .request(request -> request.headers(headers -> headers.set(HEADER, correlationId)))
                .build();
        withId.getResponse().getHeaders().set(HEADER, correlationId);

        long start = System.nanoTime();
        return chain.filter(withId)
                .doFinally(signal -> logAccess(withId, correlationId, start));   // runs on success, error or cancel
    }

    private void logAccess(ServerWebExchange exchange, String correlationId, long start) {
        String method = exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getPath().value();
        int status = Optional.ofNullable(exchange.getResponse().getStatusCode())
                .map(HttpStatusCode::value).orElse(0);
        long durationMs = (System.nanoTime() - start) / 1_000_000;

        log.atInfo()
                // key-values: separate fields in JSON logs, so machines can query them
                .addKeyValue("correlationId", correlationId)
                .addKeyValue("method", method)
                .addKeyValue("path", path)
                .addKeyValue("status", status)
                .addKeyValue("durationMs", durationMs)
                // message: for people reading plain-text logs locally
                .log("{} {} -> {} ({} ms) [{}]", method, path, status, durationMs, correlationId);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;   // before Spring Security (-100) and the gateway
    }
}