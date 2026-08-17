package com.example.wechat.controller;

import com.example.wechat.config.BluecardIntegrationProperties;
import com.example.wechat.controller.request.BluecardHeartbeatRequest;
import com.example.wechat.controller.response.BluecardHeartbeatResponse;
import com.example.wechat.exception.BluecardRequestException;
import com.example.wechat.security.BluecardRateLimiter;
import com.example.wechat.security.BluecardSignatureVerifier;
import com.example.wechat.service.BluecardParkingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/integrations/bluecard")
public class BluecardHeartbeatController {

    private final BluecardSignatureVerifier signatureVerifier;
    private final BluecardRateLimiter rateLimiter;
    private final BluecardIntegrationProperties properties;
    private final BluecardParkingService parkingService;

    public BluecardHeartbeatController(
            BluecardSignatureVerifier signatureVerifier,
            BluecardRateLimiter rateLimiter,
            BluecardIntegrationProperties properties,
            BluecardParkingService parkingService) {
        this.signatureVerifier = signatureVerifier;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.parkingService = parkingService;
    }

    @PostMapping(path = "/heartbeat", consumes = "application/json", produces = "application/json")
    public ResponseEntity<BluecardHeartbeatResponse> heartbeat(
            @RequestHeader(name = "sign", required = false) String sign,
            @Valid @RequestBody BluecardHeartbeatRequest request,
            HttpServletRequest servletRequest) {
        signatureVerifier.verify(sign, request.getParkNumber());
        if (!rateLimiter.tryAcquire(
                "bluecard:park:" + request.getParkNumber(),
                properties.getParkRateLimitPerMinute())) {
            throw new BluecardRequestException(HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁");
        }
        parkingService.acceptHeartbeat(request, servletRequest.getRemoteAddr());
        return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(BluecardHeartbeatResponse.success(System.currentTimeMillis()));
    }
}
