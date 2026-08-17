package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.SendCourier;

public interface SendCourierService extends IService<SendCourier> {
    Page<SendCourier> getSendCourierPage(int current, int size, String name);
    void move(String id, String type);
}