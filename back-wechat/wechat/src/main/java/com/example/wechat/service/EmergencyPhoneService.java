package com.example.wechat.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.wechat.entity.EmergencyPhone;
import org.springframework.stereotype.Service;

public interface EmergencyPhoneService extends IService<EmergencyPhone> {

    /**
     * 分页查询紧急电话列表
     * @param pageNum 页码
     * @param pageSize 每页大小
     * @param name 按名称模糊搜索（可选）
     * @return 分页数据
     */
    IPage<EmergencyPhone> getPage(int pageNum, int pageSize, String name);

    /**
     * 移动排序
     * @param id 当前记录的ID
     * @param direction 移动方向："up" 表示上移，"down" 表示下移
     */
    void moveOrder(String id, String direction);
}