package com.example.wechat.task;

import com.example.wechat.entity.ParkingSpaceOccupancy;
import com.example.wechat.service.ParkingSpaceOccupancyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.Duration;
import java.time.LocalDateTime;

@Component
@Slf4j
public class ParkingSpaceScheduleTask {

    private final RestTemplate restTemplate;
    private final ParkingSpaceOccupancyService parkingSpaceOccupancyService;

    @Value("${parking-space.api-url:}")
    private String apiUrl;

    @Value("${traffic-dashboard.parking204-stale-seconds:120}")
    private long staleSeconds;

    private volatile LocalDateTime lastAttemptAt;
    private volatile LocalDateTime lastSuccessAt;
    private volatile String lastError = "服务启动后尚未同步";
    private volatile boolean syncing;

    public ParkingSpaceScheduleTask(
            RestTemplate restTemplate,
            ParkingSpaceOccupancyService parkingSpaceOccupancyService) {
        this.restTemplate = restTemplate;
        this.parkingSpaceOccupancyService = parkingSpaceOccupancyService;
    }

    // 上一次同步结束后再等待，避免慢请求导致多个同步任务重叠。
    @Scheduled(fixedDelayString = "${parking-space.refresh-delay-ms:30000}")
    public void fetchAndSaveParkingSpaceData() {
        refreshNow();
    }

    /**
     * 立即从正式 204 数据源同步，供定时任务和交通看板手动刷新共用。
     */
    public synchronized boolean refreshNow() {
        if (apiUrl == null || apiUrl.isBlank()) {
            lastError = "正式接口尚未配置";
            log.debug("跳过车位占用数据同步：parking-space.api-url 未配置");
            return false;
        }

        syncing = true;
        lastAttemptAt = LocalDateTime.now();
        log.info("开始拉取车位占用数据...");
        try {
            // 发送 GET 请求并解析为 List<ParkingSpaceOccupancy>
            ResponseEntity<List<ParkingSpaceOccupancy>> response = restTemplate.exchange(
                    apiUrl,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<ParkingSpaceOccupancy>>() {}
            );

            List<ParkingSpaceOccupancy> dataList = response.getBody();

            if (dataList != null && !dataList.isEmpty()) {
                parkingSpaceOccupancyService.saveOrUpdateBatchFromApi(dataList);
                lastSuccessAt = LocalDateTime.now();
                lastError = "";
                log.info("车位占用数据同步成功，本次同步条数: {}", dataList.size());
                return true;
            } else {
                lastError = "正式接口返回空数据";
                log.warn("接口返回数据为空");
                return false;
            }
        } catch (Exception e) {
            lastError = summarizeError(e);
            log.error("拉取或保存车位占用数据时发生异常: ", e);
            return false;
        } finally {
            syncing = false;
        }
    }

    public Map<String, Object> getMonitorSnapshot() {
        List<ParkingSpaceOccupancy> data = parkingSpaceOccupancyService.query()
                .orderByAsc("type_id").list();
        LocalDateTime newestDataTime = data.stream()
                .map(ParkingSpaceOccupancy::getUpdateTime)
                .filter(java.util.Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(lastSuccessAt);

        String status;
        String message;
        if (syncing) {
            status = "refreshing";
            message = "正在拉取正式接口数据";
        } else if (newestDataTime == null || data.isEmpty()) {
            status = "error";
            message = lastError.isBlank() ? "尚无可用数据" : lastError;
        } else if (!lastError.isBlank() && lastAttemptAt != null
                && (lastSuccessAt == null || lastAttemptAt.isAfter(lastSuccessAt))) {
            status = "error";
            message = "最近一次同步失败，当前展示上次成功数据：" + lastError;
        } else if (Duration.between(newestDataTime, LocalDateTime.now()).getSeconds() > Math.max(30, staleSeconds)) {
            status = "stale";
            message = "数据已超过 " + Math.max(30, staleSeconds) + " 秒未更新";
        } else {
            status = "healthy";
            message = "正式接口数据正常";
        }

        int total = data.stream().map(ParkingSpaceOccupancy::getSpaceCount)
                .filter(java.util.Objects::nonNull).mapToInt(Integer::intValue).sum();
        int occupied = data.stream().map(ParkingSpaceOccupancy::getSpaceOccupancy)
                .filter(java.util.Objects::nonNull).mapToInt(Integer::intValue).sum();
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("key", "parking204");
        snapshot.put("name", "204国道服务区");
        snapshot.put("status", status);
        snapshot.put("healthy", "healthy".equals(status));
        snapshot.put("message", message);
        snapshot.put("lastAttemptAt", lastAttemptAt);
        snapshot.put("lastSuccessAt", newestDataTime);
        snapshot.put("total", total);
        snapshot.put("occupied", occupied);
        snapshot.put("free", Math.max(0, total - occupied));
        snapshot.put("items", data);
        return snapshot;
    }

    private String summarizeError(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) message = e.getClass().getSimpleName();
        return message.length() > 160 ? message.substring(0, 160) : message;
    }
}

