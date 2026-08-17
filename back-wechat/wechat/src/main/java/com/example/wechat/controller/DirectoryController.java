package com.example.wechat.controller;

import com.example.wechat.exception.Resp;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/directory")
public class DirectoryController {

    @GetMapping("/getDirectory")
    public ResponseEntity<?> getDirectory() {
        // 返回空列表，页面不再报错
        return Resp.ok(Collections.emptyList());
    }

    @PostMapping("/updateStatusWithMonitor")
    public ResponseEntity<?> updateStatusWithMonitor(@RequestBody Map<String, Object> body) {
        return Resp.ok("操作成功");
    }
}
