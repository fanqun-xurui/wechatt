package com.example.wechat.security;

import com.example.wechat.service.PublicApiCallStatisticsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Counts successful, unauthenticated API calls without adding counter code to every controller. */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class PublicApiStatisticsFilter extends OncePerRequestFilter {

    private static final String PUBLIC_PREFIX = "/api/v1/public/";
    private final PublicApiCallStatisticsService statisticsService;

    public PublicApiStatisticsFilter(PublicApiCallStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(PUBLIC_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (response.getStatus() >= 200 && response.getStatus() < 300) {
                try {
                    statisticsService.recordCall(request.getRequestURI(), request.getMethod());
                } catch (Exception e) {
                    // Statistics must never make a public service unavailable.
                    log.warn("Unable to record public API call: {} {}", request.getMethod(), request.getRequestURI(), e);
                }
            }
        }
    }
}
