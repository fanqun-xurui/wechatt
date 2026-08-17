package com.example.wechat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.*;
import com.example.wechat.mapper.*;
import com.example.wechat.service.DrivingSchoolService;
import com.example.wechat.service.MapCoverService;
import com.example.wechat.service.MinioService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DrivingSchoolServiceImpl extends ServiceImpl<DrivingSchoolMapper, DrivingSchool> implements DrivingSchoolService {

    private static final Set<String> VALID_LICENSES = Set.of(
            "A1","A2","A3","B1","B2","C1","C2","C3","C4","C5","C6","D","E","F","M","N","P"
    );
    private static final List<String> TAICANG_TOWNS = List.of(
            "娄东街道","陆渡街道","城厢镇","沙溪镇","浏河镇","浮桥镇","璜泾镇","双凤镇"
    );
    @Autowired private DrivingSchoolMapper drivingSchoolMapper;
    @Autowired private LicenseTypeMapper licenseTypeMapper;
    @Autowired private SchoolLicenseMapper schoolLicenseMapper;
    @Autowired private SchoolImageMapper schoolImageMapper;
    @Autowired private MinioService minioService;
    @Autowired private MapCoverService mapCoverService;

    @Value("${tencent.map-key}")
    private String tencentMapKey;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    // ================================================================
    // Admin paginated list
    // ================================================================
    @Override
    public Page<DrivingSchool> getDrivingSchoolPage(int current, int size, String name, String town, String source, Integer status) {
        Page<DrivingSchool> page = new Page<>(current, size);
        LambdaQueryWrapper<DrivingSchool> qw = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) qw.like(DrivingSchool::getName, name);
        if (town != null && !town.isEmpty()) qw.eq(DrivingSchool::getTown, town);
        if (source != null && !source.isEmpty()) qw.eq(DrivingSchool::getSource, source);
        if (status != null) qw.eq(DrivingSchool::getStatus, status);
        qw.orderByDesc(DrivingSchool::getCreatedAt);
        return this.page(page, qw);
    }

    // ================================================================
    // Public APIs
    // ================================================================
    @Override
    public List<Map<String, Object>> listPublicSchools(String town, String licenseType) {
        LambdaQueryWrapper<DrivingSchool> qw = new LambdaQueryWrapper<>();
        qw.eq(DrivingSchool::getStatus, 1);
        if (town != null && !town.isEmpty()) qw.eq(DrivingSchool::getTown, town);
        if (licenseType != null && !licenseType.isEmpty()) {
            // Filter schools having this license type
            List<String> schoolIds = getSchoolIdsByLicenseType(licenseType);
            if (schoolIds.isEmpty()) return List.of();
            qw.in(DrivingSchool::getId, schoolIds);
        }
        qw.orderByDesc(DrivingSchool::getRating);

        List<DrivingSchool> schools = this.list(qw);
        return schools.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("cover", buildCover(s));
            m.put("types", getLicenseNames(s.getId()));
            m.put("address", formatAddr(s));
            m.put("rating", s.getRating() != null ? s.getRating().setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0);
            m.put("phone", s.getPhone());
            m.put("town", s.getTown() != null ? s.getTown() : "");
            m.put("district", s.getDistrict() != null ? s.getDistrict() : "");
            m.put("lat", s.getLatitude());
            m.put("lng", s.getLongitude());
            return m;
        }).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> getPublicDetail(String schoolId) {
        DrivingSchool s = this.getById(schoolId);
        if (s == null) return null;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId()); m.put("name", s.getName());
        m.put("district", s.getDistrict()); m.put("town", s.getTown());
        m.put("addressDetail", s.getAddressDetail());
        m.put("address", formatAddr(s));
        m.put("longitude", s.getLongitude()); m.put("latitude", s.getLatitude());
        m.put("cover", buildCover(s));
        m.put("rating", s.getRating() != null ? s.getRating().setScale(1, RoundingMode.HALF_UP).doubleValue() : 0.0);
        m.put("phone", s.getPhone()); m.put("description", s.getDescription());
        m.put("licenseTypes", getLicenseNames(s.getId()));
        m.put("poiId", s.getPoiId()); m.put("source", s.getSource());

        // Images
        LambdaQueryWrapper<SchoolImage> iqw = new LambdaQueryWrapper<>();
        iqw.eq(SchoolImage::getSchoolId, schoolId).orderByAsc(SchoolImage::getSortOrder);
        List<SchoolImage> images = schoolImageMapper.selectList(iqw);
        m.put("images", images.stream().map(img -> {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", img.getId()); im.put("url", img.getImageUrl());
            im.put("isCover", img.getIsCover() == 1); im.put("sortOrder", img.getSortOrder());
            return im;
        }).collect(Collectors.toList()));

        return m;
    }

    @Override
    public Map<String, Object> getFilters() {
        List<LicenseType> lts = licenseTypeMapper.selectList(
                new LambdaQueryWrapper<LicenseType>().orderByAsc(LicenseType::getSortOrder));
        List<String> licenseNames = lts.stream().map(LicenseType::getTypeName).collect(Collectors.toList());
        return Map.of("towns", TAICANG_TOWNS, "license_types", licenseNames);
    }

    // ================================================================
    // Admin CRUD
    // ================================================================
    @Override
    @Transactional
    public Map<String, Object> saveSchool(Map<String, Object> payload) {
        String name = str(payload.get("name"), 100);
        if (name.isEmpty()) return Map.of("success", false, "message", "驾校名称不能为空");

        boolean isUpdate = payload.containsKey("id") && payload.get("id") != null && !payload.get("id").toString().isBlank();
        DrivingSchool school;
        if (isUpdate) {
            school = this.getById(payload.get("id").toString());
            if (school == null) return Map.of("success", false, "message", "驾校不存在");
        } else {
            // 去重：100米内同名驾校视为同一家
            school = null;
            BigDecimal newLng = bd(payload.get("longitude"));
            BigDecimal newLat = bd(payload.get("latitude"));
            if (newLng != null && newLat != null) {
                List<DrivingSchool> all = this.list();
                for (DrivingSchool s : all) {
                    if (s.getLongitude() != null && s.getLatitude() != null) {
                        double d = haversineM(newLat.doubleValue(), newLng.doubleValue(),
                                s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
                        if (d < 100) {
                            school = s;
                            isUpdate = true;
                            break;
                        }
                    }
                }
            }
            if (school == null) {
                school = new DrivingSchool();
            }
        }

        school.setName(name);
        school.setProvince("江苏省");
        school.setCity("苏州市");
        school.setDistrict("太仓市");
        if (payload.containsKey("town")) school.setTown(str(payload.get("town"), 30));
        if (payload.containsKey("addressDetail")) school.setAddressDetail(str(payload.get("addressDetail"), 200));
        if (payload.containsKey("longitude")) school.setLongitude(bd(payload.get("longitude")));
        if (payload.containsKey("latitude")) school.setLatitude(bd(payload.get("latitude")));
        if (payload.containsKey("coverImage")) school.setCoverImage(str(payload.get("coverImage"), 500));
        if (payload.containsKey("rating")) school.setRating(bd(payload.get("rating"), BigDecimal.valueOf(4.5)));
        if (payload.containsKey("phone")) school.setPhone(str(payload.get("phone"), 32));
        if (payload.containsKey("description")) school.setDescription(str(payload.get("description"), 5000));
        if (payload.containsKey("status")) school.setStatus(intv(payload.get("status"), 1));
        if (payload.containsKey("source")) school.setSource(str(payload.get("source"), 20));
        if (payload.containsKey("poiId")) school.setPoiId(str(payload.get("poiId"), 50));

        List<String> storedImages = null;
        try {
            if (payload.containsKey("imageUrls")) {
                Object rawImages = payload.get("imageUrls");
                if (rawImages instanceof Iterable<?> images) {
                    storedImages = mapCoverService.ensureStoredImages(images, "驾校");
                } else {
                    storedImages = new ArrayList<>();
                }
                if (storedImages.isEmpty()) {
                    try {
                        storedImages = List.of(mapCoverService.createStoredMapCover(
                                school.getLatitude(),
                                school.getLongitude(),
                                "驾校"
                        ));
                        school.setCoverImage(storedImages.get(0));
                    } catch (Exception mapEx) {
                        // 地图静态图上传失败不阻塞保存，展示时由 buildCover 动态生成
                        // 注意：用 "" 而非 null，因为 MyBatis-Plus 默认跳过 null 字段更新
                        log.warn("驾校地图封面保存到 MinIO 失败，将在展示时动态生成: {}", school.getName(), mapEx);
                        school.setCoverImage("");
                    }
                } else {
                    school.setCoverImage(storedImages.get(0));
                }
            } else if (school.getCoverImage() == null || school.getCoverImage().isBlank()) {
                try {
                    String mapCover = mapCoverService.createStoredMapCover(
                            school.getLatitude(),
                            school.getLongitude(),
                            "驾校"
                    );
                    school.setCoverImage(mapCover);
                    storedImages = List.of(mapCover);
                } catch (Exception mapEx) {
                    // 地图静态图上传失败不阻塞保存，展示时由 buildCover 动态生成
                    // 注意：用 "" 而非 null，因为 MyBatis-Plus 默认跳过 null 字段更新
                    log.warn("驾校地图封面保存到 MinIO 失败，将在展示时动态生成: {}", school.getName(), mapEx);
                    school.setCoverImage("");
                }
            } else if (!minioService.isManagedFileUrl(school.getCoverImage())
                    && school.getCoverImage().startsWith("http")) {
                storedImages = mapCoverService.ensureStoredImages(List.of(school.getCoverImage()), "驾校");
                school.setCoverImage(storedImages.get(0));
            }
        } catch (Exception e) {
            return Map.of("success", false, "message", "封面图片保存到 MinIO 失败，请稍后重试");
        }

        if (isUpdate) {
            this.updateById(school);
        } else {
            this.save(school);
        }

        // Sync license types
        if (payload.containsKey("licenseTypes")) {
            syncLicenses(school.getId(), normalizeLicenseTypes(payload.get("licenseTypes")));
        }

        // Sync the complete ordered image list. The first item is also the cover.
        if (storedImages != null) {
            syncImages(school.getId(), storedImages);
        }

        return Map.of("success", true, "id", school.getId(), "message", isUpdate ? "更新成功" : "创建成功");
    }

    @Override
    public void updateStatus(String id, Integer status) {
        DrivingSchool s = this.getById(id);
        if (s != null) {
            s.setStatus(Math.max(0, Math.min(1, status != null ? status : 1)));
            this.updateById(s);
        }
    }

    // ================================================================
    // Tencent Map
    // ================================================================
    @Override
    public List<Map<String, Object>> searchTencent(String keyword) {
        if (keyword == null || keyword.isBlank()) keyword = "驾校";
        List<Map<String, Object>> results = new ArrayList<>();
        for (String kw : new String[]{keyword, "驾驶员培训", "驾驶培训"}) {
            try {
                String url = "https://apis.map.qq.com/ws/place/v1/search?keyword=" + kw +
                        "&boundary=region(太仓市,0)&page_size=10&key=" + tencentMapKey;
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url))
                        .header("User-Agent", "Mozilla/5.0").header("Referer", "http://127.0.0.1/")
                        .timeout(Duration.ofSeconds(15)).GET().build();
                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                com.fasterxml.jackson.databind.JsonNode root = om.readTree(resp.body());
                if (root.get("status").asInt() != 0) continue;
                for (com.fasterxml.jackson.databind.JsonNode item : root.get("data")) {
                    String title = item.has("title") ? item.get("title").asText().trim() : "";
                    if (title.isEmpty() || (!title.contains("驾校") && !title.contains("驾驶员培训") && !title.contains("驾驶培训")))
                        continue;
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

    @Override
    @Transactional
    public Map<String, Object> importFromTencent(String keyword, Collection<?> licenseTypes) {
        List<Map<String, Object>> results = searchTencent(keyword);
        if (results.isEmpty()) return Map.of("success", false, "message", "未搜索到任何驾校信息");

        List<String> selectedLicenseTypes = normalizeLicenseTypes(licenseTypes);
        if (selectedLicenseTypes.isEmpty()) {
            // 兼容未传类型的旧版管理端；新版会明确传入用户选择。
            selectedLicenseTypes = List.of("C1", "C2");
        }

        // 加载已有驾校用于去重
        List<DrivingSchool> existing = this.list();

        int count = 0, updated = 0;
        for (Map<String, Object> r : results) {
            Double lng = r.get("longitude") != null ? Double.parseDouble(r.get("longitude").toString()) : null;
            Double lat = r.get("latitude") != null ? Double.parseDouble(r.get("latitude").toString()) : null;

            // 去重：100米内视为同一家
            String existingId = null;
            if (lng != null && lat != null) {
                for (DrivingSchool s : existing) {
                    if (s.getLongitude() != null && s.getLatitude() != null) {
                        double d = haversineM(lat, lng,
                                s.getLatitude().doubleValue(), s.getLongitude().doubleValue());
                        if (d < 100) {  // 100米阈值
                            existingId = s.getId();
                            break;
                        }
                    }
                }
            }

            Map<String, Object> payload = new java.util.LinkedHashMap<>();
            payload.put("name", r.getOrDefault("name", ""));
            payload.put("addressDetail", r.getOrDefault("address", ""));
            payload.put("longitude", r.getOrDefault("longitude", ""));
            payload.put("latitude", r.getOrDefault("latitude", ""));
            payload.put("phone", r.getOrDefault("phone", ""));
            payload.put("description", "腾讯地图导入：" + r.getOrDefault("address", ""));
            payload.put("source", "tencent_map");
            payload.put("poiId", r.getOrDefault("poiId", ""));
            payload.put("licenseTypes", selectedLicenseTypes);

            if (existingId != null) {
                payload.put("id", existingId);  // 更新已有记录
                updated++;
            }
            saveSchool(payload);
            count++;
        }
        String msg = "成功导入 " + count + " 条驾校记录";
        if (updated > 0) msg += "（其中 " + updated + " 条为更新已有记录）";
        return Map.of("success", true, "message", msg, "count", count, "updated", updated);
    }

    // ================================================================
    // Image upload
    // ================================================================
    @Override
    @Transactional
    public List<String> uploadImages(String schoolId, List<MultipartFile> files) {
        List<String> urls = new ArrayList<>();
        int order = 0;
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) continue;
            try {
                String fileUrl = minioService.uploadFile(file, null, "驾校");
                SchoolImage img = new SchoolImage();
                img.setSchoolId(schoolId);
                img.setImageUrl(fileUrl);
                img.setIsCover(0);
                img.setSortOrder(order++);
                schoolImageMapper.insert(img);
                urls.add(fileUrl);
            } catch (Exception ignored) {}
        }
        return urls;
    }

    // ================================================================
    // Private helpers
    // ================================================================
    void syncLicenses(String schoolId, List<String> names) {
        // Delete existing
        LambdaQueryWrapper<SchoolLicense> dqw = new LambdaQueryWrapper<>();
        dqw.eq(SchoolLicense::getSchoolId, schoolId);
        schoolLicenseMapper.delete(dqw);

        if (names == null || names.isEmpty()) return;
        for (String n : names) {
            // Ensure license type exists
            LambdaQueryWrapper<LicenseType> lqw = new LambdaQueryWrapper<>();
            lqw.eq(LicenseType::getTypeName, n);
            LicenseType lt = licenseTypeMapper.selectOne(lqw);
            if (lt == null) {
                lt = new LicenseType();
                lt.setTypeName(n);
                lt.setSortOrder(0);
                licenseTypeMapper.insert(lt);
            }
            SchoolLicense sl = new SchoolLicense();
            sl.setSchoolId(schoolId);
            sl.setLicenseTypeId(lt.getId());
            try { schoolLicenseMapper.insert(sl); } catch (Exception ignored) {}
        }
    }

    private List<String> normalizeLicenseTypes(Object rawTypes) {
        if (!(rawTypes instanceof Iterable<?> values)) return new ArrayList<>();
        Set<String> normalized = new LinkedHashSet<>();
        for (Object value : values) {
            if (value == null) continue;
            String type = value.toString().trim().toUpperCase(Locale.ROOT);
            if (VALID_LICENSES.contains(type)) normalized.add(type);
        }
        return new ArrayList<>(normalized);
    }

    private void syncImages(String schoolId, Object rawImages) {
        LambdaQueryWrapper<SchoolImage> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(SchoolImage::getSchoolId, schoolId);
        schoolImageMapper.delete(deleteWrapper);

        if (!(rawImages instanceof Collection<?> images)) return;

        Set<String> uniqueUrls = new LinkedHashSet<>();
        for (Object image : images) {
            if (image == null) continue;
            String url = image.toString().trim();
            if (!url.isEmpty()) uniqueUrls.add(url);
        }

        int order = 0;
        for (String url : uniqueUrls) {
            SchoolImage image = new SchoolImage();
            image.setSchoolId(schoolId);
            image.setImageUrl(url);
            image.setIsCover(order == 0 ? 1 : 0);
            image.setSortOrder(order++);
            schoolImageMapper.insert(image);
        }
    }

    private List<String> getLicenseNames(String schoolId) {
        LambdaQueryWrapper<SchoolLicense> qw = new LambdaQueryWrapper<>();
        qw.eq(SchoolLicense::getSchoolId, schoolId);
        return schoolLicenseMapper.selectList(qw).stream()
                .map(sl -> {
                    LicenseType lt = licenseTypeMapper.selectById(sl.getLicenseTypeId());
                    return lt != null ? lt.getTypeName() : "";
                }).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    private List<String> getSchoolIdsByLicenseType(String typeName) {
        LambdaQueryWrapper<LicenseType> lqw = new LambdaQueryWrapper<>();
        lqw.eq(LicenseType::getTypeName, typeName);
        LicenseType lt = licenseTypeMapper.selectOne(lqw);
        if (lt == null) return List.of();
        LambdaQueryWrapper<SchoolLicense> slqw = new LambdaQueryWrapper<>();
        slqw.eq(SchoolLicense::getLicenseTypeId, lt.getId());
        return schoolLicenseMapper.selectList(slqw).stream()
                .map(SchoolLicense::getSchoolId).collect(Collectors.toList());
    }

    private String buildCover(DrivingSchool s) {
        String cover = s.getCoverImage();
        if (cover != null && !cover.isBlank() && !cover.contains("picsum") && !cover.contains("placeholder")
                && (cover.startsWith("http") || cover.startsWith("/"))) return cover;
        return mapCoverService.buildStaticMapUrl(s.getLatitude(), s.getLongitude());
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

    private String formatAddr(DrivingSchool s) {
        String d = s.getDistrict() != null ? s.getDistrict() : "";
        String t = s.getTown() != null ? s.getTown() : "";
        String a = s.getAddressDetail() != null ? s.getAddressDetail() : "";
        StringBuilder sb = new StringBuilder();
        if (!d.isEmpty()) sb.append(d);
        if (!t.isEmpty() && !t.equals(d)) { if (!sb.isEmpty()) sb.append(" "); sb.append(t); }
        if (!a.isEmpty()) { if (!sb.isEmpty()) sb.append(" "); sb.append(a); }
        return sb.toString().trim();
    }

    private String str(Object v, int max) {
        if (v == null) return "";
        String s = v.toString().trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    private BigDecimal bd(Object v) { return bd(v, null); }
    private BigDecimal bd(Object v, BigDecimal def) {
        if (v == null) return def;
        try { return new BigDecimal(v.toString().trim()); }
        catch (Exception e) { return def; }
    }

    private int intv(Object v, int def) {
        if (v == null) return def;
        try { return Integer.parseInt(v.toString().trim()); }
        catch (Exception e) { return def; }
    }
}
