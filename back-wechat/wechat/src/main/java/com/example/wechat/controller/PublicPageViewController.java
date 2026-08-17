package com.example.wechat.controller;

import com.example.wechat.controller.request.PageViewRequest;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.PublicPageViewService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/public/page-views")
public class PublicPageViewController {

    private final PublicPageViewService pageViewService;

    public PublicPageViewController(PublicPageViewService pageViewService) {
        this.pageViewService = pageViewService;
    }

    @PostMapping
    public ResponseEntity<?> record(@Valid @RequestBody PageViewRequest request) {
        if (!pageViewService.recordView(request.pageKey())) {
            return Resp.fail("不支持的页面标识");
        }
        return Resp.ok(Map.of("recorded", true));
    }
}
