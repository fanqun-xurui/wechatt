package com.example.wechat.controller;

import com.example.wechat.exception.Resp;
import com.example.wechat.service.StationDataService;
import com.example.wechat.task.ParkingSpaceScheduleTask;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/traffic-dashboard")
public class TrafficDashboardController {

    private final ParkingSpaceScheduleTask parkingSpaceTask;
    private final StationDataService stationDataService;

    public TrafficDashboardController(
            ParkingSpaceScheduleTask parkingSpaceTask,
            StationDataService stationDataService) {
        this.parkingSpaceTask = parkingSpaceTask;
        this.stationDataService = stationDataService;
    }

    @GetMapping("/snapshot")
    public ResponseEntity<?> snapshot(@RequestParam(defaultValue = "false") boolean refresh) {
        if (refresh) {
            parkingSpaceTask.refreshNow();
            stationDataService.refreshStation("taicangSouth");
            stationDataService.refreshStation("taicang");
        }

        Map<String, Object> parking204 = parkingSpaceTask.getMonitorSnapshot();
        Map<String, Object> taicangSouth = stationDataService.getMonitorSnapshot("taicangSouth");
        Map<String, Object> taicang = stationDataService.getMonitorSnapshot("taicang");
        List<Map<String, Object>> sources = List.of(parking204, taicangSouth, taicang);

        List<Map<String, Object>> alarms = new ArrayList<>();
        for (Map<String, Object> source : sources) {
            if (!Boolean.TRUE.equals(source.get("healthy"))) {
                Map<String, Object> alarm = new LinkedHashMap<>();
                alarm.put("source", source.get("key"));
                alarm.put("name", source.get("name"));
                alarm.put("status", source.get("status"));
                alarm.put("message", source.get("message"));
                alarms.add(alarm);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", LocalDateTime.now());
        result.put("healthy", alarms.isEmpty());
        result.put("alarmCount", alarms.size());
        result.put("alarms", alarms);
        result.put("parking204", parking204);
        result.put("taicangSouth", taicangSouth);
        result.put("taicang", taicang);
        return Resp.ok(result);
    }

    /**
     * 单独返回一个交通数据源，避免三个独立看板互相触发无关接口刷新。
     */
    @GetMapping("/source/{sourceKey}")
    public ResponseEntity<?> source(
            @PathVariable String sourceKey,
            @RequestParam(defaultValue = "false") boolean refresh) {
        if (!isSupportedSource(sourceKey)) {
            return Resp.fail(400, "未知交通数据源");
        }

        if (refresh) {
            refreshSource(sourceKey);
        }

        Map<String, Object> source = getSourceSnapshot(sourceKey);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", LocalDateTime.now());
        result.put("healthy", Boolean.TRUE.equals(source.get("healthy")));
        result.put("source", source);
        return Resp.ok(result);
    }

    private boolean isSupportedSource(String sourceKey) {
        return "parking204".equals(sourceKey)
                || "taicangSouth".equals(sourceKey)
                || "taicang".equals(sourceKey);
    }

    private void refreshSource(String sourceKey) {
        if ("parking204".equals(sourceKey)) {
            parkingSpaceTask.refreshNow();
            return;
        }
        stationDataService.refreshStation(sourceKey);
    }

    private Map<String, Object> getSourceSnapshot(String sourceKey) {
        if ("parking204".equals(sourceKey)) {
            return parkingSpaceTask.getMonitorSnapshot();
        }
        return stationDataService.getMonitorSnapshot(sourceKey);
    }
}
