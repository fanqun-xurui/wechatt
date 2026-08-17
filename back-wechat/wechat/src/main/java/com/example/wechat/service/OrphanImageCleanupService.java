package com.example.wechat.service;

import com.example.wechat.entity.DrivingSchool;
import com.example.wechat.entity.FoundNotice;
import com.example.wechat.entity.RentCar;
import com.example.wechat.entity.RepairCar;
import com.example.wechat.entity.SchoolImage;
import com.example.wechat.mapper.SchoolImageMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class OrphanImageCleanupService {

    static final int RECENT_UPLOAD_GRACE_MINUTES = 10;
    private static final List<String> MANAGED_FOLDERS = List.of("驾校", "修车店", "租车店", "失物招领");

    private final MinioService minioService;
    private final DrivingSchoolService drivingSchoolService;
    private final RepairCarService repairCarService;
    private final RentCarService rentCarService;
    private final FoundNoticeService foundNoticeService;
    private final SchoolImageMapper schoolImageMapper;
    private final ObjectMapper objectMapper;

    public OrphanImageCleanupService(
            MinioService minioService,
            DrivingSchoolService drivingSchoolService,
            RepairCarService repairCarService,
            RentCarService rentCarService,
            FoundNoticeService foundNoticeService,
            SchoolImageMapper schoolImageMapper,
            ObjectMapper objectMapper) {
        this.minioService = minioService;
        this.drivingSchoolService = drivingSchoolService;
        this.repairCarService = repairCarService;
        this.rentCarService = rentCarService;
        this.foundNoticeService = foundNoticeService;
        this.schoolImageMapper = schoolImageMapper;
        this.objectMapper = objectMapper;
    }

    @Scheduled(
            cron = "${orphan-image.cleanup.cron:0 0 3 * * *}",
            zone = "${orphan-image.cleanup.zone:Asia/Shanghai}")
    public void scheduledCleanup() {
        try {
            CleanupResult result = cleanup();
            log.info(
                    "孤立图片定时清理完成: 扫描={}, 已引用={}, 跳过最近上传={}, 删除={}, 失败={}, 释放字节={}",
                    result.scannedCount(), result.referencedCount(), result.skippedRecentCount(),
                    result.deletedCount(), result.failedCount(), result.deletedBytes());
        } catch (Exception e) {
            log.error("孤立图片定时清理失败，请检查 MinIO 和数据库连接", e);
        }
    }

    public CleanupResult cleanup() throws Exception {
        List<MinioService.StoredObject> objects = minioService.listDefaultBucketObjects(MANAGED_FOLDERS);
        Set<String> referenced = collectReferencedObjectNames();
        Instant recentCutoff = Instant.now().minus(RECENT_UPLOAD_GRACE_MINUTES, ChronoUnit.MINUTES);
        List<MinioService.StoredObject> candidates = new ArrayList<>();
        int referencedCount = 0;
        int recentCount = 0;

        for (MinioService.StoredObject object : objects) {
            if (referenced.contains(object.objectName())) {
                referencedCount++;
            } else if (object.lastModified() == null
                    || !object.lastModified().isBefore(recentCutoff)) {
                recentCount++;
            } else {
                candidates.add(object);
            }
        }

        // Refresh immediately before deletion in case a form was saved during the MinIO scan.
        Set<String> refreshedReferences = collectReferencedObjectNames();
        int newlyReferencedCount = 0;
        int deletedCount = 0;
        int failedCount = 0;
        long deletedBytes = 0;
        for (MinioService.StoredObject candidate : candidates) {
            if (refreshedReferences.contains(candidate.objectName())) {
                newlyReferencedCount++;
                continue;
            }
            try {
                minioService.deleteDefaultBucketObject(candidate.objectName());
                deletedCount++;
                deletedBytes += candidate.size();
            } catch (Exception e) {
                failedCount++;
                log.warn("删除孤立图片失败: {}", candidate.objectName(), e);
            }
        }

        return new CleanupResult(
                objects.size(), referencedCount + newlyReferencedCount, recentCount,
                deletedCount, failedCount, deletedBytes, RECENT_UPLOAD_GRACE_MINUTES);
    }

    private Set<String> collectReferencedObjectNames() {
        Set<String> referenced = new LinkedHashSet<>();
        Set<String> existingSchoolIds = new LinkedHashSet<>();
        for (DrivingSchool school : drivingSchoolService.list()) {
            if (school.getId() != null) existingSchoolIds.add(school.getId());
            addUrl(referenced, school.getCoverImage());
        }
        for (SchoolImage image : schoolImageMapper.selectList(null)) {
            if (existingSchoolIds.contains(image.getSchoolId())) {
                addUrl(referenced, image.getImageUrl());
            }
        }
        for (RepairCar item : repairCarService.list()) {
            addUrl(referenced, item.getCoverImage());
            addJsonUrls(referenced, item.getImages());
        }
        for (RentCar item : rentCarService.list()) {
            addUrl(referenced, item.getCoverImage());
            addJsonUrls(referenced, item.getImages());
        }
        for (FoundNotice item : foundNoticeService.list()) {
            addUrl(referenced, item.getPhoto());
            addJsonUrls(referenced, item.getImages());
        }
        return referenced;
    }

    private void addJsonUrls(Set<String> referenced, String json) {
        if (json == null || json.isBlank()) return;
        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isArray()) return;
            for (JsonNode node : root) {
                if (node.isTextual()) {
                    addUrl(referenced, node.asText());
                } else if (node.isObject()) {
                    if (node.hasNonNull("url")) addUrl(referenced, node.path("url").asText());
                    if (node.hasNonNull("imageUrl")) addUrl(referenced, node.path("imageUrl").asText());
                }
            }
        } catch (Exception e) {
            log.warn("无法解析历史图片字段，已跳过: {}", json, e);
        }
    }

    private void addUrl(Set<String> referenced, String rawUrl) {
        String objectName = toManagedObjectName(rawUrl);
        if (objectName != null) referenced.add(objectName);
    }

    private String toManagedObjectName(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) return null;
        String value = rawUrl.trim().replace('\\', '/');
        int queryIndex = value.indexOf('?');
        if (queryIndex >= 0) value = value.substring(0, queryIndex);
        int fragmentIndex = value.indexOf('#');
        if (fragmentIndex >= 0) value = value.substring(0, fragmentIndex);

        String bucket = minioService.getDefaultBucket();
        String marker = "/" + bucket + "/";
        int markerIndex = value.indexOf(marker);
        String objectName;
        if (markerIndex >= 0) {
            objectName = value.substring(markerIndex + marker.length());
        } else if (value.startsWith(bucket + "/")) {
            objectName = value.substring(bucket.length() + 1);
        } else {
            objectName = value;
        }
        try {
            objectName = URLDecoder.decode(objectName, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // Keep the original value if a historical URL has invalid percent encoding.
        }
        for (String folder : MANAGED_FOLDERS) {
            if (objectName.startsWith(folder + "/")) return objectName;
        }
        return null;
    }

    public record CleanupResult(
            int scannedCount,
            int referencedCount,
            int skippedRecentCount,
            int deletedCount,
            int failedCount,
            long deletedBytes,
            int graceMinutes) {
    }
}
