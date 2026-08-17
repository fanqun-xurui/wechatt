package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.FoundNotice;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.FoundNoticeImageService;
import com.example.wechat.service.FoundNoticeService;
import com.example.wechat.service.MinioService;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class FoundNoticeController {

    private final FoundNoticeService foundNoticeService;
    private final MinioService minioService;
    private final FoundNoticeImageService foundNoticeImageService;

    public FoundNoticeController(
            FoundNoticeService foundNoticeService,
            MinioService minioService,
            FoundNoticeImageService foundNoticeImageService) {
        this.foundNoticeService = foundNoticeService;
        this.minioService = minioService;
        this.foundNoticeImageService = foundNoticeImageService;
    }

    /**
     * 分页查询列表
     * 排序规则：状态倒序（待认领在前），时间倒序（最新拾取在前）
     */
    @GetMapping("/foundNotice/list")
    public ResponseEntity<?> getList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String status) {

        Page<FoundNotice> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<FoundNotice> wrapper = new LambdaQueryWrapper<>();

        // 1. 动态过滤条件
        wrapper.like(StringUtils.hasText(name), FoundNotice::getName, name);
        wrapper.like(StringUtils.hasText(location), FoundNotice::getLocation, location);
        wrapper.eq(StringUtils.hasText(status), FoundNotice::getStatus, status);

        // 2. 排序逻辑
        // 因为“待认领”拼音首字母 D 比 “已认领” Y 靠前，DESC 排序会将“已认领”放在后面，或者直接指定
        wrapper.orderByDesc(FoundNotice::getStatus); // 状态排序
        wrapper.orderByDesc(FoundNotice::getTime);   // 拾取时间倒序

        foundNoticeService.page(page, wrapper);
        page.getRecords().forEach(foundNoticeImageService::hydrateForResponse);
        return Resp.ok(page);
    }

    @GetMapping("/foundNotice/{id}")
    public ResponseEntity<?> detail(@PathVariable String id) {
        FoundNotice item = foundNoticeService.getById(id);
        if (item == null) return Resp.fail("失物招领记录不存在");
        foundNoticeImageService.hydrateForResponse(item);
        return Resp.ok(item);
    }

    @PostMapping("/foundNotice/add")
    public ResponseEntity<?> add(@RequestBody FoundNotice foundNotice) {
        foundNoticeImageService.normalizeForSave(foundNotice);
        foundNoticeService.save(foundNotice);
        return Resp.ok();
    }

    @PutMapping("/foundNotice/update")
    public ResponseEntity<?> update(@RequestBody FoundNotice foundNotice) {
        foundNoticeImageService.normalizeForSave(foundNotice);
        if ("已认领".equals(foundNotice.getStatus())) {
            foundNotice.setUpdatedAt(java.time.LocalDateTime.now());
        }
        foundNoticeService.updateById(foundNotice);
        return Resp.ok();
    }

    @DeleteMapping("/foundNotice/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        FoundNotice item = foundNoticeService.getById(id);
        if (item != null) minioService.deleteObject(item.getPhoto());
        foundNoticeService.removeById(id);
        return Resp.ok();
    }

    @PutMapping("/foundNotice/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String id, @RequestBody FoundNotice body) {
        FoundNotice item = foundNoticeService.getById(id);
        if (item == null) return Resp.fail("记录不存在");
        String newStatus = body.getStatus();
        // 取消认领：若已认领超过7天则拒绝
        if ("待认领".equals(newStatus) && "已认领".equals(item.getStatus())) {
            if (item.getUpdatedAt() != null
                    && item.getUpdatedAt().isBefore(java.time.LocalDateTime.now().minusDays(7))) {
                return Resp.fail("已过期");
            }
        }
        item.setStatus(newStatus);
        item.setUpdatedAt(java.time.LocalDateTime.now());  // 记录认领/取消认领时间
        foundNoticeService.updateById(item);
        return Resp.ok("状态更新成功");
    }

    @GetMapping("/public/foundNotice/list")
    public ResponseEntity<?> getListFont(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String name) {

        Page<FoundNotice> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<FoundNotice> wrapper = new LambdaQueryWrapper<>();

        // 名称模糊查询
        wrapper.like(StringUtils.hasText(name), FoundNotice::getName, name);

        // 查询条件：待认领 或 (已认领且认领时间在一周内)
        wrapper.and(w -> w
            .eq(FoundNotice::getStatus, "待认领")
            .or(i -> i
                .eq(FoundNotice::getStatus, "已认领")
                .ge(FoundNotice::getUpdatedAt, java.time.LocalDateTime.now().minusDays(7))
            )
        );

        // 排序：待认领在前、已认领在后；同类按拾取时间倒序
        wrapper.orderByDesc(FoundNotice::getStatus);
        wrapper.orderByDesc(FoundNotice::getTime);

        foundNoticeService.page(page, wrapper);
        page.getRecords().forEach(foundNoticeImageService::hydrateForResponse);
        return Resp.ok(page);
    }
}
