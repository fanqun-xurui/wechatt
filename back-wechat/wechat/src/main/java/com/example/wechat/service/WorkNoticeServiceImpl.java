package com.example.wechat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.WorkNotice;
import com.example.wechat.mapper.WorkNoticeMapper;
import com.example.wechat.service.WorkNoticeService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class WorkNoticeServiceImpl extends ServiceImpl<WorkNoticeMapper, WorkNotice> implements WorkNoticeService {

    @Override
    public IPage<WorkNotice> getNoticePage(int pageNum, int pageSize, String title) {
        Page<WorkNotice> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<WorkNotice> wrapper = new LambdaQueryWrapper<>();

        // 搜索条件
        if (StringUtils.hasText(title)) {
            wrapper.like(WorkNotice::getTitle, title);
        }

        // 排序逻辑：1. 是否置顶倒序(1在前) 2. 置顶序号倒序 3. 发布时间倒序
        wrapper.orderByDesc(WorkNotice::getIsTop)
                .orderByDesc(WorkNotice::getTopSort)
                .orderByDesc(WorkNotice::getTime);

        return this.page(page, wrapper);
    }
}