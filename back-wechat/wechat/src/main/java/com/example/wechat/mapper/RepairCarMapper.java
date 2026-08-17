package com.example.wechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wechat.entity.LearnDriving;
import com.example.wechat.entity.RepairCar;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RepairCarMapper extends BaseMapper<RepairCar> {
}