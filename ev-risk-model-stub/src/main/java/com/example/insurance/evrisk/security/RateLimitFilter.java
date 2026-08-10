package com.example.insurance.evrisk.security;

import com.example.insurance.evrisk.config.EvRiskProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per client token bucket guarding the ingestion endpoints against a misbehaving vendor feed.
 *
 * <p>This in process limiter is a stub: it protects a single instance only. TODO: replace with the
 * shared gateway / distributed limiter before production so limits hold across replicas.</p>
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final EvRiskProperties properties;
    private final Clock clock;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(EvRiskProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.rateLimit().enabled() || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Bucket bucket = buckets.computeIfAbsent(clientKey(), key -> new Bucket(
                properties.rateLimit().requestsPerMinute() + properties.rateLimit().burstCapacity(),
                clock.millis()));
        if (!bucket.tryConsume(properties.rateLimit().requestsPerMinute(), clock.millis())) {
            writeTooManyRequests(request, response);
            return;
        }
        chain.doFilter(request, response);
    }

    private String clientKey() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "anonymous" : authentication.getName();
    }

    private void writeTooManyRequests(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setHeader(HttpHeaders.RETRY_AFTER, "60");
        response.getWriter().write(("""
                {"type":"https://errors.example-insurance.com/ev-risk/rate-limit-exceeded",                "title":"Too Many Requests","status":429,"detail":"request rate limit exceeded",                "instance":"%s"}""").formatted(request.getRequestURI()));
    }

    /** Minimal token bucket; refills proportionally to elapsed time. */
    private static final class Bucket {

        private final int capacity;
        private double tokens;
        private long lastRefillMillis;

        private Bucket(int capacity, long nowMillis) {
            this.capacity = capacity;
            this.tokens = capacity;
            this.lastRefillMillis = nowMillis;
        }

        private synchronized boolean tryConsume(int refillPerMinute, long nowMillis) {
            double elapsedMinutes = (nowMillis - lastRefillMillis) / 60_000d;
            tokens = Math.min(capacity, tokens + elapsedMinutes * refillPerMinute);
            lastRefillMillis = nowMillis;
            if (tokens < 1d) {
                return false;
            }
            tokens -= 1d;
            return true;
        }
    }
}
