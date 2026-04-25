package com.example.ocr.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@Order(1)
public class RateLimitFilter implements Filter {

    private static final int MAX_REQUESTS = 10;
    private static final long WINDOW_MS = 60_000;

    private final ConcurrentHashMap<String, List<Long>> requestLog = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) request;
        String path = httpReq.getRequestURI();

        if (!path.startsWith("/ocr/")) {
            chain.doFilter(request, response);
            return;
        }

        String ip = httpReq.getRemoteAddr();
        long now = System.currentTimeMillis();

        List<Long> timestamps = requestLog.computeIfAbsent(ip, k -> new CopyOnWriteArrayList<>());
        timestamps.removeIf(t -> now - t > WINDOW_MS);

        if (timestamps.size() >= MAX_REQUESTS) {
            HttpServletResponse httpRes = (HttpServletResponse) response;
            httpRes.setStatus(429);
            httpRes.setContentType("application/json");
            httpRes.getWriter().write(objectMapper.writeValueAsString(Map.of(
                    "error", true,
                    "message", "Too many requests. Please wait a moment and try again.",
                    "status", 429
            )));
            return;
        }

        timestamps.add(now);
        chain.doFilter(request, response);
    }
}
