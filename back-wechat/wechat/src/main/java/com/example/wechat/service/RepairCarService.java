package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.RepairCar;

public interface RepairCarService extends IService<RepairCar> {
    Page<RepairCar> getRepairCarPage(int current, int size, String name, String address);
    void move(String id, String type);
}