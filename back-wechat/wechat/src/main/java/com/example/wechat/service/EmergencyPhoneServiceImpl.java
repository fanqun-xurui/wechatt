package com.example.wechat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.EmergencyPhone;
import com.example.wechat.mapper.EmergencyPhoneMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmergencyPhoneServiceImpl extends ServiceImpl<EmergencyPhoneMapper, EmergencyPhone> implements EmergencyPhoneService {

    @Override
    public IPage<EmergencyPhone> getPage(int pageNum, int pageSize, String name) {
        // 1. 创建分页对象
        Page<EmergencyPhone> page = new Page<>(pageNum, pageSize);

        // 2. 构建查询条件
        LambdaQueryWrapper<EmergencyPhone> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.like(EmergencyPhone::getName, name);
        }

        // 3. 必须按照 sort 字段升序排列，否则前端显示的顺序是乱的
        wrapper.orderByAsc(EmergencyPhone::getSort);

        return this.page(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 开启事务，保证两次更新同时成功或失败
    public void moveOrder(String id, String direction) {
        // 1. 获取当前要移动的记录
        EmergencyPhone current = this.getById(id);
        if (current == null || current.getSort() == null) {
            return;
        }

        // 2. 寻找要交换的目标记录
        LambdaQueryWrapper<EmergencyPhone> wrapper = new LambdaQueryWrapper<>();
        if ("up".equals(direction)) {
            // 上移：寻找比当前 sort 小的记录中，最大的那一个
            wrapper.lt(EmergencyPhone::getSort, current.getSort())
                    .orderByDesc(EmergencyPhone::getSort)
                    .last("LIMIT 1");
        } else if ("down".equals(direction)) {
            // 下移：寻找比当前 sort 大的记录中，最小的那一个
            wrapper.gt(EmergencyPhone::getSort, current.getSort())
                    .orderByAsc(EmergencyPhone::getSort)
                    .last("LIMIT 1");
        } else {
            return;
        }

        EmergencyPhone target = this.getOne(wrapper);

        // 3. 如果找到了目标记录，则交换它们的 sort 值
        if (target != null) {
            Integer tempSort = current.getSort();
            current.setSort(target.getSort());
            target.setSort(tempSort);

            // 更新到数据库
            this.updateById(current);
            this.updateById(target);
        }
    }
}
