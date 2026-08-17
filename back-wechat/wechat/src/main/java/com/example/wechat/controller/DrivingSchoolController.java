package com.example.wechat.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.DrivingSchool;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.DrivingSchoolService;
import com.example.wechat.service.MinioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class DrivingSchoolController {

    @Autowired
    private DrivingSchoolService drivingSchoolService;

    @Autowired
    private MinioService minioService;

    @Value("${tencent.map-key}")
    private String tencentMapKey;

    // ─── Public (no auth) ──────────────────────

    @GetMapping("/public/schools/list")
    public ResponseEntity<?> publicList(
            @RequestParam(required = false) String town,
            @RequestParam(required = false) String licenseType) {
        List<Map<String, Object>> schools = drivingSchoolService.listPublicSchools(town, licenseType);
        return Resp.ok(Map.of("schools", schools));
    }

    @GetMapping("/public/schools/detail/{id}")
    public ResponseEntity<?> publicDetail(@PathVariable String id) {
        Map<String, Object> detail = drivingSchoolService.getPublicDetail(id);
        if (detail == null) return Resp.fail("驾校不存在");
        return Resp.ok(Map.of("success", true, "school", detail));
    }

    @GetMapping("/public/schools/filters")
    public ResponseEntity<?> publicFilters() {
        return Resp.ok(drivingSchoolService.getFilters());
    }

    // ─── Admin (auth required) ─────────────────

    @GetMapping("/schools/list")
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String town,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Integer status) {
        Page<DrivingSchool> result = drivingSchoolService.getDrivingSchoolPage(pageNum, pageSize, name, town, source, status);
        return Resp.ok(result);
    }

    @GetMapping("/schools/{id}")
    public ResponseEntity<?> detail(@PathVariable String id) {
        Map<String, Object> detail = drivingSchoolService.getPublicDetail(id);
        if (detail == null) return Resp.fail("驾校不存在");
        return Resp.ok(detail);
    }

    @PostMapping("/schools")
    public ResponseEntity<?> save(@RequestBody Map<String, Object> payload) {
        Map<String, Object> result = drivingSchoolService.saveSchool(payload);
        return Resp.ok(result);
    }

    @PutMapping("/schools")
    public ResponseEntity<?> update(@RequestBody Map<String, Object> payload) {
        Map<String, Object> result = drivingSchoolService.saveSchool(payload);
        return Resp.ok(result);
    }

    @PutMapping("/schools/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String id, @RequestBody Map<String, Integer> body) {
        drivingSchoolService.updateStatus(id, body.get("status"));
        return Resp.ok("操作成功");
    }

    @DeleteMapping("/schools/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        DrivingSchool item = drivingSchoolService.getById(id);
        if (item != null) minioService.deleteObject(item.getCoverImage());
        drivingSchoolService.removeById(id);
        return Resp.ok("删除成功");
    }

    @PostMapping("/schools/images")
    public ResponseEntity<?> uploadImages(
            @RequestParam String schoolId,
            @RequestParam("images") List<MultipartFile> images) {
        List<String> urls = drivingSchoolService.uploadImages(schoolId, images);
        return Resp.ok(Map.of("success", true, "images", urls, "message", "成功上传 " + urls.size() + " 张图片"));
    }

    @PostMapping("/schools/upload-images")
    public ResponseEntity<?> uploadImagesSimple(
            @RequestParam(value = "files", required = false) List<MultipartFile> files,
            @RequestParam(value = "schoolId", required = false) String schoolId) {
        if (files == null || files.isEmpty()) return Resp.fail("请选择图片");
        try {
            List<String> urls = new ArrayList<>();
            for (MultipartFile file : files) {
                urls.add(minioService.uploadFile(file, null, "驾校"));
            }
            return Resp.ok(Map.of("success", true, "images", urls, "message", "成功上传 " + urls.size() + " 张图片"));
        } catch (Exception e) {
            return Resp.fail("上传失败: " + e.getMessage());
        }
    }

    // ─── Tencent Map ───────────────────────────

    @PostMapping("/schools/tencent/search")
    public ResponseEntity<?> searchTencent(@RequestBody Map<String, String> body) {
        String keyword = body.getOrDefault("keyword", "驾校");
        List<Map<String, Object>> results = drivingSchoolService.searchTencent(keyword);
        return Resp.ok(Map.of("success", true, "results", results));
    }

    @PostMapping("/schools/tencent/import")
    public ResponseEntity<?> importTencent(@RequestBody Map<String, Object> body) {
        String keyword = Objects.toString(body.getOrDefault("keyword", "驾校"), "驾校");
        Collection<?> licenseTypes = body.get("licenseTypes") instanceof Collection<?> values
                ? values
                : null;
        Map<String, Object> result = drivingSchoolService.importFromTencent(keyword, licenseTypes);
        return Resp.ok(result);
    }

    @PostMapping("/schools/tencent/poi-photos")
    public ResponseEntity<?> poiPhotos(@RequestBody Map<String, String> body) {
        String poiId = body.getOrDefault("poiId", "");
        if (poiId.isEmpty()) return Resp.fail("poiId 不能为空");
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10)).build();
            String url = "https://apis.map.qq.com/place_cloud/poi/detail?poi_id=" + poiId
                    + "&key=" + tencentMapKey;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return Resp.ok(response.body());
        } catch (Exception e) {
            return Resp.ok(Map.of("success", true, "photos", Collections.emptyList()));
        }
    }
}
