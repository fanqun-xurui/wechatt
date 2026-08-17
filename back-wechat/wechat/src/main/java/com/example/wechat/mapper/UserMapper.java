package com.example.wechat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.wechat.controller.response.UserInfoVO;
import com.example.wechat.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<User> {
    @Select("SELECT \n" +
            "  u.* \n" +
            "FROM (\n" +
            "  SELECT * FROM user order by created_at desc LIMIT #{pageNum},#{pageSize}\n" +
            ") u\n" +
            " ;")
    List<UserInfoVO> selectUserInfoList(Integer pageNum, Integer pageSize);
}
