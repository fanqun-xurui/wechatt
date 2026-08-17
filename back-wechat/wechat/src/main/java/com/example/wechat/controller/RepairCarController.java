package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.RepairCar;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.MapCoverService;
import com.example.wechat.service.MinioService;
import com.example.wechat.service.RepairCarService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/v1")
public class RepairCarController {

    private static final List<String> TAICANG_TOWNS = List.of(
            "娄东街道","陆渡街道","城厢镇","沙溪镇","浏河镇","浮桥镇","璜泾镇","双凤镇"
    );

    @Autowired
    private RepairCarService repairCarService;

    @Autowired
    private MinioService minioService;

    @Autowired
    private MapCoverService mapCoverService;

    @Value("${tencent.map-key}")
    private String tencentMapKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper om = new ObjectMapper();

    // ─── Public APIs ──────────────────────

    @GetMapping("/public/repairCar/list")
    public ResponseEntity<?> listFont(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String town) {
        LambdaQueryWrapper<RepairCar> qw = new LambdaQueryWrapper<>();
        qw.eq(RepairCar::getStatus, 1);
        if (name != null && !name.isEmpty()) qw.like(RepairCar::getName, name);
        if (town != null && !town.isEmpty()) qw.eq(RepairCar::getTown, town);
        qw.orderByAsc(RepairCar::getSort);
        Page<RepairCar> page = new Page<>(pageNum, pageSize);
        Page<RepairCar> result = repairCarService.page(page, qw);
        result.getRecords().forEach(this::applyDefaultMapCover);
        return Resp.ok(result);
    }

    @GetMapping("/public/repairCar/filters")
    public ResponseEntity<?> publicFilters() {
        return Resp.ok(Map.of("towns", TAICANG_TOWNS));
    }

    @GetMapping("/public/repairCar/detail/{id}")
    public ResponseEntity<?> detail(@PathVariable String id) {
        RepairCar item = repairCarService.getById(id);
        if (item == null) return Resp.fail("修车店不存在");
        applyDefaultMapCover(item);
        return Resp.ok(item);
    }

    // ─── Admin APIs ──────────────────────

    @GetMapping("/repairCar/list")
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String town,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<RepairCar> qw = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) qw.like(RepairCar::getName, name);
        if (town != null && !town.isEmpty()) qw.eq(RepairCar::getTown, town);
        if (source != null && !source.isEmpty()) qw.eq(RepairCar::getSource, source);
        if (status != null) qw.eq(RepairCar::getStatus, status);
        qw.orderByAsc(RepairCar::getSort);
        Page<RepairCar> page = new Page<>(pageNum, pageSize);
        return Resp.ok(repairCarService.page(page, qw));
    }

    @GetMapping("/repairCar/{id}")
    public ResponseEntity<?> adminDetail(@PathVariable String id) {
        RepairCar item = repairCarService.getById(id);
        if (item == null) return Resp.fail("修车店不存在");
        applyDefaultMapCover(item);
        return Resp.ok(item);
    }

    @PostMapping("/repairCar")
    public ResponseEntity<?> save(@RequestBody Map<String, Object> payload) {
        boolean isUpdate = payload.containsKey("id") && payload.get("id") != null && !payload.get("id").toString().isBlank();
        RepairCar item;
        if (isUpdate) {
            item = repairCarService.getById(payload.get("id").toString());
            if (item == null) return Resp.fail("记录不存在");
        } else {
            // 去重：100米内视为同一家
            item = null;
            BigDecimal newLng = payload.get("longitude") != null && !payload.get("longitude").toString().isEmpty()
                    ? new BigDecimal(payload.get("longitude").toString()) : null;
            BigDecimal newLat = payload.get("latitude") != null && !payload.get("latitude").toString().isEmpty()
                    ? new BigDecimal(payload.get("latitude").toString()) : null;
            if (newLng != null && newLat != null) {
                List<RepairCar> all = repairCarService.list();
                for (RepairCar s : all) {
                    if (s.getLongitude() != null && s.getLatitude() != null) {
                        double d = haversineM(newLat.doubleValue(), newLng.doubleValue(),
                                s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
                        if (d < 100) { item = s; isUpdate = true; break; }
                    }
                }
            }
            if (item == null) {
                item = new RepairCar();
                item.setStatus(1);
                item.setSort((int) (repairCarService.count() + 1));
            }
        }
        fillEntity(item, payload);
        try {
            ensureStoredMapCover(item);
        } catch (Exception e) {
            log.warn("修车店默认封面保存失败: {}", item.getName(), e);
            return Resp.fail("封面图片保存到 MinIO 失败，请稍后重试");
        }
        if (isUpdate) item.setUpdatedAt(LocalDateTime.now());
        repairCarService.saveOrUpdate(item);
        return Resp.ok(Map.of("success", true, "message", isUpdate ? "更新成功" : "创建成功"));
    }

    @PutMapping("/repairCar/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String id, @RequestBody Map<String, Integer> body) {
        RepairCar item = repairCarService.getById(id);
        if (item != null) {
            item.setStatus(Math.max(0, Math.min(1, body.getOrDefault("status", 1))));
            repairCarService.updateById(item);
        }
        return Resp.ok("操作成功");
    }

    @DeleteMapping("/repairCar/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        RepairCar item = repairCarService.getById(id);
        if (item != null) minioService.deleteObject(item.getCoverImage());
        repairCarService.removeById(id);
        return Resp.ok("删除成功");
    }

    @PostMapping("/repairCar/move")
    public ResponseEntity<?> move(@RequestParam String id, @RequestParam String type) {
        repairCarService.move(id, type);
        return Resp.ok("操作成功");
    }

    // ─── Tencent Map ──────────────────────

    @PostMapping("/repairCar/tencent/search")
    public ResponseEntity<?> tencentSearch(@RequestBody Map<String, String> body) {
        String keyword = body.getOrDefault("keyword", "修车");
        List<Map<String, Object>> results = searchTencentMaps(keyword);
        return Resp.ok(Map.of("success", true, "results", results));
    }

    @PostMapping("/repairCar/tencent/import")
    public ResponseEntity<?> tencentImport(@RequestBody Map<String, String> body) {
        String keyword = body.getOrDefault("keyword", "修车");
        List<Map<String, Object>> results = searchTencentMaps(keyword);
        if (results.isEmpty()) return Resp.fail("未搜索到任何结果");

        // 加载已有记录用于去重
        List<RepairCar> existing = repairCarService.list();

        int count = 0, updated = 0;
        for (Map<String, Object> r : results) {
            Double lng = r.get("longitude") != null ? (Double) r.get("longitude") : null;
            Double lat = r.get("latitude") != null ? (Double) r.get("latitude") : null;

            // 去重：100米内视为同一家
            RepairCar matched = null;
            if (lng != null && lat != null) {
                for (RepairCar s : existing) {
                    if (s.getLongitude() != null && s.getLatitude() != null) {
                        double d = haversineM(lat, lng,
                                s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
                        if (d < 100) { matched = s; break; }
                    }
                }
            }

            RepairCar item;
            if (matched != null) {
                item = matched;  // 更新已有记录
                updated++;
            } else {
                item = new RepairCar();
                item.setStatus(1);
                item.setSort((int) (repairCarService.count() + 1 + count));
            }

            item.setName((String) r.getOrDefault("name", ""));
            item.setAddress((String) r.getOrDefault("address", ""));
            item.setSource("tencent_map");
            item.setPoiId((String) r.getOrDefault("poiId", ""));
            if (r.get("phone") != null) item.setIphone(r.get("phone").toString());
            if (r.get("longitude") != null) item.setLongitude(BigDecimal.valueOf((Double) r.get("longitude")));
            if (r.get("latitude") != null) item.setLatitude(BigDecimal.valueOf((Double) r.get("latitude")));
            item.setDescription("腾讯地图导入：" + r.getOrDefault("address", ""));
            // Detect town: 1) from address  2) reverse geocode  3) empty fallback
            String addr = (String) r.get("address");
            String town = detectTownFromAddress(addr);
            if (town.isEmpty() && r.get("longitude") != null && r.get("latitude") != null) {
                town = reverseGeocodeTown((Double) r.get("longitude"), (Double) r.get("latitude"));
            }
            item.setTown(town);
            // 获取腾讯地图POI照片 → 上传到MinIO
            try {
                String poiId = item.getPoiId();
                if (poiId != null && !poiId.isEmpty()) {
                    List<String> photos = fetchPoiPhotos(poiId);
                    if (!photos.isEmpty()) {
                        String coverUrl = minioService.uploadFileFromUrl(photos.get(0), null, "修车店");
                        item.setCoverImage(coverUrl);
                        item.setImages(om.writeValueAsString(List.of(coverUrl)));
                    }
                }
            } catch (Exception photoEx) {
                log.warn("腾讯修车店图片导入失败，改用地图封面: {}", item.getPoiId(), photoEx);
            }

            try {
                ensureStoredMapCover(item);
            } catch (Exception e) {
                log.warn("修车店地图封面保存失败: {}", item.getName(), e);
                continue;
            }
            repairCarService.saveOrUpdate(item);
            if (matched == null) existing.add(item);
            count++;
        }
        String msg = "成功导入 " + count + " 条记录";
        if (updated > 0) msg += "（其中 " + updated + " 条为更新已有记录）";
        return Resp.ok(Map.of("success", true, "message", msg, "count", count, "updated", updated));
    }

    /** 获取腾讯地图POI详情中的照片列表 */
    private List<String> fetchPoiPhotos(String poiId) {
        List<String> photos = new ArrayList<>();
        try {
            String url = "https://apis.map.qq.com/ws/place/v1/detail?id=" + poiId + "&key=" + tencentMapKey;
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0").header("Referer", "http://127.0.0.1/")
                    .timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            JsonNode root = om.readTree(resp.body());
            if (root.get("status").asInt() != 0) return photos;

            JsonNode poi = root.get("data");
            // 从多个位置提取照片
            JsonNode photosNode = poi.get("photos");
            if (photosNode != null && photosNode.isArray()) {
                for (JsonNode p : photosNode) {
                    String u = p.has("url") ? p.get("url").asText() : "";
                    if (!u.isEmpty()) {
                        if (!u.startsWith("http")) u = "https://" + u;
                        photos.add(u);
                    }
                }
            }
            JsonNode richPhotos = poi.get("rich_info").get("photos");
            if (richPhotos != null && richPhotos.isArray()) {
                for (JsonNode p : richPhotos) {
                    String u = p.has("url") ? p.get("url").asText() : "";
                    if (!u.isEmpty()) {
                        if (!u.startsWith("http")) u = "https://" + u;
                        photos.add(u);
                    }
                }
            }
        } catch (Exception ignored) {}
        return photos;
    }

    /** Haversine 公式计算两点间距离（米） */
    private double haversineM(double lat1, double lng1, double lat2, double lng2) {
        double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // ─── Reverse Geocoding ────────────────

    /**
     * 逆地址解析：根据经纬度获取镇/街道名称
     */
    private String reverseGeocodeTown(double lng, double lat) {
        try {
            String url = "https://apis.map.qq.com/ws/geocoder/v1/?location=" + lat + "," + lng
                    + "&key=" + tencentMapKey + "&get_poi=0";
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0").header("Referer", "http://127.0.0.1/")
                    .timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            JsonNode root = om.readTree(resp.body());
            if (root.get("status").asInt() != 0) return "";

            JsonNode comp = root.get("result").get("address_component");
            // 尝试从 street 字段获取街道名
            String street = comp.get("street").asText("");
            if (!street.isEmpty()) {
                for (String t : TAICANG_TOWNS) {
                    if (street.contains(t)) return t;
                }
            }
            // 尝试从 address_reference.town 获取
            JsonNode ref = root.get("result").get("address_reference");
            String townTitle = ref.get("town").get("title").asText("");
            if (!townTitle.isEmpty()) {
                for (String t : TAICANG_TOWNS) {
                    if (townTitle.contains(t) || t.contains(townTitle)) return t;
                }
            }
            // 从完整地址中再尝试匹配
            String fullAddr = root.get("result").get("address").asText("");
            if (!fullAddr.isEmpty()) {
                for (String t : TAICANG_TOWNS) {
                    if (fullAddr.contains(t)) return t;
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    private String detectTownFromAddress(String address) {
        if (address == null || address.isEmpty()) return "";
        for (String t : TAICANG_TOWNS) {
            if (address.contains(t)) return t;
        }
        return "";
    }

    // ─── Helpers ──────────────────────────

    private void applyDefaultMapCover(RepairCar item) {
        item.setCoverImage(mapCoverService.resolveForDisplay(
                item.getCoverImage(),
                item.getImages(),
                item.getLatitude(),
                item.getLongitude()
        ));
    }

    private void ensureStoredMapCover(RepairCar item) throws Exception {
        MapCoverService.CoverData coverData = mapCoverService.ensureStoredCover(
                item.getCoverImage(),
                item.getImages(),
                item.getLatitude(),
                item.getLongitude(),
                "修车店"
        );
        if (coverData.coverImage() != null) {
            item.setCoverImage(coverData.coverImage());
        }
        if (coverData.imagesJson() != null) {
            item.setImages(coverData.imagesJson());
        }
    }

    private void fillEntity(RepairCar item, Map<String, Object> p) {
        if (p.containsKey("name")) item.setName(p.get("name").toString());
        if (p.containsKey("town")) item.setTown(p.get("town") != null ? p.get("town").toString() : null);
        if (p.containsKey("address")) item.setAddress(p.get("address") != null ? p.get("address").toString() : null);
        if (p.containsKey("longitude") && p.get("longitude") != null && !p.get("longitude").toString().isEmpty())
            item.setLongitude(new BigDecimal(p.get("longitude").toString()));
        if (p.containsKey("latitude") && p.get("latitude") != null && !p.get("latitude").toString().isEmpty())
            item.setLatitude(new BigDecimal(p.get("latitude").toString()));
        if (p.containsKey("coverImage")) item.setCoverImage(p.get("coverImage") != null ? p.get("coverImage").toString() : null);
        if (p.containsKey("imageUrls")) {
            try {
                item.setImages(om.writeValueAsString(p.get("imageUrls")));
            } catch (Exception e) {
                item.setImages(null);
            }
        }
        if (p.containsKey("rating") && p.get("rating") != null)
            item.setRating(new BigDecimal(p.get("rating").toString()));
        if (p.containsKey("iphone")) item.setIphone(p.get("iphone") != null ? p.get("iphone").toString() : null);
        if (p.containsKey("description")) item.setDescription(p.get("description") != null ? p.get("description").toString() : null);
        if (p.containsKey("repairScope")) item.setRepairScope(p.get("repairScope") != null ? p.get("repairScope").toString() : null);
        if (p.containsKey("enterpriseCredentials")) item.setEnterpriseCredentials(p.get("enterpriseCredentials") != null ? p.get("enterpriseCredentials").toString() : null);
        if (p.containsKey("source")) item.setSource(p.get("source") != null ? p.get("source").toString() : "manual");
        if (p.containsKey("poiId")) item.setPoiId(p.get("poiId") != null ? p.get("poiId").toString() : null);
        if (p.containsKey("status")) item.setStatus(Integer.parseInt(p.get("status").toString()));
    }

    private List<Map<String, Object>> searchTencentMaps(String keyword) {
        if (keyword == null || keyword.isBlank()) keyword = "修车";
        List<Map<String, Object>> results = new ArrayList<>();
        for (String kw : new String[]{keyword, "汽车维修", "修车店"}) {
            try {
                String url = "https://apis.map.qq.com/ws/place/v1/search?keyword=" + kw +
                        "&boundary=region(太仓市,0)&page_size=10&key=" + tencentMapKey;
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url))
                        .header("User-Agent", "Mozilla/5.0").header("Referer", "http://127.0.0.1/")
                        .timeout(Duration.ofSeconds(15)).GET().build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                JsonNode root = om.readTree(resp.body());
                if (root.get("status").asInt() != 0) continue;
                for (JsonNode item : root.get("data")) {
                    String title = item.has("title") ? item.get("title").asText().trim() : "";
                    if (title.isEmpty()) continue;
                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("poiId", item.has("id") ? item.get("id").asText() : "");
                    r.put("name", title);
                    r.put("address", item.has("address") ? item.get("address").asText() : "");
                    if (item.has("location")) {
                        r.put("longitude", item.get("location").has("lng") ? item.get("location").get("lng").asDouble() : null);
                        r.put("latitude", item.get("location").has("lat") ? item.get("location").get("lat").asDouble() : null);
                    }
                    r.put("phone", item.has("tel") ? item.get("tel").asText() : "");
                    results.add(r);
                }
            } catch (Exception ignored) {}
        }
        return results;
    }
}
