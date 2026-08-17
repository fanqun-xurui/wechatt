package com.example.wechat.controller;

import com.example.wechat.controller.request.LoginInfoParam;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.LoginService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/login")
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    @PostMapping("/manage")
    public ResponseEntity<?> loginManage(@RequestBody LoginInfoParam loginInfoParam) {
        return Resp.ok(loginService.loginManage(loginInfoParam));
    }
    @PostMapping("/normal")
    public ResponseEntity<?> loginNormal(@RequestBody LoginInfoParam loginInfoParam) {
        return Resp.ok(loginService.loginNormal(loginInfoParam));
    }
    @PostMapping("/getPermission")
    public ResponseEntity<?> getPermission(@RequestBody LoginInfoParam loginInfoParam) {
        return Resp.ok(loginService.getPermission(loginInfoParam));
    }
}
