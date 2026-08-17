package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.FoundNotice;

public interface FoundNoticeService extends IService<FoundNotice> {
    void move(String id, String direction);
}
