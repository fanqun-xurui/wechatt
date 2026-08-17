package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.ParkingSpaceOccupancy;

import java.util.List;

public interface ParkingSpaceOccupancyService extends IService<ParkingSpaceOccupancy> {
    void saveOrUpdateBatchFromApi(List<ParkingSpaceOccupancy> list);
}

