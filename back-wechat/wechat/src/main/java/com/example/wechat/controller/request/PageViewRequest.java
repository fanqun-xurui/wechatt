package com.example.wechat.controller.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PageViewRequest(
        @NotBlank(message = "pageKey 不能为空")
        @Size(max = 64, message = "pageKey 长度不合法")
        String pageKey) {
}
