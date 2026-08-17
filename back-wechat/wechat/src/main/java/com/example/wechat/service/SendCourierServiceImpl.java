package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.SendCourier;
import com.example.wechat.mapper.SendCourierMapper;
import com.example.wechat.service.SendCourierService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SendCourierServiceImpl extends ServiceImpl<SendCourierMapper, SendCourier> implements SendCourierService {

    @Override
    public Page<SendCourier> getSendCourierPage(int current, int size, String name) {
        Page<SendCourier> page = new Page<>(current, size);
        LambdaQueryWrapper<SendCourier> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.like(SendCourier::getName, name);
        }
        wrapper.orderByAsc(SendCourier::getSort);
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public void move(String id, String type) {
        SendCourier current = this.getById(id);
        if (current == null) return;

        LambdaQueryWrapper<SendCourier> wrapper = new LambdaQueryWrapper<>();
        if ("up".equals(type)) {
            wrapper.lt(SendCourier::getSort, current.getSort())
                    .orderByDesc(SendCourier::getSort)
                    .last("LIMIT 1");
        } else {
            wrapper.gt(SendCourier::getSort, current.getSort())
                    .orderByAsc(SendCourier::getSort)
                    .last("LIMIT 1");
        }

        SendCourier target = this.getOne(wrapper);
        if (target != null) {
            Integer tempSort = current.getSort();
            current.setSort(target.getSort());
            target.setSort(tempSort);
            this.updateById(current);
            this.updateById(target);
        }
    }
}