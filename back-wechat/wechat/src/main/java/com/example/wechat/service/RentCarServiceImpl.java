package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.RentCar;
import com.example.wechat.mapper.RentCarMapper;
import com.example.wechat.service.RentCarService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RentCarServiceImpl extends ServiceImpl<RentCarMapper, RentCar> implements RentCarService {

    @Override
    public Page<RentCar> getRentCarPage(int current, int size, String name, String carType) {
        Page<RentCar> page = new Page<>(current, size);
        LambdaQueryWrapper<RentCar> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.like(RentCar::getName, name);
        }
        if (carType != null && !carType.isEmpty()) {
            wrapper.like(RentCar::getCarType, carType);
        }
        // 按 sort 升序
        wrapper.orderByAsc(RentCar::getSort);
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public void move(String id, String type) {
        RentCar current = this.getById(id);
        if (current == null) return;

        LambdaQueryWrapper<RentCar> wrapper = new LambdaQueryWrapper<>();
        if ("up".equals(type)) {
            // 上移：找比当前 sort 小的最大值
            wrapper.lt(RentCar::getSort, current.getSort())
                    .orderByDesc(RentCar::getSort)
                    .last("LIMIT 1");
        } else {
            // 下移：找比当前 sort 大的最小值
            wrapper.gt(RentCar::getSort, current.getSort())
                    .orderByAsc(RentCar::getSort)
                    .last("LIMIT 1");
        }

        RentCar target = this.getOne(wrapper);
        if (target != null) {
            Integer tempSort = current.getSort();
            current.setSort(target.getSort());
            target.setSort(tempSort);
            this.updateById(current);
            this.updateById(target);
        }
    }
}