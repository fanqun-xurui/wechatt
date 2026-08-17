package com.example.wechat.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.WorkNotice;

public interface WorkNoticeService extends IService<WorkNotice> {
    IPage<WorkNotice> getNoticePage(int pageNum, int pageSize, String title);
}