package com.ahzum.urlshortener.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            logRequest(request, response, start);
        }
    }

    private void logRequest(HttpServletRequest request, HttpServletResponse response, long start) {
        String path = request.getRequestURI();
        if (path.equals("/health") || path.equals("/ready") || path.startsWith("/actuator/health")) {
            return;
        }

        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        LOGGER.info(
                "event=http_request method={} path={} status={} duration_ms={} remote_addr={}",
                request.getMethod(),
                path,
                response.getStatus(),
                durationMs,
                request.getRemoteAddr());
    }
}
