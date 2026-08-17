package com.example.wechat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 统一处理驾校、修车店和租车公司的封面规则。
 */
@Slf4j
@Service
public class MapCoverService {

    private static final BigDecimal TAICANG_LATITUDE = new BigDecimal("31.4500");
    private static final BigDecimal TAICANG_LONGITUDE = new BigDecimal("121.1000");

    private final MinioService minioService;
    private final ObjectMapper objectMapper;

    @Value("${tencent.map-key}")
    private String tencentMapKey;

    public MapCoverService(MinioService minioService, ObjectMapper objectMapper) {
        this.minioService = minioService;
        this.objectMapper = objectMapper;
    }

    /**
     * 仅用于公开查询的显示兜底，不修改数据库也不产生 MinIO 对象。
     */
    public String resolveForDisplay(
            String coverImage,
            String imagesJson,
            BigDecimal latitude,
            BigDecimal longitude) {
        if (hasText(coverImage)) return coverImage.trim();
        List<String> images = parseImages(imagesJson);
        if (!images.isEmpty()) return images.get(0);
        return buildStaticMapUrl(latitude, longitude);
    }

    /**
     * 保存记录前调用：保证封面和图片列表存在，并把远程图片归档到指定 MinIO 文件夹。
     * 当没有任何用户上传图片时，会尝试用腾讯地图静态图兜底；
     * 若兜底图也无法存入 MinIO，不会抛异常，而是返回空 CoverData，
     * 由调用方在展示时通过 resolveForDisplay 动态生成静态地图 URL。
     */
    public CoverData ensureStoredCover(
            String coverImage,
            String imagesJson,
            BigDecimal latitude,
            BigDecimal longitude,
            String folder) throws Exception {
        List<String> sourceImages = parseImages(imagesJson);
        if (hasText(coverImage)) {
            sourceImages.remove(coverImage.trim());
            sourceImages.add(0, coverImage.trim());
        }
        boolean usedMapFallback = false;
        if (sourceImages.isEmpty()) {
            sourceImages.add(buildStaticMapUrl(latitude, longitude));
            usedMapFallback = true;
        }

        Map<String, String> importedUrls = new LinkedHashMap<>();
        Set<String> storedImages = new LinkedHashSet<>();
        for (String sourceUrl : sourceImages) {
            String storedUrl = importedUrls.get(sourceUrl);
            if (storedUrl == null) {
                try {
                    storedUrl = storeIfRemote(sourceUrl, folder);
                } catch (Exception e) {
                    // 单张图片导入失败不中断整个流程，记录日志后跳过
                    log.warn("图片导入 MinIO 失败，已跳过: {}", sourceUrl, e);
                    storedUrl = null;
                }
                importedUrls.put(sourceUrl, storedUrl);
            }
            if (hasText(storedUrl)) storedImages.add(storedUrl);
        }

        if (storedImages.isEmpty()) {
            if (usedMapFallback) {
                // 没有任何图片（包括兜底的地图静态图也无法上传），
                // 返回空数据，展示时由 resolveForDisplay 动态生成静态地图 URL
                return new CoverData(null, "[]");
            }
            throw new IllegalStateException("没有可用的封面图片");
        }

        List<String> orderedImages = new ArrayList<>(storedImages);
        return new CoverData(orderedImages.get(0), objectMapper.writeValueAsString(orderedImages));
    }

    /**
     * 把一组图片按原顺序存入 MinIO；已是本项目 MinIO 地址的图片不会重复上传。
     */
    public List<String> ensureStoredImages(Iterable<?> rawImages, String folder) throws Exception {
        if (rawImages == null) return List.of();
        Set<String> result = new LinkedHashSet<>();
        Map<String, String> importedUrls = new LinkedHashMap<>();
        for (Object rawImage : rawImages) {
            if (rawImage == null) continue;
            String sourceUrl = rawImage.toString().trim();
            if (sourceUrl.isEmpty()) continue;
            String storedUrl = importedUrls.get(sourceUrl);
            if (storedUrl == null) {
                try {
                    storedUrl = storeIfRemote(sourceUrl, folder);
                } catch (Exception e) {
                    // 单张图片导入失败不中断整个流程，记录日志后跳过
                    log.warn("图片导入 MinIO 失败，已跳过: {}", sourceUrl, e);
                    storedUrl = null;
                }
                importedUrls.put(sourceUrl, storedUrl);
            }
            if (hasText(storedUrl)) result.add(storedUrl);
        }
        return new ArrayList<>(result);
    }

    public String createStoredMapCover(
            BigDecimal latitude,
            BigDecimal longitude,
            String folder) throws Exception {
        return minioService.uploadFileFromUrl(
                buildStaticMapUrl(latitude, longitude),
                null,
                folder
        );
    }

    public List<String> parseImages(String imagesJson) {
        if (!hasText(imagesJson)) return new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(imagesJson);
            if (!root.isArray()) return new ArrayList<>();
            Set<String> images = new LinkedHashSet<>();
            for (JsonNode node : root) {
                String url = node.asText("").trim();
                if (!url.isEmpty()) images.add(url);
            }
            return new ArrayList<>(images);
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    public String buildStaticMapUrl(BigDecimal latitude, BigDecimal longitude) {
        BigDecimal lat = latitude != null ? latitude : TAICANG_LATITUDE;
        BigDecimal lng = longitude != null ? longitude : TAICANG_LONGITUDE;
        StringBuilder url = new StringBuilder("https://apis.map.qq.com/ws/staticmap/v2/?center=")
                .append(lat).append(',').append(lng)
                .append("&zoom=").append(latitude != null && longitude != null ? 15 : 12)
                .append("&size=400x300");
        if (latitude != null && longitude != null) {
            url.append("&markers=size:large|color:red|").append(lat).append(',').append(lng);
        }
        return url.append("&key=").append(tencentMapKey).toString();
    }

    private String storeIfRemote(String sourceUrl, String folder) throws Exception {
        if (minioService.isManagedFileUrl(sourceUrl) || sourceUrl.startsWith("/")) {
            return sourceUrl;
        }
        if (sourceUrl.startsWith("http://") || sourceUrl.startsWith("https://")) {
            return minioService.uploadFileFromUrl(sourceUrl, null, folder);
        }
        throw new IllegalArgumentException("图片地址格式无效");
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public record CoverData(String coverImage, String imagesJson) {
    }
}
