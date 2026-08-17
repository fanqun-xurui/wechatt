package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.RentCar;

public interface RentCarService extends IService<RentCar> {
    Page<RentCar> getRentCarPage(int current, int size, String name, String carType);
    void move(String id, String type);
}