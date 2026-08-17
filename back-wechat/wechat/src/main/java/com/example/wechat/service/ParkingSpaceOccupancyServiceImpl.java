package com.example.wechat.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.wechat.entity.ParkingSpaceOccupancy;
import com.example.wechat.mapper.ParkingSpaceOccupancyMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ParkingSpaceOccupancyServiceImpl
        extends ServiceImpl<ParkingSpaceOccupancyMapper, ParkingSpaceOccupancy>
        implements ParkingSpaceOccupancyService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdateBatchFromApi(List<ParkingSpaceOccupancy> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        // 设置/更新时间
        LocalDateTime now = LocalDateTime.now();
        for (ParkingSpaceOccupancy item : list) {
            item.setUpdateTime(now);
        }
        // 批量保存或更新
        this.saveOrUpdateBatch(list);
    }
}
