package com.smartbank.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartbank.dto.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final int authLimitPerMinute;
    private final int txnLimitPerMinute;
    private final ObjectMapper objectMapper;
    private final Map<String, Deque<Long>> requestTimestamps = new ConcurrentHashMap<>();

    public RateLimitFilter(
            @Value("${smartbank.security.rate-limit.auth-per-minute:20}") int authLimitPerMinute,
            @Value("${smartbank.security.rate-limit.transaction-per-minute:30}") int txnLimitPerMinute,
            ObjectMapper objectMapper) {
        this.authLimitPerMinute = authLimitPerMinute;
        this.txnLimitPerMinute = txnLimitPerMinute;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = resolveLimit(path);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String bucketKey = resolveClientIp(request) + ":" + (path.startsWith("/api/auth") ? "AUTH" : "TXN");
        if (!tryConsume(bucketKey, limit)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error("RATE_LIMIT_EXCEEDED", "Too many requests. Please wait a moment and try again.")));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path) {
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/forgot-password") || path.startsWith("/api/atm/authenticate")) {
            return authLimitPerMinute;
        }
        if (path.startsWith("/api/transactions/withdraw") || path.startsWith("/api/transactions/transfer")
                || path.startsWith("/api/atm/withdraw") || path.startsWith("/api/pin/")) {
            return txnLimitPerMinute;
        }
        return -1;
    }

    private boolean tryConsume(String key, int limit) {
        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> timestamps = requestTimestamps.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < windowStart) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
