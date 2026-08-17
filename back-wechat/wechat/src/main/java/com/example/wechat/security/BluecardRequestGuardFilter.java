package com.example.wechat.security;

import com.example.wechat.config.BluecardIntegrationProperties;
import com.example.wechat.controller.response.BluecardHeartbeatResponse;
import com.example.wechat.exception.BluecardRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class BluecardRequestGuardFilter extends OncePerRequestFilter {

    public static final String ENDPOINT = "/api/v1/public/integrations/bluecard/heartbeat";

    private final BluecardIntegrationProperties properties;
    private final BluecardRateLimiter rateLimiter;
    private final BluecardSignatureVerifier signatureVerifier;
    private final ObjectMapper objectMapper;

    public BluecardRequestGuardFilter(
            BluecardIntegrationProperties properties,
            BluecardRateLimiter rateLimiter,
            BluecardSignatureVerifier signatureVerifier,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.signatureVerifier = signatureVerifier;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !ENDPOINT.equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        setSecurityHeaders(response);

        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            writeFailure(response, HttpStatus.METHOD_NOT_ALLOWED, "仅支持 POST 请求");
            return;
        }
        String remoteAddress = request.getRemoteAddr();
        if (properties.isRequireHttps() && !isSecureTransport(request, remoteAddress)) {
            writeFailure(response, HttpStatus.FORBIDDEN, "必须通过 HTTPS 调用");
            return;
        }

        if (!isRemoteAllowed(remoteAddress)) {
            writeFailure(response, properties.isIpAllowlistConfigured()
                    ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE,
                    properties.isIpAllowlistConfigured() ? "请求来源不受信任" : "接口尚未完成源地址配置");
            return;
        }
        if (!rateLimiter.tryAcquire(
                "bluecard:ingress:" + remoteAddress,
                properties.getIngressRateLimitPerMinute())) {
            writeFailure(response, HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁");
            return;
        }
        if (!isJsonContentType(request.getContentType())) {
            writeFailure(response, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type 必须是 application/json");
            return;
        }

        int maxBytes = Math.max(1_024, properties.getMaxRequestBytes());
        if (request.getContentLengthLong() > maxBytes) {
            writeFailure(response, HttpStatus.PAYLOAD_TOO_LARGE, "请求体过大");
            return;
        }
        byte[] body;
        try {
            body = readLimited(request, maxBytes);
        } catch (PayloadTooLargeException e) {
            writeFailure(response, HttpStatus.PAYLOAD_TOO_LARGE, "请求体过大");
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(body);
            if (root == null || !root.isObject() || !root.path("parkNumber").isTextual()) {
                writeFailure(response, HttpStatus.BAD_REQUEST, "JSON 格式不合法");
                return;
            }
            signatureVerifier.verify(request.getHeader("sign"), root.path("parkNumber").asText());
        } catch (BluecardRequestException error) {
            writeFailure(response, error.getStatus(), error.getPublicMessage());
            return;
        } catch (Exception ignored) {
            writeFailure(response, HttpStatus.BAD_REQUEST, "JSON 格式不合法");
            return;
        }
        filterChain.doFilter(new CachedBodyRequest(request, body), response);
    }

    private byte[] readLimited(HttpServletRequest request, int maxBytes) throws IOException {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream(Math.min(maxBytes, 8_192))) {
            byte[] buffer = new byte[4_096];
            int total = 0;
            int read;
            while ((read = request.getInputStream().read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) throw new PayloadTooLargeException();
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private boolean isJsonContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) return false;
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            return MediaType.APPLICATION_JSON.isCompatibleWith(type)
                    || type.getSubtype().endsWith("+json");
        } catch (Exception ignored) {
            return false;
        }
    }

    private boolean isRemoteAllowed(String remoteAddress) {
        String configured = properties.getAllowedRemoteAddresses();
        if (configured == null || configured.isBlank()) {
            return !properties.isRequireIpAllowlist();
        }
        return matchesAddressList(remoteAddress, configured);
    }

    private boolean isSecureTransport(HttpServletRequest request, String remoteAddress) {
        if (request.isSecure()) return true;
        String trustedProxies = properties.getTrustedProxyAddresses();
        if (trustedProxies == null || trustedProxies.isBlank()
                || !matchesAddressList(remoteAddress, trustedProxies)) {
            return false;
        }
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        return forwardedProto != null && "https".equalsIgnoreCase(forwardedProto.trim());
    }

    private boolean matchesAddressList(String remoteAddress, String configured) {
        return Arrays.stream(configured.split(","))
                .map(String::trim)
                .filter(rule -> !rule.isEmpty())
                .anyMatch(rule -> matchesAddressRule(remoteAddress, rule));
    }

    private boolean matchesAddressRule(String remoteAddress, String rule) {
        try {
            String[] parts = rule.split("/", -1);
            if (parts.length > 2 || !parts[0].matches("[0-9a-fA-F:.]+")) return false;
            byte[] remote = InetAddress.getByName(remoteAddress).getAddress();
            byte[] network = InetAddress.getByName(parts[0]).getAddress();
            if (remote.length != network.length) return false;
            int prefix = parts.length == 2 ? Integer.parseInt(parts[1]) : remote.length * 8;
            if (prefix < 0 || prefix > remote.length * 8) return false;
            int fullBytes = prefix / 8;
            int remainingBits = prefix % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (remote[i] != network[i]) return false;
            }
            if (remainingBits == 0) return true;
            int mask = (0xff << (8 - remainingBits)) & 0xff;
            return (remote[fullBytes] & mask) == (network[fullBytes] & mask);
        } catch (Exception ignored) {
            return false;
        }
    }

    private void setSecurityHeaders(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Content-Type-Options", "nosniff");
    }

    private void writeFailure(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), BluecardHeartbeatResponse.fail(message));
    }

    private static final class PayloadTooLargeException extends IOException {
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    // 当前接口使用同步 MVC，不注册异步读取监听器。
                }

                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public int read(byte[] target, int offset, int length) {
                    return input.read(target, offset, length);
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
