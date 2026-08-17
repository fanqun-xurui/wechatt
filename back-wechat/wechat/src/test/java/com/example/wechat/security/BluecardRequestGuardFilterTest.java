package com.example.wechat.security;

import com.example.wechat.config.BluecardIntegrationProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BluecardRequestGuardFilterTest {

    private BluecardIntegrationProperties properties;
    private BluecardRequestGuardFilter filter;

    @BeforeEach
    void setUp() {
        properties = new BluecardIntegrationProperties();
        properties.setParkNumber("p170818090938");
        properties.setSignKey("vendor-secret-key");
        properties.setRequireHttps(false);
        properties.setRequireIpAllowlist(true);
        properties.setAllowedRemoteAddresses("127.0.0.1,203.0.113.0/24");
        properties.setMaxRequestBytes(1024);
        ObjectMapper objectMapper = new ObjectMapper();
        filter = new BluecardRequestGuardFilter(
                properties,
                new BluecardRateLimiter(),
                new BluecardSignatureVerifier(properties),
                objectMapper);
    }

    @Test
    void validSignedJsonReachesMvcChain() throws Exception {
        MockHttpServletRequest request = request(validBody());
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals(200, response.getStatus());
    }

    @Test
    void invalidSignatureIsRejectedBeforeMvcDeserialization() throws Exception {
        MockHttpServletRequest request = request(validBody());
        request.removeHeader("sign");
        request.addHeader("sign", "00000000000000000000000000000000");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(401, response.getStatus());
        assertEquals(true, response.getContentAsString().contains("签名校验失败"));
    }

    @Test
    void oversizedBodyIsRejectedBeforeJsonParsing() throws Exception {
        properties.setMaxRequestBytes(1024);
        MockHttpServletRequest request = request("{\"parkNumber\":\"p170818090938\",\"padding\":\""
                + "x".repeat(1500) + "\"}");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(413, response.getStatus());
    }

    @Test
    void untrustedRemoteAddressIsRejected() throws Exception {
        MockHttpServletRequest request = request(validBody());
        request.setRemoteAddr("198.51.100.20");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(403, response.getStatus());
    }

    @Test
    void forwardedHttpsFromUntrustedProxyIsRejected() throws Exception {
        properties.setRequireHttps(true);
        MockHttpServletRequest request = request(validBody());
        request.addHeader("X-Forwarded-Proto", "https");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(403, response.getStatus());
    }

    @Test
    void forwardedHttpsFromConfiguredProxyIsAccepted() throws Exception {
        properties.setRequireHttps(true);
        properties.setTrustedProxyAddresses("127.0.0.1");
        MockHttpServletRequest request = request(validBody());
        request.addHeader("X-Forwarded-Proto", "https");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals(200, response.getStatus());
    }

    private MockHttpServletRequest request(String body) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", BluecardRequestGuardFilter.ENDPOINT);
        request.setRequestURI(BluecardRequestGuardFilter.ENDPOINT);
        request.setRemoteAddr("127.0.0.1");
        request.setContentType("application/json");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        request.addHeader("sign", BluecardSignatureVerifier.md5(
                properties.getSignKey() + properties.getParkNumber()));
        return request;
    }

    private String validBody() {
        return "{\"parkNumber\":\"p170818090938\",\"parkName\":\"太仓站\"," +
                "\"spaceCount\":400,\"freeSpaceCount\":100," +
                "\"bookSpaceCount\":100,\"bookInParkCount\":50,\"areaList\":[]}";
    }
}
