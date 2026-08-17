package com.example.wechat.security;


import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.Claim;
import com.example.wechat.entity.JWTUser;
import com.example.wechat.entity.User;
import com.example.wechat.exception.Resp;
import com.example.wechat.mapper.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.trace.Span;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class JWTRequestFilter extends OncePerRequestFilter {
    private final JWTVerifier jwtVerifier;
    private final UserMapper userMapper;
    private final static ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public JWTRequestFilter(JWTVerifier jwtVerifier, UserMapper userMapper) {
        this.jwtVerifier = jwtVerifier;
        this.userMapper = userMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        Span currentSpan = Span.current();
        String openTraceId = currentSpan.getSpanContext().getTraceId();
        response.setHeader("X-Logid", openTraceId);
        final String tokenHeader = request.getHeader("Authorization");

        String userId = null;
        String username = null;
        String role = null;
        String token;

        if (tokenHeader != null && tokenHeader.startsWith("Bearer ")) {
            token = tokenHeader.substring(7);
            try {
                Map<String, Claim> claims = jwtVerifier.verify(token).getClaims();
                username = Optional.ofNullable(claims.get("userName")).map(Claim::asString).orElse("NONE");
                userId = Optional.ofNullable(claims.get("userId")).map(Claim::asString).orElse(null);
                role = Optional.ofNullable(claims.get("role")).map(Claim::asString).orElse("NONE");
            } catch (JWTVerificationException e) {
                // 解析不到正确的，不写入内容
                log.debug("JWT token is error");

                Resp<?> value = new Resp<Void>(401, null, "invalid token");
                // 解析不到正确返回401
                response.setStatus(HttpStatus.UNAUTHORIZED.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);

                OBJECT_MAPPER.writeValue(response.getWriter(), value);
                return;
            }
        } else {
            log.debug("JWT token does not begin with Bearer String");
        }

        log.debug("JWT authenticated username={}, userId={}", username, userId);
        if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            User currentUser = userMapper.selectById(userId);
            if (currentUser == null) {
                chain.doFilter(request, response);
                return;
            }
            role = AppRoles.normalize(currentUser.getPermission());
            if (!AppRoles.isAssignable(role)) {
                chain.doFilter(request, response);
                return;
            }
            JWTUser userDetails = new JWTUser(
                    currentUser.getUserName() != null ? currentUser.getUserName() : username,
                    userId,
                    currentUser.getRealName(),
                    role,
                    AuthorityUtils.createAuthorityList("ROLE_" + role)
            );
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }
        chain.doFilter(request, response);
    }
}



