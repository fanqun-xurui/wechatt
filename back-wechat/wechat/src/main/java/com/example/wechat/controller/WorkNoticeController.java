package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wechat.entity.WorkNotice;
import com.example.wechat.exception.Resp;
import com.example.wechat.service.WorkNoticeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin // 允许跨域
public class WorkNoticeController {

    private final WorkNoticeService workNoticeService;

    public WorkNoticeController(WorkNoticeService workNoticeService) {
        this.workNoticeService = workNoticeService;
    }

    // 分页查询
    @GetMapping("/workNotice/list")
    public ResponseEntity<?> list(@RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                  @RequestParam(required = false) String title) {
        IPage<WorkNotice> data = workNoticeService.getNoticePage(pageNum, pageSize, title);
        return Resp.ok(data);
    }
    @GetMapping("/public/workNotice/list")
    public ResponseEntity<?> listFront(@RequestParam(defaultValue = "1") Integer pageNum,
                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                  @RequestParam(required = false) String title) {
        IPage<WorkNotice> data = workNoticeService.getNoticePage(pageNum, pageSize, title);
        return Resp.ok(data);
    }

    // 新增或更新
    @PostMapping("/workNotice/save")
    public ResponseEntity<?> save(@RequestBody WorkNotice workNotice) {
        // 如果有ID则更新，无ID则新增
        boolean success = workNoticeService.saveOrUpdate(workNotice);
        return success ? Resp.ok("操作成功") : Resp.fail("操作失败");
    }

    // 删除
    @DeleteMapping("/workNotice/{id}")
    public ResponseEntity<?> delete(@PathVariable String id) {
        boolean success = workNoticeService.removeById(id);
        return success ? Resp.ok("删除成功") : Resp.fail("删除失败");
    }

    // 置顶切换
    @PutMapping("/workNotice/{id}/top")
    public ResponseEntity<?> toggleTop(@PathVariable String id) {
        WorkNotice notice = workNoticeService.getById(id);
        if (notice == null) return Resp.fail("公告不存在");
        notice.setIsTop(Objects.equals(notice.getIsTop(), 1) ? 0 : 1);
        int currentSort = notice.getTopSort() == null ? 0 : notice.getTopSort();
        notice.setTopSort(Objects.equals(notice.getIsTop(), 1) ? currentSort + 1 : 0);
        workNoticeService.updateById(notice);
        return Resp.ok("操作成功");
    }

    // 详情
    @GetMapping("/workNotice/{id}")
    public ResponseEntity<?> getById(@PathVariable String id) {
        return Resp.ok(workNoticeService.getById(id));
    }
    @GetMapping("/public/workNotice/detail/{id}")
    public ResponseEntity<?> getDeatilById(@PathVariable String id) {
        return Resp.ok(workNoticeService.getById(id));
    }
}
