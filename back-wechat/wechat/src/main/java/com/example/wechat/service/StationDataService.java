package com.example.wechat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

@Slf4j
@Service
public class StationDataService {

    @Value("${yibo.api-base:}")
    private String apiBase;

    @Value("${yibo.partner-id:}")
    private String partnerId;

    @Value("${yibo.park-code-taican-south:}")
    private String parkCodeSouth;

    @Value("${yibo.sign-key}")
    private String signKey;

    private final BluecardParkingService bluecardParkingService;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper om = new ObjectMapper();

    private final ConcurrentHashMap<String, Map<String, Object>> stationData = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, SourceHealth> sourceHealth = new ConcurrentHashMap<>();

    @Value("${traffic-dashboard.station-stale-seconds:30}")
    private long staleSeconds;

    public StationDataService(BluecardParkingService bluecardParkingService) {
        this.bluecardParkingService = bluecardParkingService;
    }

    @PostConstruct
    public void init() {
        fetchAll();
    }

    @Scheduled(
            fixedDelayString = "${yibo.refresh-delay-ms:5000}",
            initialDelayString = "${yibo.refresh-initial-delay-ms:5000}")
    public void scheduledFetch() {
        fetchAll();
    }

    private void fetchAll() {
        refreshStation("taicangSouth");
    }

    public synchronized boolean refreshStation(String station) {
        if ("taicang".equals(station)) {
            // 太仓站由蓝卡每 30 秒推送；“刷新”仅从数据库重新读取最新快照。
            return bluecardParkingService.reloadLatestFromDatabase();
        }

        String parkCode;
        String stationName;
        if ("taicangSouth".equals(station)) {
            parkCode = parkCodeSouth;
            stationName = "太仓南站";
        } else {
            return false;
        }

        SourceHealth health = sourceHealth.computeIfAbsent(station, ignored -> new SourceHealth());
        health.lastAttemptAt = LocalDateTime.now();
        if (parkCode == null || parkCode.isBlank()) {
            health.configured = false;
            health.lastError = "未配置正式停车场编码 parkCode";
            return false;
        }
        health.configured = true;
        try {
            Map<String, Object> parkLotResult = callYiboApi("/PartnerService/ParkLot",
                    Map.of("parkCode", parkCode));
            if (parkLotResult == null) {
                health.lastError = "正式接口调用失败";
                return false;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> garages = (List<Map<String, Object>>) parkLotResult.get("garages");
            if (garages == null || garages.isEmpty()) {
                health.lastError = "正式接口返回空车库数据";
                return false;
            }

            int totalAll = 0, usedAll = 0, freeAll = 0;
            Map<String, Map<String, Object>> garageMap = new LinkedHashMap<>();
            for (Map<String, Object> garage : garages) {
                String code = String.valueOf(garage.getOrDefault("garagecode", ""));
                int total = Math.max(0, toInt(garage.get("totalCnt")));
                int free = Math.max(0, Math.min(total, toInt(garage.get("num"))));
                int used = total - free;
                totalAll += total;
                usedAll += used;
                freeAll += free;

                Map<String, Object> garageData = new LinkedHashMap<>();
                garageData.put("total", total);
                garageData.put("used", used);
                garageData.put("free", free);
                garageData.put("code", code);
                garageMap.put(code, garageData);
            }

            LocalDateTime successAt = LocalDateTime.now();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("updateTime", successAt.format(DateTimeFormatter.ofPattern("MM-dd HH:mm:ss")));
            data.put("parkingTotal", totalAll);
            data.put("parkingUsed", usedAll);
            data.put("parkingFree", freeAll);
            data.put("garages", garageMap);
            stationData.put(station, data);
            health.lastSuccessAt = successAt;
            health.lastError = "";
            return true;

        } catch (Exception e) {
            health.lastError = summarizeError(e);
            log.warn("{}数据刷新失败", stationName, e);
            return false;
        }
    }

    /** Call Yibo API */
    private Map<String, Object> callYiboApi(String path, Map<String, Object> body) {
        try {
            String json = om.writeValueAsString(body);
            String sign = md5(json + signKey);
            String url = apiBase + path + "?partnerid=" + partnerId + "&sign=" + sign;
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            JsonNode root = sendAndParse(req, path);

            if (root == null) return null;

            if (root.has("state") && root.get("state").asInt() != 0) {
                String desc = root.has("desc") ? root.get("desc").asText("") : "";
                log.warn("Yibo {} 返回业务错误 state={}, desc={}, parkCode={}, partnerId={}",
                        path, root.get("state").asInt(), desc, body.get("parkCode"), partnerId);
                return null;
            }

            Map<String, Object> result = new LinkedHashMap<>();

            // 剩余车位查询
            JsonNode arr = root.get("result");
            List<Map<String, Object>> garages = new ArrayList<>();
            if (arr != null && arr.isArray()) {
                for (JsonNode item : arr) {
                    Map<String, Object> g = new LinkedHashMap<>();
                    g.put("garagecode", item.path("garagecode").asText(""));
                    g.put("num", item.path("num").asText("0"));
                    g.put("totalCnt", item.path("totalCnt").asInt(0));
                    garages.add(g);
                }
            }
            result.put("garages", garages);

            return result;
        } catch (Exception e) {
            log.warn("Yibo {} 调用失败", path, e);
            return null;
        }
    }

    /**
     * Send HTTP request and parse response as JSON.
     * Handles gzip-compressed responses automatically.
     */
    private JsonNode sendAndParse(HttpRequest req, String path) {
        try {
            HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            int status = resp.statusCode();
            byte[] bodyBytes = resp.body();

            if (status != 200) {
                String preview = bodyBytes != null && bodyBytes.length > 0
                    ? new String(bodyBytes, 0, Math.min(200, bodyBytes.length), StandardCharsets.UTF_8)
                    : "(empty)";
                log.warn("Yibo {} HTTP {}: {}", path, status, preview);
                return null;
            }

            if (bodyBytes == null || bodyBytes.length == 0) {
                log.warn("Yibo {} 返回空响应", path);
                return null;
            }

            // Check for gzip magic bytes (0x1F 0x8B)
            String responseBody;
            if (bodyBytes.length >= 2 && (bodyBytes[0] & 0xFF) == 0x1F && (bodyBytes[1] & 0xFF) == 0x8B) {
                // Gzip compressed — decompress
                try (GZIPInputStream gzis = new GZIPInputStream(new ByteArrayInputStream(bodyBytes));
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = gzis.read(buf)) != -1) {
                        baos.write(buf, 0, n);
                    }
                    responseBody = baos.toString(StandardCharsets.UTF_8);
                }
            } else {
                responseBody = new String(bodyBytes, StandardCharsets.UTF_8);
            }

            log.debug("Yibo {} 响应长度: {}", path, responseBody.length());

            return om.readTree(responseBody);
        } catch (Exception e) {
            log.warn("Yibo {} 响应解析失败", path, e);
            return null;
        }
    }

    /** MD5 hash (32-char lowercase hex) */
    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private int toInt(Object val) {
        if (val == null) return 0;
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString()); } catch (Exception e) { return 0; }
    }

    public Map<String, Object> getStationData(String station) {
        if ("taicang".equals(station)) {
            return bluecardParkingService.getStationData();
        }
        Map<String, Object> data = stationData.get(station);
        if (data == null) {
            data = new LinkedHashMap<>();
            data.put("updateTime", "--:--:--");
            data.put("parkingTotal", 0); data.put("parkingUsed", 0); data.put("parkingFree", 0);
        }
        return data;
    }

    public Map<String, Object> getMonitorSnapshot(String station) {
        if ("taicang".equals(station)) {
            return bluecardParkingService.getMonitorSnapshot();
        }

        String stationName = "太仓南站";
        SourceHealth health = sourceHealth.computeIfAbsent(station, ignored -> new SourceHealth());
        Map<String, Object> data = new LinkedHashMap<>(getStationData(station));

        String status;
        String message;
        if (!health.configured) {
            status = "not_configured";
            message = health.lastError.isBlank() ? "正式接口尚未配置" : health.lastError;
        } else if (health.lastSuccessAt == null) {
            status = "error";
            message = health.lastError.isBlank() ? "尚未成功拉取正式数据" : health.lastError;
        } else if (!health.lastError.isBlank() && health.lastAttemptAt != null
                && health.lastAttemptAt.isAfter(health.lastSuccessAt)) {
            status = "error";
            message = "最近一次拉取失败，当前展示上次成功数据：" + health.lastError;
        } else if (Duration.between(health.lastSuccessAt, LocalDateTime.now()).getSeconds()
                > Math.max(15, staleSeconds)) {
            status = "stale";
            message = "数据已超过 " + Math.max(15, staleSeconds) + " 秒未更新";
        } else {
            status = "healthy";
            message = "正式接口数据正常";
        }

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("key", station);
        snapshot.put("name", stationName);
        snapshot.put("status", status);
        snapshot.put("healthy", "healthy".equals(status));
        snapshot.put("message", message);
        snapshot.put("lastAttemptAt", health.lastAttemptAt);
        snapshot.put("lastSuccessAt", health.lastSuccessAt);
        snapshot.put("data", data);
        return snapshot;
    }

    private String summarizeError(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) message = e.getClass().getSimpleName();
        return message.length() > 160 ? message.substring(0, 160) : message;
    }

    private static class SourceHealth {
        private volatile boolean configured = true;
        private volatile LocalDateTime lastAttemptAt;
        private volatile LocalDateTime lastSuccessAt;
        private volatile String lastError = "服务启动后尚未拉取";
    }
}
