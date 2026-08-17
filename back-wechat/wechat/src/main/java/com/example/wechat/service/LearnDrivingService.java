package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.LearnDriving;

public interface LearnDrivingService extends IService<LearnDriving> {
    Page<LearnDriving> getLearnDrivingPage(int current, int size, String name);
    void move(String id, boolean up);
}