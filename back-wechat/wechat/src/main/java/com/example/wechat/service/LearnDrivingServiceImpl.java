package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.LearnDriving;
import com.example.wechat.mapper.LearnDrivingMapper;
import com.example.wechat.service.LearnDrivingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LearnDrivingServiceImpl extends ServiceImpl<LearnDrivingMapper, LearnDriving> implements LearnDrivingService {

    @Override
    public Page<LearnDriving> getLearnDrivingPage(int current, int size, String name) {
        Page<LearnDriving> page = new Page<>(current, size);
        LambdaQueryWrapper<LearnDriving> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.like(LearnDriving::getName, name);
        }
        // 按 sort 升序排列
        wrapper.orderByAsc(LearnDriving::getSort);
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public void move(String id, boolean up) {
        LearnDriving current = this.getById(id);
        if (current == null) return;

        LambdaQueryWrapper<LearnDriving> wrapper = new LambdaQueryWrapper<>();
        if (up) {
            // 上移：找比当前 sort 小的最大值
            wrapper.lt(LearnDriving::getSort, current.getSort())
                    .orderByDesc(LearnDriving::getSort)
                    .last("LIMIT 1");
        } else {
            // 下移：找比当前 sort 大的最小值
            wrapper.gt(LearnDriving::getSort, current.getSort())
                    .orderByAsc(LearnDriving::getSort)
                    .last("LIMIT 1");
        }

        LearnDriving target = this.getOne(wrapper);
        if (target != null) {
            // 交换 sort 值
            Integer tempSort = current.getSort();
            current.setSort(target.getSort());
            target.setSort(tempSort);

            this.updateById(current);
            this.updateById(target);
        }
    }
}