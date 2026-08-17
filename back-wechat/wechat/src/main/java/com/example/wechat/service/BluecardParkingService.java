package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wechat.config.BluecardIntegrationProperties;
import com.example.wechat.controller.request.BluecardHeartbeatArea;
import com.example.wechat.controller.request.BluecardHeartbeatRequest;
import com.example.wechat.entity.BluecardParkingAreaSnapshot;
import com.example.wechat.entity.BluecardParkingSnapshot;
import com.example.wechat.exception.BluecardRequestException;
import com.example.wechat.mapper.BluecardParkingAreaSnapshotMapper;
import com.example.wechat.mapper.BluecardParkingSnapshotMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class BluecardParkingService {

    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("MM-dd HH:mm:ss");

    private final BluecardParkingSnapshotMapper snapshotMapper;
    private final BluecardParkingAreaSnapshotMapper areaMapper;
    private final BluecardIntegrationProperties properties;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, RecentPayload> recentPayloads = new ConcurrentHashMap<>();

    private volatile Map<String, Object> cachedData = emptyData();
    private volatile LocalDateTime lastAttemptAt;
    private volatile LocalDateTime lastSuccessAt;
    private volatile String lastError = "服务启动后尚未收到蓝卡推送";

    public BluecardParkingService(
            BluecardParkingSnapshotMapper snapshotMapper,
            BluecardParkingAreaSnapshotMapper areaMapper,
            BluecardIntegrationProperties properties,
            ObjectMapper objectMapper) {
        this.snapshotMapper = snapshotMapper;
        this.areaMapper = areaMapper;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void loadOnStartup() {
        if (!properties.isSignatureConfigured()) {
            log.warn("蓝卡太仓站推送接口未配置 parkNumber/signKey，接口保持关闭");
            return;
        }
        reloadLatestFromDatabase();
    }

    /**
     * 仅保存每个场库和区域的最新状态，避免 30 秒心跳形成无限增长的历史表。
     */
    @Transactional(rollbackFor = Exception.class)
    public synchronized void acceptHeartbeat(BluecardHeartbeatRequest request, String sourceAddress) {
        LocalDateTime receivedAt = LocalDateTime.now();
        lastAttemptAt = receivedAt;
        try {
            validateBusinessRules(request);
            String payloadHash = hashPayload(request);
            RecentPayload recent = recentPayloads.get(request.getParkNumber());
            if (recent != null
                    && recent.hash().equals(payloadHash)
                    && Duration.between(recent.acceptedAt(), receivedAt).getSeconds()
                    < Math.max(1, properties.getDuplicateSuppressionSeconds())) {
                lastSuccessAt = receivedAt;
                lastError = "";
                return;
            }

            BluecardParkingSnapshot existing = snapshotMapper.selectById(request.getParkNumber());
            boolean areasChanged = existing == null || !payloadHash.equals(existing.getPayloadHash());
            BluecardParkingSnapshot snapshot = toSnapshot(
                    request, payloadHash, sanitizeAddress(sourceAddress), receivedAt, existing);
            if (existing == null) snapshotMapper.insert(snapshot);
            else snapshotMapper.updateById(snapshot);

            if (areasChanged) {
                areaMapper.delete(new LambdaQueryWrapper<BluecardParkingAreaSnapshot>()
                        .eq(BluecardParkingAreaSnapshot::getParkNumber, request.getParkNumber()));
                for (BluecardHeartbeatArea area : request.getAreaList()) {
                    areaMapper.insert(toAreaSnapshot(request.getParkNumber(), area, receivedAt));
                }
            }

            cachedData = buildStationData(snapshot, toAreaSnapshots(request, receivedAt));
            recentPayloads.put(request.getParkNumber(), new RecentPayload(payloadHash, receivedAt));
            lastSuccessAt = receivedAt;
            lastError = "";
        } catch (BluecardRequestException e) {
            lastError = e.getPublicMessage();
            throw e;
        } catch (RuntimeException e) {
            lastError = "数据库写入失败";
            log.error("蓝卡太仓站心跳入库失败，parkNumber={}", request.getParkNumber(), e);
            throw e;
        }
    }

    public synchronized boolean reloadLatestFromDatabase() {
        if (!properties.isSignatureConfigured()) {
            lastError = "未配置蓝卡场库编号或签名密钥";
            return false;
        }
        try {
            BluecardParkingSnapshot snapshot = snapshotMapper.selectById(properties.getParkNumber());
            if (snapshot == null) {
                lastError = "尚未收到蓝卡太仓站推送";
                return false;
            }
            List<BluecardParkingAreaSnapshot> areas = areaMapper.selectList(
                    new LambdaQueryWrapper<BluecardParkingAreaSnapshot>()
                            .eq(BluecardParkingAreaSnapshot::getParkNumber, snapshot.getParkNumber())
                            .orderByAsc(BluecardParkingAreaSnapshot::getAreaId));
            cachedData = buildStationData(snapshot, areas);
            lastAttemptAt = snapshot.getReceivedAt();
            lastSuccessAt = snapshot.getReceivedAt();
            lastError = "";
            return true;
        } catch (RuntimeException e) {
            lastError = "蓝卡推送数据表读取失败";
            log.warn("读取蓝卡太仓站最新快照失败，请确认数据库迁移已执行", e);
            return false;
        }
    }

    public Map<String, Object> getStationData() {
        return new LinkedHashMap<>(cachedData);
    }

    public Map<String, Object> getMonitorSnapshot() {
        String status;
        String message;
        LocalDateTime now = LocalDateTime.now();
        if (!properties.isEndpointConfigured()) {
            status = "not_configured";
            message = "蓝卡推送接口尚未完成场库、密钥或源地址白名单配置";
        } else if (lastSuccessAt == null) {
            status = "error";
            message = lastError.isBlank() ? "尚未收到蓝卡太仓站推送" : lastError;
        } else if (!lastError.isBlank() && lastAttemptAt != null
                && lastAttemptAt.isAfter(lastSuccessAt)) {
            status = "error";
            message = "最近一次推送处理失败，当前展示上次成功数据：" + lastError;
        } else if (Duration.between(lastSuccessAt, now).getSeconds()
                > Math.max(30, properties.getStaleSeconds())) {
            status = "stale";
            message = "超过 " + Math.max(30, properties.getStaleSeconds()) + " 秒未收到蓝卡推送";
        } else {
            status = "healthy";
            message = "蓝卡推送数据正常";
        }

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("key", "taicang");
        snapshot.put("name", "太仓站");
        snapshot.put("status", status);
        snapshot.put("healthy", "healthy".equals(status));
        snapshot.put("message", message);
        snapshot.put("lastAttemptAt", lastAttemptAt);
        snapshot.put("lastSuccessAt", lastSuccessAt);
        snapshot.put("data", getStationData());
        return snapshot;
    }

    private void validateBusinessRules(BluecardHeartbeatRequest request) {
        validateCounts(
                request.getSpaceCount(), request.getFreeSpaceCount(),
                request.getBookSpaceCount(), request.getBookInParkCount(), "场库");
        Set<Integer> areaIds = new HashSet<>();
        for (BluecardHeartbeatArea area : request.getAreaList()) {
            validateCounts(
                    area.getSpaceCount(), area.getLastSpaceCount(),
                    area.getBookSpaceCount(), area.getBookInParkCount(), "区域");
            if (area.getSpaceCount() > request.getSpaceCount()) {
                throw badRequest("区域车位数不能大于场库总车位数");
            }
            if (!areaIds.add(area.getAreaId())) {
                throw badRequest("areaList 中存在重复的 areaId");
            }
        }
    }

    private void validateCounts(int total, int free, int bookable, int bookedInPark, String scope) {
        if (free > total || bookable > total || bookedInPark > total) {
            throw badRequest(scope + "车位数量关系不合法");
        }
    }

    private BluecardRequestException badRequest(String message) {
        return new BluecardRequestException(HttpStatus.BAD_REQUEST, message);
    }

    private String hashPayload(BluecardHeartbeatRequest request) {
        try {
            byte[] serialized = objectMapper.writeValueAsBytes(request);
            return java.util.HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(serialized));
        } catch (Exception e) {
            throw new IllegalStateException("无法计算请求摘要", e);
        }
    }

    private BluecardParkingSnapshot toSnapshot(
            BluecardHeartbeatRequest request,
            String payloadHash,
            String sourceAddress,
            LocalDateTime receivedAt,
            BluecardParkingSnapshot existing) {
        BluecardParkingSnapshot snapshot = new BluecardParkingSnapshot();
        snapshot.setParkNumber(request.getParkNumber());
        snapshot.setParkName(request.getParkName().trim());
        snapshot.setSpaceCount(request.getSpaceCount());
        snapshot.setFreeSpaceCount(request.getFreeSpaceCount());
        snapshot.setBookSpaceCount(request.getBookSpaceCount());
        snapshot.setBookInParkCount(request.getBookInParkCount());
        snapshot.setPayloadHash(payloadHash);
        snapshot.setSourceAddress(sourceAddress);
        snapshot.setReceivedAt(receivedAt);
        snapshot.setCreatedAt(existing == null ? receivedAt : existing.getCreatedAt());
        snapshot.setUpdatedAt(receivedAt);
        return snapshot;
    }

    private List<BluecardParkingAreaSnapshot> toAreaSnapshots(
            BluecardHeartbeatRequest request, LocalDateTime receivedAt) {
        List<BluecardParkingAreaSnapshot> areas = new ArrayList<>();
        for (BluecardHeartbeatArea area : request.getAreaList()) {
            areas.add(toAreaSnapshot(request.getParkNumber(), area, receivedAt));
        }
        return areas;
    }

    private BluecardParkingAreaSnapshot toAreaSnapshot(
            String parkNumber, BluecardHeartbeatArea area, LocalDateTime receivedAt) {
        BluecardParkingAreaSnapshot snapshot = new BluecardParkingAreaSnapshot();
        snapshot.setId(parkNumber + ":" + area.getAreaId());
        snapshot.setParkNumber(parkNumber);
        snapshot.setAreaId(area.getAreaId());
        snapshot.setAreaName(area.getAreaName().trim());
        snapshot.setSpaceCount(area.getSpaceCount());
        snapshot.setFreeSpaceCount(area.getLastSpaceCount());
        snapshot.setBookSpaceCount(area.getBookSpaceCount());
        snapshot.setBookInParkCount(area.getBookInParkCount());
        snapshot.setReceivedAt(receivedAt);
        return snapshot;
    }

    private Map<String, Object> buildStationData(
            BluecardParkingSnapshot snapshot, List<BluecardParkingAreaSnapshot> areas) {
        Map<String, Map<String, Object>> garages = new LinkedHashMap<>();
        for (BluecardParkingAreaSnapshot area : areas) {
            int total = Math.max(0, area.getSpaceCount());
            int free = Math.max(0, Math.min(total, area.getFreeSpaceCount()));
            Map<String, Object> garage = new LinkedHashMap<>();
            garage.put("code", Integer.toString(area.getAreaId()));
            garage.put("name", area.getAreaName());
            garage.put("total", total);
            garage.put("used", total - free);
            garage.put("free", free);
            garage.put("bookable", area.getBookSpaceCount());
            garage.put("bookedInPark", area.getBookInParkCount());
            garages.put(Integer.toString(area.getAreaId()), garage);
        }

        int total = Math.max(0, snapshot.getSpaceCount());
        int free = Math.max(0, Math.min(total, snapshot.getFreeSpaceCount()));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sourceMode", "push");
        data.put("parkNumber", snapshot.getParkNumber());
        data.put("parkName", snapshot.getParkName());
        data.put("updateTime", snapshot.getReceivedAt().format(DISPLAY_TIME));
        data.put("parkingTotal", total);
        data.put("parkingUsed", total - free);
        data.put("parkingFree", free);
        data.put("bookSpaceCount", snapshot.getBookSpaceCount());
        data.put("bookInParkCount", snapshot.getBookInParkCount());
        data.put("garages", garages);
        return data;
    }

    private String sanitizeAddress(String sourceAddress) {
        if (sourceAddress == null) return "";
        String trimmed = sourceAddress.trim();
        return trimmed.length() <= 64 ? trimmed : trimmed.substring(0, 64);
    }

    private static Map<String, Object> emptyData() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sourceMode", "push");
        data.put("updateTime", "--:--:--");
        data.put("parkingTotal", 0);
        data.put("parkingUsed", 0);
        data.put("parkingFree", 0);
        data.put("garages", Map.of());
        return data;
    }

    private record RecentPayload(String hash, LocalDateTime acceptedAt) {
    }
}
