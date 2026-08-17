package com.example.wechat.controller;

import com.example.wechat.entity.ParkingSpaceOccupancy;
import com.example.wechat.service.ParkingSpaceOccupancyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin // 允许跨域访问，便于前后端分离调试
public class ParkingSpaceController {

    @Autowired
    private ParkingSpaceOccupancyService parkingSpaceOccupancyService;

    /**
     * 获取实时车位占用数据
     * 接口路径：GET /api/parking_space/occupancynum
     */
    @GetMapping("/public/parking_space/occupancynum")
    public List<ParkingSpaceOccupancy> getOccupancyNum() {
        // 按照 type_id 升序排序查询，保证前端展示顺序固定
        return parkingSpaceOccupancyService.query().orderByAsc("type_id").list();
    }
}
