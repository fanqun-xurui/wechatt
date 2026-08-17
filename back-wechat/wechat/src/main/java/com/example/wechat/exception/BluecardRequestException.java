package com.example.wechat.exception;

import org.springframework.http.HttpStatus;

public class BluecardRequestException extends RuntimeException {

    private final HttpStatus status;
    private final String publicMessage;

    public BluecardRequestException(HttpStatus status, String publicMessage) {
        super(publicMessage);
        this.status = status;
        this.publicMessage = publicMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getPublicMessage() {
        return publicMessage;
    }
}
