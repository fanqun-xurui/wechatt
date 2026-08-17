package com.example.wechat.controller;

import com.example.wechat.entity.JWTUser;
import com.example.wechat.entity.User;
import com.example.wechat.exception.Resp;
import com.example.wechat.mapper.UserMapper;
import com.example.wechat.security.AppRoles;
import com.example.wechat.utils.Md5Utils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    private final UserMapper userMapper;

    public UserController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping("/getUserInfo")
    public ResponseEntity<?> getUserInfo(Authentication authentication) {
        JWTUser principal = getPrincipal(authentication);
        if (principal == null) return Resp.fail(401, "未登录");
        User user = userMapper.selectById(principal.getUserId());
        if (user == null) return Resp.fail(404, "用户不存在");

        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("userId", user.getId());
        userInfo.put("userName", user.getUserName());
        userInfo.put("realName", user.getRealName());
        String role = AppRoles.normalize(user.getPermission());
        userInfo.put("role", role);
        userInfo.put("roleName", AppRoles.label(role));
        return Resp.ok(userInfo);
    }

    @PostMapping("/updatePassword")
    public ResponseEntity<?> updatePassword(
            Authentication authentication,
            @RequestBody Map<String, String> body) {
        JWTUser principal = getPrincipal(authentication);
        if (principal == null) return Resp.fail(401, "未登录");

        String oldPassword = body.getOrDefault("oldPass", "");
        String newPassword = body.getOrDefault("pass", "");
        String confirmedPassword = body.getOrDefault("checkPass", "");
        if (oldPassword.isBlank() || newPassword.isBlank()) {
            return Resp.fail(400, "密码不能为空");
        }
        if (!newPassword.equals(confirmedPassword)) {
            return Resp.fail(400, "两次输入的新密码不一致");
        }

        User user = userMapper.selectById(principal.getUserId());
        if (user == null || !Md5Utils.encrypt(oldPassword).equals(user.getPassword())) {
            return Resp.fail(400, "原密码错误");
        }
        user.setPassword(Md5Utils.encrypt(newPassword));
        userMapper.updateById(user);
        return Resp.ok("密码修改成功");
    }

    private JWTUser getPrincipal(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof JWTUser principal)) {
            return null;
        }
        return principal;
    }
}
