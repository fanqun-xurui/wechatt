package com.example.wechat.config;

import com.example.wechat.controller.BluecardHeartbeatController;
import com.example.wechat.controller.response.BluecardHeartbeatResponse;
import com.example.wechat.exception.BluecardRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice(assignableTypes = BluecardHeartbeatController.class)
public class BluecardHeartbeatExceptionHandler {

    @ExceptionHandler(BluecardRequestException.class)
    public ResponseEntity<BluecardHeartbeatResponse> handleBluecardRequest(BluecardRequestException error) {
        return failure(error.getStatus(), error.getPublicMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BluecardHeartbeatResponse> handleValidation(MethodArgumentNotValidException ignored) {
        return failure(HttpStatus.BAD_REQUEST, "请求参数不合法");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<BluecardHeartbeatResponse> handleUnreadable(HttpMessageNotReadableException ignored) {
        return failure(HttpStatus.BAD_REQUEST, "JSON 格式不合法");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BluecardHeartbeatResponse> handleUnexpected(Exception error) {
        log.error("蓝卡心跳接口处理异常", error);
        return failure(HttpStatus.INTERNAL_SERVER_ERROR, "服务暂时不可用");
    }

    private ResponseEntity<BluecardHeartbeatResponse> failure(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .header("Cache-Control", "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(BluecardHeartbeatResponse.fail(message));
    }
}
