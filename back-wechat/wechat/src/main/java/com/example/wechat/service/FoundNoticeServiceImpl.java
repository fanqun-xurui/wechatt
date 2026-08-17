package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.FoundNotice;
import com.example.wechat.mapper.FoundNoticeMapper;
import com.example.wechat.service.FoundNoticeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FoundNoticeServiceImpl extends ServiceImpl<FoundNoticeMapper, FoundNotice> implements FoundNoticeService {

    @Override
    @Transactional
    public void move(String id, String direction) {
        FoundNotice current = this.getById(id);
        if (current == null) return;

        LambdaQueryWrapper<FoundNotice> wrapper = new LambdaQueryWrapper<>();
        if ("up".equals(direction)) {
            wrapper.lt(FoundNotice::getSort, current.getSort()).orderByDesc(FoundNotice::getSort).last("limit 1");
        } else {
            wrapper.gt(FoundNotice::getSort, current.getSort()).orderByAsc(FoundNotice::getSort).last("limit 1");
        }

        FoundNotice target = this.getOne(wrapper);
        if (target != null) {
            Integer tempSort = current.getSort();
            current.setSort(target.getSort());
            target.setSort(tempSort);
            this.updateById(current);
            this.updateById(target);
        }
    }
}