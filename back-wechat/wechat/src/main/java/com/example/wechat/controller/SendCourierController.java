package com.example.wechat.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.entity.SendCourier;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.MinioService;
import com.example.wechat.service.SendCourierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sendCourier")
public class SendCourierController {

    @Autowired
    private SendCourierService sendCourierService;

    @Autowired
    private MinioService minioService;

    @GetMapping("/list")
    public ResponseEntity<?> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String name) {
        Page<SendCourier> result = sendCourierService.getSendCourierPage(pageNum, pageSize, name);
        return Resp.ok(result);
    }

    @PostMapping
    public ResponseEntity<?> add(@RequestBody SendCourier sendCourier) {
        if (sendCourier.getSort() == null) {
            sendCourier.setSort((int) (sendCourierService.count() + 1));
        }
        sendCourierService.save(sendCourier);
        return Resp.ok("新增成功");
    }

    @PutMapping
    public ResponseEntity<?> update(@RequestBody SendCourier sendCourier) {
        sendCourierService.updateById(sendCourier);
        return Resp.ok("更新成功");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        SendCourier item = sendCourierService.getById(id);
        if (item != null) minioService.deleteObject(item.getLogo());
        sendCourierService.removeById(id);
        return Resp.ok("删除成功");
    }

    @PostMapping("/move")
    public ResponseEntity<?> move(@RequestParam String id, @RequestParam String type) {
        sendCourierService.move(id, type);
        return Resp.ok("操作成功");
    }
}