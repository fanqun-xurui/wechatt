package com.example.wechat.security;

import com.example.wechat.entity.JWTUser;
import com.example.wechat.service.OperationLogService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Records successful staff write operations once, after the controller has completed its work. */
@Slf4j
public class OperationLogFilter extends OncePerRequestFilter {

    private final OperationLogService operationLogService;
    private final ObjectMapper objectMapper;

    public OperationLogFilter(OperationLogService operationLogService, ObjectMapper objectMapper) {
        this.operationLogService = operationLogService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        if (!("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))) {
            return true;
        }
        String path = request.getRequestURI();
        return !path.startsWith("/api/v1/") || path.startsWith("/api/v1/public/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper cachedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(cachedRequest, wrapped);
            if (isSuccessfulApiResponse(wrapped)) {
                record(cachedRequest);
            }
        } finally {
            wrapped.copyBodyToResponse();
        }
    }

    private boolean isSuccessfulApiResponse(ContentCachingResponseWrapper response) {
        if (response.getStatus() < 200 || response.getStatus() >= 300) return false;
        String contentType = response.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).contains(MediaType.APPLICATION_JSON_VALUE)) {
            return false;
        }
        try {
            JsonNode body = objectMapper.readTree(response.getContentAsByteArray());
            return body == null || !body.has("code") || body.path("code").asInt(500) == 200;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void record(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof JWTUser user)) return;
        String path = request.getRequestURI();
        try {
            operationLogService.record(
                    user.getUserId(), user.getUsername(), user.getRealName(),
                    actionFor(request, path), moduleFor(request, path), path);
        } catch (Exception e) {
            // Audit persistence must not turn a completed management operation into a failed request.
            log.warn("Unable to record operation log for {} {}", request.getMethod(), path, e);
        }
    }

    private String actionFor(HttpServletRequest request, String path) {
        String method = request.getMethod();
        if ("DELETE".equalsIgnoreCase(method)) return "删除";
        if (path.endsWith("/top")) return "置顶设置";
        if (path.endsWith("/status")) return statusAction(path, request);
        if (path.endsWith("/move")) return "调整排序";
        if (path.contains("/upload") || path.endsWith("/images")) return "上传图片";
        if (path.contains("/tencent/import")) return "导入数据";
        if (path.contains("/permissions") && "POST".equalsIgnoreCase(method)) return "新增账号";
        if ("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)) return "编辑";
        return requestHasId(request) ? "编辑" : "新增";
    }

    private String statusAction(String path, HttpServletRequest request) {
        JsonNode body = requestBody(request);
        if (path.contains("/permissions")) {
            return body.path("enabled").asBoolean(false) ? "解除拉黑" : "拉黑";
        }
        if (path.contains("/schools") || path.contains("/repairCar") || path.contains("/rentCar")) {
            return body.path("status").asInt(1) == 1 ? "上架" : "下架";
        }
        return "更新状态";
    }

    private boolean requestHasId(HttpServletRequest request) {
        JsonNode body = requestBody(request);
        return body.hasNonNull("id") && !body.path("id").asText().isBlank();
    }

    private JsonNode requestBody(HttpServletRequest request) {
        if (!(request instanceof ContentCachingRequestWrapper cached)) return objectMapper.createObjectNode();
        try {
            byte[] bytes = cached.getContentAsByteArray();
            return bytes.length == 0 ? objectMapper.createObjectNode() : objectMapper.readTree(bytes);
        } catch (Exception ignored) {
            return objectMapper.createObjectNode();
        }
    }

    private String moduleFor(HttpServletRequest request, String path) {
        if (path.contains("/workNotice")) return "水运服务-作业公告";
        if (path.contains("/schools") || path.contains("/learnDriving")) return "民生出行-我要学车";
        if (path.contains("/repairCar")) return "民生出行-我要修车";
        if (path.contains("/rentCar")) return "民生出行-我要租车";
        if (path.contains("/emergencyPhone")) return "紧急救助-应急电话";
        if (path.contains("/foundNotice")) return "紧急救助-失物招领";
        if (path.contains("/sendCourier")) return "民生出行-快递服务";
        if (path.contains("/permissions")) return "系统管理-配置权限";
        if (path.contains("/directory")) return "系统管理-目录监控";
        if (path.contains("/files")) return imageUploadModule(request);
        if (path.contains("/user")) return "账号信息";
        return "后台管理";
    }

    String imageUploadModule(HttpServletRequest request) {
        Object folderAttribute = request.getAttribute("operationLogImageFolder");
        String folder = folderAttribute != null ? folderAttribute.toString() : request.getParameter("folder");
        if (folder == null) return "后台图片管理";
        return switch (folder.trim()) {
            case "失物招领" -> "失物招领-后台图片管理";
            case "驾校" -> "我要学车-后台图片管理";
            case "修车店" -> "我要修车-后台图片管理";
            case "租车店" -> "我要租车-后台图片管理";
            default -> "后台图片管理";
        };
    }
}
