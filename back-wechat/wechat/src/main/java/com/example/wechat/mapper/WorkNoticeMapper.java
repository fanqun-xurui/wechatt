package com.example.wechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wechat.entity.FoundNotice;
import com.example.wechat.entity.WorkNotice;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WorkNoticeMapper extends BaseMapper<WorkNotice> {
}