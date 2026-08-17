package com.example.wechat.security;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.example.wechat.service.OperationLogService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
public class WebSecurityConfig {
    private final JWTRequestFilter jwtRequestFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final OperationLogService operationLogService;
    private final ObjectMapper objectMapper;

    public WebSecurityConfig(
            JWTRequestFilter jwtRequestFilter,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            OperationLogService operationLogService,
            ObjectMapper objectMapper) {
        this.jwtRequestFilter = jwtRequestFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.operationLogService = operationLogService;
        this.objectMapper = objectMapper;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/integrations/bluecard/heartbeat")
                        .permitAll()
                        .requestMatchers(
                                "/api/login/**", "/uploads/**", "/api/v1/public/**")
                        .permitAll()
                        .requestMatchers("/api/v1/traffic-dashboard/**")
                        .hasAnyRole("operator", "admin")
                        .requestMatchers("/api/v1/analytics/**")
                        .hasAnyRole("operator", "admin")
                        .requestMatchers("/api/v1/permissions/**", "/api/v1/system/**")
                        .hasRole("admin")
                        .requestMatchers("/api/v1/workNotice/**")
                        .hasAnyRole("water", "admin")
                        .requestMatchers(
                                "/api/v1/emergencyPhone/**", "/api/v1/foundNotice/**",
                                "/api/v1/learnDriving/**", "/api/v1/schools/**",
                                "/api/v1/repairCar/**", "/api/v1/rentCar/**",
                                "/api/v1/files/**", "/api/v1/sendCourier/**")
                        .hasAnyRole("operator", "admin")
                        .requestMatchers("/api/v1/user/**").authenticated()
                        .requestMatchers("/api/v1/directory/**", "/api/v1/test/**").hasRole("admin")
                        .anyRequest().denyAll())
                .csrf(AbstractHttpConfigurer::disable)
                .addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new OperationLogFilter(operationLogService, objectMapper), JWTRequestFilter.class)
                .exceptionHandling(configurer ->
                        configurer.authenticationEntryPoint(jwtAuthenticationEntryPoint))
                .sessionManagement(configurer ->
                        configurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .build();
    }
}


