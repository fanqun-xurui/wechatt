package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wechat.entity.EmergencyPhone;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.EmergencyPhoneService;
import com.example.wechat.service.LoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class EmergencyPhoneController {
    @Autowired
    private EmergencyPhoneService emergencyPhoneService;
    @GetMapping("/emergencyPhone/test")
    public ResponseEntity<?> addContract(){
        System.out.println("哈哈哈");
        return Resp.ok("哈哈哈");
    }

    // 分页查询
    @GetMapping("/emergencyPhone/list")
    public ResponseEntity<?> list(@RequestParam(defaultValue = "1") int pageNum,
                                  @RequestParam(defaultValue = "10") int pageSize,
                                  @RequestParam(required = false) String name) {
        IPage<EmergencyPhone> page = emergencyPhoneService.getPage(pageNum, pageSize, name);
        return Resp.ok(page);
    }

    // 新增
    @PostMapping("/emergencyPhone/add")
    public ResponseEntity<?> add(@RequestBody EmergencyPhone entity) {
        // 初始排序值处理：查找当前最大排序值+1
        if (entity.getSort() == null) {
            entity.setSort((int) (emergencyPhoneService.count() + 1));
        }
        emergencyPhoneService.save(entity);
        return Resp.ok("保存成功");
    }

    // 修改
    @PutMapping("/emergencyPhone/update")
    public ResponseEntity<?> update(@RequestBody EmergencyPhone entity) {
        emergencyPhoneService.updateById(entity);
        return Resp.ok("修改成功");
    }

    // 删除
    @DeleteMapping("/emergencyPhone/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        emergencyPhoneService.removeById(id);
        return Resp.ok("删除成功");
    }

    // 移动排序
    @PostMapping("/emergencyPhone/move")
    public ResponseEntity<?> move(@RequestParam String id, @RequestParam String direction) {
        emergencyPhoneService.moveOrder(id, direction);
        return Resp.ok("移动成功");
    }

    @GetMapping("/public/emergencyPhone/all")
    public ResponseEntity<?> listAll() {
        // 使用 MyBatis-Plus 的 lambdaQuery 进行升序排序
        return Resp.ok(emergencyPhoneService.lambdaQuery()
                .orderByAsc(EmergencyPhone::getSort)
                .list());
    }
}
