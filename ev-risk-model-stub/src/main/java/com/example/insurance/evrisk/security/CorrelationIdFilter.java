package com.example.insurance.evrisk.security;

import com.example.insurance.evrisk.governance.AbstractAuditTrailPublisher;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Populates the logging/audit context with the caller identity and a correlation id. A client
 * supplied correlation id is accepted only when it matches a safe pattern, so it cannot be used to
 * forge or inject log content.
 */
@Component
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-Id";
    private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("^[A-Za-z0-9._:-]{8,64}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String correlationId = sanitize(request.getHeader(HEADER));
        MDC.put(AbstractAuditTrailPublisher.MDC_CORRELATION_ID, correlationId);
        MDC.put(AbstractAuditTrailPublisher.MDC_ACTOR, currentActor());
        response.setHeader(HEADER, correlationId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(AbstractAuditTrailPublisher.MDC_CORRELATION_ID);
            MDC.remove(AbstractAuditTrailPublisher.MDC_ACTOR);
        }
    }

    private static String sanitize(String headerValue) {
        if (headerValue != null && SAFE_CORRELATION_ID.matcher(headerValue).matches()) {
            return headerValue;
        }
        return UUID.randomUUID().toString();
    }

    private static String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "anonymous";
        }
        return authentication.getName();
    }
}
