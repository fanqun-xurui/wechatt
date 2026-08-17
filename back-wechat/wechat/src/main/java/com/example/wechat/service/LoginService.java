package com.example.wechat.service;


import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.wechat.controller.request.LoginInfoParam;
import com.example.wechat.entity.User;
import com.example.wechat.exception.BizException;
import com.example.wechat.mapper.UserMapper;
import com.example.wechat.security.AppRoles;
import com.example.wechat.utils.Md5Utils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class LoginService {
    // Token过期时间（默认24小时）
    @Value("${jwt.expiration:86400000}")
    private long expiration;
    private final UserMapper userMapper;
    private final Algorithm algorithm;

    public LoginService(UserMapper userMapper, Algorithm algorithm) {
        this.userMapper = userMapper;
        this.algorithm = algorithm;
    }

    public String loginManage(LoginInfoParam loginInfoParam) {
        if (StringUtils.isBlank(loginInfoParam.getUserName()) || StringUtils.isBlank(loginInfoParam.getPassword())) {
            throw new BizException(500, "账号密码必填，不可为空");
        }
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUserName, loginInfoParam.getUserName());
        User user1 = userMapper.selectOne(queryWrapper);
        if (user1 == null) {
            throw new BizException(500, "该用户不存在！");
        }
        rejectBlockedUser(user1);
        if (!AppRoles.canLoginToManagement(user1.getPermission())) {
            throw new BizException(403, "该账号尚未分配管理平台角色");
        }
        if (!user1.getPassword().equals((Md5Utils.encrypt(loginInfoParam.getPassword())))) {
            throw new BizException(500, "密码错误！");
        } else {
            Map<String, Object> claims = new HashMap<>();
            claims.put("userId", user1.getId());
            claims.put("userName", user1.getUserName());
            claims.put("role", AppRoles.normalize(user1.getPermission()));
            return generateToken(claims);
        }
    }

    public String loginNormal(LoginInfoParam loginInfoParam) {
        if (StringUtils.isBlank(loginInfoParam.getUserName()) || StringUtils.isBlank(loginInfoParam.getPassword())) {
            throw new BizException(500, "账号密码必填，不可为空");
        }
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUserName, loginInfoParam.getUserName());
        User user1 = userMapper.selectOne(queryWrapper);
        if (user1 == null) {
            throw new BizException(500, "该用户不存在！");
        }
        rejectBlockedUser(user1);
        if (!user1.getPassword().equals((Md5Utils.encrypt(loginInfoParam.getPassword())))) {
            throw new BizException(500, "密码错误！");
        } else {
            Map<String, Object> claims = new HashMap<>();
            claims.put("userId", user1.getId());
            claims.put("userName", user1.getUserName());
            claims.put("role", user1.getPermission());
            return generateToken(claims);
        }
    }
    public String getPermission(LoginInfoParam loginInfoParam) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUserName, loginInfoParam.getUserName());
        User user1 = userMapper.selectOne(queryWrapper);
        if (user1 == null) {
            throw new BizException(404, "该用户不存在！");
        }
        rejectBlockedUser(user1);
        return AppRoles.normalize(user1.getPermission());
    }

    private void rejectBlockedUser(User user) {
        if (AppRoles.isBlocked(user.getPermission())) {
            throw new BizException(403, "该账号已被拉黑，请联系管理人员");
        }
    }

    /**
     * 生成Token（带自定义声明）
     */
    private String generateToken(Map<String, Object> claims) {
        Date expirationDate = new Date(System.currentTimeMillis() + expiration);

        return JWT.create()
                .withClaim("userId", String.valueOf(claims.get("userId"))) // payload 放一些自定义类型的键值对
                .withClaim("userName", String.valueOf(claims.get("userName")))
                .withClaim("role", String.valueOf(claims.get("role")))
                .withExpiresAt(expirationDate) // 设置过期时间
                .sign(algorithm);
    }
}


