package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.DrivingSchool;

import java.util.Map;

public interface DrivingSchoolService extends IService<DrivingSchool> {

    /** Admin paginated list */
    Page<DrivingSchool> getDrivingSchoolPage(int current, int size, String name, String town, String source, Integer status);

    /** Public list (no auth) — returns custom VO list */
    java.util.List<Map<String, Object>> listPublicSchools(String town, String licenseType);

    /** Public detail */
    Map<String, Object> getPublicDetail(String schoolId);

    /** Filters (towns + license types) */
    Map<String, Object> getFilters();

    /** Create/update a school */
    Map<String, Object> saveSchool(Map<String, Object> payload);

    /** Update school status (toggle) */
    void updateStatus(String id, Integer status);

    /** Search Tencent Maps */
    java.util.List<Map<String, Object>> searchTencent(String keyword);

    /** Batch import from Tencent Maps */
    Map<String, Object> importFromTencent(String keyword, java.util.Collection<?> licenseTypes);

    /** Upload gallery images */
    java.util.List<String> uploadImages(String schoolId, java.util.List<org.springframework.web.multipart.MultipartFile> files);
}
