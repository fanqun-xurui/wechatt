package com.example.wechat.service;

import com.example.wechat.entity.FoundNotice;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 统一失物招领的封面和多图字段，兼容旧客户端的 photo/images 字段。
 */
@Service
public class FoundNoticeImageService {

    private static final int MAX_IMAGES = 5;

    private final ObjectMapper objectMapper;

    public FoundNoticeImageService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * 保存前调用。imageUrls 非 null 时以数组为准，包括明确传入空数组删除全部图片。
     */
    public void normalizeForSave(FoundNotice notice) {
        List<String> images;
        if (notice.getImageUrls() != null) {
            images = normalize(notice.getImageUrls());
        } else {
            images = parseImages(notice.getImages());
            images = prependLegacyCover(images, notice.getPhoto());
        }
        apply(notice, images);
    }

    /**
     * 查询后调用，把数据库 JSON 文本还原为前端可直接使用的数组。
     */
    public void hydrateForResponse(FoundNotice notice) {
        List<String> images = parseImages(notice.getImages());
        notice.setImageUrls(prependLegacyCover(images, notice.getPhoto()));
    }

    List<String> parseImages(String imagesJson) {
        if (!hasText(imagesJson)) return new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(imagesJson);
            if (!root.isArray()) return new ArrayList<>();
            List<String> values = new ArrayList<>();
            for (JsonNode node : root) {
                if (node.isTextual()) values.add(node.asText());
            }
            return normalize(values);
        } catch (Exception ignored) {
            return new ArrayList<>();
        }
    }

    private void apply(FoundNotice notice, List<String> images) {
        List<String> normalized = normalize(images);
        notice.setPhoto(normalized.isEmpty() ? "" : normalized.get(0));
        notice.setImages(writeImages(normalized));
        notice.setImageUrls(normalized);
    }

    private List<String> normalize(Iterable<String> values) {
        Set<String> unique = new LinkedHashSet<>();
        if (values != null) {
            for (String value : values) {
                if (!hasText(value)) continue;
                unique.add(value.trim());
                if (unique.size() == MAX_IMAGES) break;
            }
        }
        return new ArrayList<>(unique);
    }

    private List<String> prependLegacyCover(List<String> images, String photo) {
        List<String> values = new ArrayList<>();
        if (hasText(photo)) values.add(photo);
        values.addAll(images);
        return normalize(values);
    }

    private String writeImages(List<String> images) {
        try {
            return objectMapper.writeValueAsString(images);
        } catch (Exception e) {
            throw new IllegalStateException("失物招领图片序列化失败", e);
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
