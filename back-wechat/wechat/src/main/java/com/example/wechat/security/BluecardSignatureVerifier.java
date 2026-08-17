package com.example.wechat.security;

import com.example.wechat.config.BluecardIntegrationProperties;
import com.example.wechat.exception.BluecardRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Component
public class BluecardSignatureVerifier {

    private static final Pattern LOWERCASE_MD5 = Pattern.compile("^[0-9a-f]{32}$");
    private final BluecardIntegrationProperties properties;

    public BluecardSignatureVerifier(BluecardIntegrationProperties properties) {
        this.properties = properties;
    }

    public void verify(String suppliedSign, String suppliedParkNumber) {
        if (!properties.isSignatureConfigured()) {
            throw new BluecardRequestException(
                    HttpStatus.SERVICE_UNAVAILABLE, "接口尚未完成安全配置");
        }

        String candidate = suppliedSign == null ? "" : suppliedSign;
        String parkNumber = suppliedParkNumber == null ? "" : suppliedParkNumber;
        String expected = md5(properties.getSignKey() + parkNumber);

        boolean formatValid = LOWERCASE_MD5.matcher(candidate).matches();
        boolean signatureValid = formatValid && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                candidate.getBytes(StandardCharsets.US_ASCII));
        boolean parkValid = MessageDigest.isEqual(
                properties.getParkNumber().getBytes(StandardCharsets.UTF_8),
                parkNumber.getBytes(StandardCharsets.UTF_8));

        if (!signatureValid || !parkValid) {
            throw new BluecardRequestException(HttpStatus.UNAUTHORIZED, "签名校验失败");
        }
    }

    static String md5(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JVM 不支持 MD5", e);
        }
    }
}
