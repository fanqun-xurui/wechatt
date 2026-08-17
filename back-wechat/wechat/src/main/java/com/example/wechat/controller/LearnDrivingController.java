package com.example.wechat.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.LearnDriving;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.LearnDrivingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class LearnDrivingController {

    @Autowired
    private LearnDrivingService learnDrivingService;

    // 分页查询
    @GetMapping("/learnDriving/list")
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name) {
        Page<LearnDriving> result = learnDrivingService.getLearnDrivingPage(pageNum, pageSize, name);
        return Resp.ok(result);
    }

    // 新增
    @PostMapping("/learnDriving")
    public ResponseEntity<?> save(@RequestBody LearnDriving learnDriving) {
        // 简单设置默认排序号为当前最大排序+1 (实际可根据需求优化)
        if (learnDriving.getSort() == null) {
            learnDriving.setSort((int) (learnDrivingService.count() + 1));
        }
        learnDrivingService.save(learnDriving);
        return Resp.ok("保存成功");
    }

    // 修改
    @PutMapping("/learnDriving")
    public ResponseEntity<?> update(@RequestBody LearnDriving learnDriving) {
        learnDrivingService.updateById(learnDriving);
        return Resp.ok("更新成功");
    }

    // 删除
    @DeleteMapping("/learnDriving/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        learnDrivingService.removeById(id);
        return Resp.ok("删除成功");
    }

    // 上移/下移 (type: up/down)
    @PostMapping("/learnDriving/move")
    public ResponseEntity<?> move(@RequestParam String id, @RequestParam String type) {
        learnDrivingService.move(id, "up".equals(type));
        return Resp.ok("操作成功");
    }

    @GetMapping("/public/learnDriving/list")
    public ResponseEntity<?> listFont(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name) {

        // 调用 Service 获取分页数据
        // 注意：在 Service 实现类中，建议加上 QueryWrapper 的 sort 排序
        Page<LearnDriving> result = learnDrivingService.getLearnDrivingPage(pageNum, pageSize, name);

        // 使用你提供的 Resp 类封装返回
        return Resp.ok(result);
    }
}
