package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.RepairCar;
import com.example.wechat.mapper.RepairCarMapper;
import com.example.wechat.service.RepairCarService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepairCarServiceImpl extends ServiceImpl<RepairCarMapper, RepairCar> implements RepairCarService {

    @Override
    public Page<RepairCar> getRepairCarPage(int current, int size, String name, String address) {
        Page<RepairCar> page = new Page<>(current, size);
        LambdaQueryWrapper<RepairCar> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.like(RepairCar::getName, name);
        }
        if (address != null && !address.isEmpty()) {
            wrapper.like(RepairCar::getAddress, address);
        }
        wrapper.orderByAsc(RepairCar::getSort);
        return this.page(page, wrapper);
    }

    @Override
    @Transactional
    public void move(String id, String type) {
        RepairCar current = this.getById(id);
        if (current == null) return;

        LambdaQueryWrapper<RepairCar> wrapper = new LambdaQueryWrapper<>();
        if ("up".equals(type)) {
            wrapper.lt(RepairCar::getSort, current.getSort())
                    .orderByDesc(RepairCar::getSort)
                    .last("LIMIT 1");
        } else {
            wrapper.gt(RepairCar::getSort, current.getSort())
                    .orderByAsc(RepairCar::getSort)
                    .last("LIMIT 1");
        }

        RepairCar target = this.getOne(wrapper);
        if (target != null) {
            Integer tempSort = current.getSort();
            current.setSort(target.getSort());
            target.setSort(tempSort);
            this.updateById(current);
            this.updateById(target);
        }
    }
}