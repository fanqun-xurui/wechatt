package com.example.wechat.controller;

import com.example.wechat.exception.Resp;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/test")
public class TestController {
    @GetMapping("/addContract")
    public ResponseEntity<?> addContract() {
        return Resp.ok("ok");
    }
}
