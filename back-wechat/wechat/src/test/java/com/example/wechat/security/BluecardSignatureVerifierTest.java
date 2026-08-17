package com.example.wechat.security;

import com.example.wechat.config.BluecardIntegrationProperties;
import com.example.wechat.exception.BluecardRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BluecardSignatureVerifierTest {

    private BluecardIntegrationProperties properties;
    private BluecardSignatureVerifier verifier;

    @BeforeEach
    void setUp() {
        properties = new BluecardIntegrationProperties();
        properties.setParkNumber("p170818090938");
        properties.setSignKey("vendor-secret-key");
        verifier = new BluecardSignatureVerifier(properties);
    }

    @Test
    void acceptsDocumentedLowercaseMd5Signature() {
        String sign = BluecardSignatureVerifier.md5("vendor-secret-keyp170818090938");
        assertDoesNotThrow(() -> verifier.verify(sign, "p170818090938"));
    }

    @Test
    void rejectsUppercaseSignatureEvenWhenDigestBytesMatch() {
        String sign = BluecardSignatureVerifier.md5("vendor-secret-keyp170818090938").toUpperCase();
        BluecardRequestException error = assertThrows(
                BluecardRequestException.class,
                () -> verifier.verify(sign, "p170818090938"));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatus());
    }

    @Test
    void rejectsUnknownParkWithoutLeakingWhichCheckFailed() {
        String sign = BluecardSignatureVerifier.md5("vendor-secret-keyother-park");
        BluecardRequestException error = assertThrows(
                BluecardRequestException.class,
                () -> verifier.verify(sign, "other-park"));
        assertEquals("签名校验失败", error.getPublicMessage());
    }

    @Test
    void failsClosedWhenSecretIsMissing() {
        properties.setSignKey("");
        BluecardRequestException error = assertThrows(
                BluecardRequestException.class,
                () -> verifier.verify("00000000000000000000000000000000", "p170818090938"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatus());
    }
}
