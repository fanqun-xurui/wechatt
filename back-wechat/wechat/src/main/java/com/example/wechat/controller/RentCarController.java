package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.RentCar;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.MapCoverService;
import com.example.wechat.service.MinioService;
import com.example.wechat.service.RentCarService;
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
public class RentCarController {

    private static final List<String> TAICANG_TOWNS = List.of(
            "娄东街道","陆渡街道","城厢镇","沙溪镇","浏河镇","浮桥镇","璜泾镇","双凤镇"
    );

    @Autowired
    private RentCarService rentCarService;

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

    @GetMapping("/public/rentCar/list")
    public ResponseEntity<?> listFont(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String town) {
        LambdaQueryWrapper<RentCar> qw = new LambdaQueryWrapper<>();
        qw.eq(RentCar::getStatus, 1);
        if (name != null && !name.isEmpty()) qw.like(RentCar::getName, name);
        if (town != null && !town.isEmpty()) qw.eq(RentCar::getTown, town);
        qw.orderByAsc(RentCar::getSort);
        Page<RentCar> page = new Page<>(pageNum, pageSize);
        Page<RentCar> result = rentCarService.page(page, qw);
        result.getRecords().forEach(this::applyDefaultMapCover);
        return Resp.ok(result);
    }

    @GetMapping("/public/rentCar/filters")
    public ResponseEntity<?> publicFilters() {
        return Resp.ok(Map.of("towns", TAICANG_TOWNS));
    }

    @GetMapping("/public/rentCar/detail/{id}")
    public ResponseEntity<?> detail(@PathVariable String id) {
        RentCar item = rentCarService.getById(id);
        if (item == null) return Resp.fail("租车公司不存在");
        applyDefaultMapCover(item);
        return Resp.ok(item);
    }

    // ─── Admin APIs ──────────────────────

    @GetMapping("/rentCar/list")
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String town,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<RentCar> qw = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) qw.like(RentCar::getName, name);
        if (town != null && !town.isEmpty()) qw.eq(RentCar::getTown, town);
        if (source != null && !source.isEmpty()) qw.eq(RentCar::getSource, source);
        if (status != null) qw.eq(RentCar::getStatus, status);
        qw.orderByAsc(RentCar::getSort);
        Page<RentCar> page = new Page<>(pageNum, pageSize);
        return Resp.ok(rentCarService.page(page, qw));
    }

    @GetMapping("/rentCar/{id}")
    public ResponseEntity<?> adminDetail(@PathVariable String id) {
        RentCar item = rentCarService.getById(id);
        if (item == null) return Resp.fail("租车公司不存在");
        applyDefaultMapCover(item);
        return Resp.ok(item);
    }

    @PostMapping("/rentCar")
    public ResponseEntity<?> save(@RequestBody Map<String, Object> payload) {
        String newCarType = payload.get("carType") != null ? payload.get("carType").toString() : null;
        BigDecimal newLng = payload.get("longitude") != null && !payload.get("longitude").toString().isEmpty()
                ? new BigDecimal(payload.get("longitude").toString()) : null;
        BigDecimal newLat = payload.get("latitude") != null && !payload.get("latitude").toString().isEmpty()
                ? new BigDecimal(payload.get("latitude").toString()) : null;

        // 记录原始编辑 ID（车型变更时需删除旧记录）
        String originalEditId = null;

        // 1. 带 id → 编辑模式
        if (payload.containsKey("id") && payload.get("id") != null && !payload.get("id").toString().isBlank()) {
            String editId = payload.get("id").toString();
            RentCar item = rentCarService.getById(editId);
            if (item == null) return Resp.fail("记录不存在");
            if (eqCarType(newCarType, item.getCarType())) {
                // 车型没变 → 正常更新
                fillEntity(item, payload);
                try {
                    ensureStoredMapCover(item);
                } catch (Exception e) {
                    log.warn("租车公司默认封面保存失败: {}", item.getName(), e);
                    return Resp.fail("封面图片保存到 MinIO 失败，请稍后重试");
                }
                item.setUpdatedAt(LocalDateTime.now());
                rentCarService.updateById(item);
                return Resp.ok(Map.of("success", true, "message", "更新成功"));
            }
            // 车型变了 → 记下旧记录 ID 供后续清理，然后走新增逻辑
            originalEditId = editId;
            payload.remove("id");
        }

        // 2. 去重：100米内 + 相同车型 → 更新；不同车型 → 新增
        RentCar matchedItem = null;
        if (newLng != null && newLat != null) {
            List<RentCar> all = rentCarService.list();
            for (RentCar s : all) {
                // 跳过即将被替换的旧记录自身
                if (originalEditId != null && originalEditId.equals(s.getId())) continue;
                if (s.getLongitude() != null && s.getLatitude() != null) {
                    double d = haversineM(newLat.doubleValue(), newLng.doubleValue(),
                            s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
                    if (d < 100 && eqCarType(newCarType, s.getCarType())) {
                        matchedItem = s; break;
                    }
                }
            }
        }

        RentCar item;
        boolean isUpdate;
        String mergedRecordToDelete = null;
        if (matchedItem != null) {
            item = matchedItem; isUpdate = true;
            // 车型变更 + 已有同车型记录 → 成功更新后再删除旧记录
            if (originalEditId != null) {
                mergedRecordToDelete = originalEditId;
            }
        } else if (originalEditId != null) {
            // 车型变更 + 没有同车型记录 → 修改旧记录的车型（保留原记录）
            item = rentCarService.getById(originalEditId);
            isUpdate = true;
        } else {
            item = new RentCar();
            item.setStatus(1);
            item.setSort((int) (rentCarService.count() + 1));
            isUpdate = false;
        }

        fillEntity(item, payload);
        try {
            ensureStoredMapCover(item);
        } catch (Exception e) {
            log.warn("租车公司默认封面保存失败: {}", item.getName(), e);
            return Resp.fail("封面图片保存到 MinIO 失败，请稍后重试");
        }
        if (isUpdate) item.setUpdatedAt(LocalDateTime.now());
        rentCarService.saveOrUpdate(item);
        if (mergedRecordToDelete != null) {
            rentCarService.removeById(mergedRecordToDelete);
        }
        return Resp.ok(Map.of("success", true, "message", isUpdate ? "更新成功" : "创建成功"));
    }

    @PutMapping("/rentCar/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String id, @RequestBody Map<String, Integer> body) {
        RentCar item = rentCarService.getById(id);
        if (item != null) {
            item.setStatus(Math.max(0, Math.min(1, body.getOrDefault("status", 1))));
            rentCarService.updateById(item);
        }
        return Resp.ok("操作成功");
    }

    @DeleteMapping("/rentCar/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        RentCar item = rentCarService.getById(id);
        if (item != null) minioService.deleteObject(item.getCoverImage());
        rentCarService.removeById(id);
        return Resp.ok("删除成功");
    }

    @PostMapping("/rentCar/move")
    public ResponseEntity<?> move(@RequestParam String id, @RequestParam String type) {
        rentCarService.move(id, type);
        return Resp.ok("操作成功");
    }

    // ─── Tencent Map ──────────────────────

    @PostMapping("/rentCar/tencent/search")
    public ResponseEntity<?> tencentSearch(@RequestBody Map<String, String> body) {
        String keyword = body.getOrDefault("keyword", "租车");
        List<Map<String, Object>> results = searchTencentMaps(keyword);
        return Resp.ok(Map.of("success", true, "results", results));
    }

    @PostMapping("/rentCar/tencent/import")
    public ResponseEntity<?> tencentImport(@RequestBody Map<String, String> body) {
        String keyword = body.getOrDefault("keyword", "租车");
        List<Map<String, Object>> results = searchTencentMaps(keyword);
        if (results.isEmpty()) return Resp.fail("未搜索到任何结果");

        // 加载已有记录用于去重
        List<RentCar> existing = rentCarService.list();

        int count = 0, skipped = 0, updated = 0;
        for (Map<String, Object> r : results) {
            String name = (String) r.getOrDefault("name", "");
            String addr = (String) r.get("address");
            // 过滤：排除专业用车和电动车
            String combined = (name + addr).toLowerCase();
            if (combined.contains("专业用车") || combined.contains("电动车") || combined.contains("专用车")
                || combined.contains("环卫车") || combined.contains("工程车") || combined.contains("救护车")) {
                skipped++; continue;
            }

            Double lng = r.get("longitude") != null ? (Double) r.get("longitude") : null;
            Double lat = r.get("latitude") != null ? (Double) r.get("latitude") : null;

            // 去重：100米内 + 相同车型视为同一家
            RentCar matched = null;
            String detectedType = detectCarType(name, addr);
            if (lng != null && lat != null) {
                for (RentCar s : existing) {
                    if (s.getLongitude() != null && s.getLatitude() != null) {
                        double d = haversineM(lat, lng,
                                s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
                        // 同一位置 + 同一车型 → 更新；同一位置 + 不同车型 → 新增
                        if (d < 100 && eqCarType(detectedType, s.getCarType())) {
                            matched = s; break;
                        }
                    }
                }
            }

            RentCar item;
            if (matched != null) {
                item = matched;  // 更新已有记录
                updated++;
            } else {
                item = new RentCar();
                item.setStatus(1);
                item.setSort((int) (rentCarService.count() + 1 + count));
            }

            item.setName(name);
            item.setAddress(addr);
            item.setSource("tencent_map");
            item.setPoiId((String) r.getOrDefault("poiId", ""));
            if (r.get("phone") != null) item.setIphone(r.get("phone").toString());
            if (r.get("longitude") != null) item.setLongitude(BigDecimal.valueOf((Double) r.get("longitude")));
            if (r.get("latitude") != null) item.setLatitude(BigDecimal.valueOf((Double) r.get("latitude")));
            item.setDescription("腾讯地图导入：" + r.getOrDefault("address", ""));
            // 自动分类：大巴/巴士 → 巴士，其余 → 汽车
            item.setCarType(detectedType);
            // Detect town: 1) from address  2) reverse geocode  3) empty fallback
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
                        String coverUrl = minioService.uploadFileFromUrl(photos.get(0), null, "租车店");
                        item.setCoverImage(coverUrl);
                        item.setImages(om.writeValueAsString(List.of(coverUrl)));
                    }
                }
            } catch (Exception photoEx) {
                log.warn("腾讯租车图片导入失败，改用地图封面: {}", item.getPoiId(), photoEx);
            }

            try {
                ensureStoredMapCover(item);
            } catch (Exception e) {
                log.warn("租车公司地图封面保存失败: {}", item.getName(), e);
                continue;
            }
            rentCarService.saveOrUpdate(item);
            if (matched == null) existing.add(item);
            count++;
        }
        String msg = "成功导入 " + count + " 条记录";
        if (updated > 0) msg += "（其中 " + updated + " 条为更新已有记录）";
        if (skipped > 0) msg += "，跳过 " + skipped + " 条非汽车/大巴";
        return Resp.ok(Map.of("success", true, "message", msg, "count", count, "updated", updated));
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

    /** 根据名称和地址自动判断是汽车还是巴士 */
    private String detectCarType(String name, String address) {
        String combined = (name + " " + (address != null ? address : "")).toLowerCase();
        if (combined.contains("大巴") || combined.contains("巴士") || combined.contains("客运")
            || combined.contains("客车") || combined.contains("公交") || combined.contains("班车")) {
            return "巴士";
        }
        return "汽车";
    }

    /** 比较车型是否相同（null 视为汽车，兼容旧数据） */
    private boolean eqCarType(String a, String b) {
        String ta = (a == null || a.isEmpty()) ? "汽车" : a;
        String tb = (b == null || b.isEmpty()) ? "汽车" : b;
        return ta.equals(tb);
    }

    // ─── Helpers ──────────────────────────

    private void applyDefaultMapCover(RentCar item) {
        item.setCoverImage(mapCoverService.resolveForDisplay(
                item.getCoverImage(),
                item.getImages(),
                item.getLatitude(),
                item.getLongitude()
        ));
    }

    private void ensureStoredMapCover(RentCar item) throws Exception {
        MapCoverService.CoverData coverData = mapCoverService.ensureStoredCover(
                item.getCoverImage(),
                item.getImages(),
                item.getLatitude(),
                item.getLongitude(),
                "租车店"
        );
        if (coverData.coverImage() != null) {
            item.setCoverImage(coverData.coverImage());
        }
        if (coverData.imagesJson() != null) {
            item.setImages(coverData.imagesJson());
        }
    }

    private void fillEntity(RentCar item, Map<String, Object> p) {
        if (p.containsKey("name")) item.setName(p.get("name").toString());
        if (p.containsKey("town")) item.setTown(p.get("town") != null ? p.get("town").toString() : null);
        if (p.containsKey("address")) item.setAddress(p.get("address") != null ? p.get("address").toString() : null);
        if (p.containsKey("carType")) item.setCarType(p.get("carType") != null ? p.get("carType").toString() : null);
        if (p.containsKey("priceInfo")) item.setPriceInfo(p.get("priceInfo") != null ? p.get("priceInfo").toString() : null);
        if (p.containsKey("scope")) item.setScope(p.get("scope") != null ? p.get("scope").toString() : null);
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
        if (p.containsKey("source")) item.setSource(p.get("source") != null ? p.get("source").toString() : "manual");
        if (p.containsKey("poiId")) item.setPoiId(p.get("poiId") != null ? p.get("poiId").toString() : null);
        if (p.containsKey("status")) item.setStatus(Integer.parseInt(p.get("status").toString()));
    }

    private List<Map<String, Object>> searchTencentMaps(String keyword) {
        if (keyword == null || keyword.isBlank()) keyword = "租车";
        List<Map<String, Object>> results = new ArrayList<>();
        for (String kw : new String[]{keyword, "汽车租赁", "租车公司"}) {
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
