package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wechat.entity.OperationLog;
import com.example.wechat.entity.PublicApiCallDaily;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.OperationLogService;
import com.example.wechat.service.PublicApiCallStatisticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/system")
public class SystemManagementController {

    private final PublicApiCallStatisticsService statisticsService;
    private final OperationLogService operationLogService;

    public SystemManagementController(
            PublicApiCallStatisticsService statisticsService,
            OperationLogService operationLogService) {
        this.statisticsService = statisticsService;
        this.operationLogService = operationLogService;
    }

    @GetMapping("/api-calls")
    public ResponseEntity<?> apiCalls(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String keyword) {
        IPage<PublicApiCallDaily> page = statisticsService.page(pageNum, pageSize, startDate, endDate, keyword);
        return Resp.ok(page);
    }

    @GetMapping("/api-calls/summary")
    public ResponseEntity<?> apiCallSummary() {
        Map<String, Long> summary = statisticsService.summary();
        return Resp.ok(summary);
    }

    @GetMapping("/operation-logs")
    public ResponseEntity<?> operationLogs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) String keyword) {
        IPage<OperationLog> page = operationLogService.page(pageNum, pageSize, startTime, endTime, keyword);
        return Resp.ok(page);
    }

}
