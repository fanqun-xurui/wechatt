package com.example.wechat.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wechat.controller.request.AccountPermissionParam;
import com.example.wechat.entity.JWTUser;
import com.example.wechat.entity.User;
import com.example.wechat.exception.Resp;
import com.example.wechat.mapper.UserMapper;
import com.example.wechat.security.AppRoles;
import com.example.wechat.utils.Md5Utils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/permissions")
public class PermissionController {

    private final UserMapper userMapper;

    public PermissionController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping("/users")
    public ResponseEntity<?> users(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.max(1, Math.min(100, pageSize));
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(q -> q.like(User::getUserName, keyword.trim())
                    .or().like(User::getRealName, keyword.trim()));
        }
        wrapper.orderByAsc(User::getCreatedAt);
        Page<User> result = userMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<Map<String, Object>> records = result.getRecords().stream().map(this::toView).toList();
        return Resp.ok(records, (int) result.getTotal(), safePage, safeSize);
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody AccountPermissionParam body) {
        String validationError = validateAccount(body, true);
        if (validationError != null) return Resp.fail(400, validationError);

        String userName = body.getUserName().trim();
        if (userNameExists(userName, null)) return Resp.fail(400, "账号已存在");

        String role = AppRoles.normalize(body.getRole());
        boolean enabled = body.getEnabled() == null || body.getEnabled();
        User user = new User();
        user.setUserName(userName);
        user.setRealName(trimToNull(body.getRealName()));
        user.setPassword(Md5Utils.encrypt(body.getPassword()));
        user.setPermission(AppRoles.storedPermission(role, enabled));
        userMapper.insert(user);
        return Resp.ok(toView(user));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(
            @PathVariable String id,
            @RequestBody AccountPermissionParam body,
            Authentication authentication) {
        User user = userMapper.selectById(id);
        if (user == null) return Resp.fail(404, "账号不存在");

        String validationError = validateAccount(body, false);
        if (validationError != null) return Resp.fail(400, validationError);

        String userName = body.getUserName().trim();
        if (userNameExists(userName, id)) return Resp.fail(400, "账号已存在");

        String role = AppRoles.normalize(body.getRole());
        boolean enabled = body.getEnabled() == null ? !AppRoles.isBlocked(user.getPermission()) : body.getEnabled();
        if (isCurrentUser(authentication, id) && (!enabled || !AppRoles.ADMIN.equals(role))) {
            return Resp.fail(400, "不能拉黑当前登录账号或降低自己的管理权限");
        }
        if (isActiveAdmin(user) && (!enabled || !AppRoles.ADMIN.equals(role)) && countAdmins() <= 1) {
            return Resp.fail(400, "系统至少需要保留一名正常状态的管理人员");
        }

        user.setUserName(userName);
        user.setRealName(trimToNull(body.getRealName()));
        user.setPermission(AppRoles.storedPermission(role, enabled));
        if (StringUtils.hasText(body.getPassword())) {
            user.setPassword(Md5Utils.encrypt(body.getPassword()));
        }
        userMapper.updateById(user);
        return Resp.ok(toView(user));
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        if (!(body.get("enabled") instanceof Boolean enabled)) {
            return Resp.fail(400, "账号状态参数不正确");
        }

        User user = userMapper.selectById(id);
        if (user == null) return Resp.fail(404, "账号不存在");
        String role = AppRoles.assignedRole(user.getPermission());
        if (!AppRoles.isAssignable(role)) return Resp.fail(400, "请先为账号分配管理平台权限");
        if (!enabled && isCurrentUser(authentication, id)) {
            return Resp.fail(400, "不能拉黑当前登录账号");
        }
        if (!enabled && isActiveAdmin(user) && countAdmins() <= 1) {
            return Resp.fail(400, "系统至少需要保留一名正常状态的管理人员");
        }

        user.setPermission(AppRoles.storedPermission(role, enabled));
        userMapper.updateById(user);
        return Resp.ok(toView(user));
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable String id, Authentication authentication) {
        User user = userMapper.selectById(id);
        if (user == null) return Resp.fail(404, "账号不存在");
        if (isCurrentUser(authentication, id)) return Resp.fail(400, "不能删除当前登录账号");
        if (isActiveAdmin(user) && countAdmins() <= 1) {
            return Resp.fail(400, "系统至少需要保留一名正常状态的管理人员");
        }
        userMapper.deleteById(id);
        return Resp.ok();
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<?> updateRole(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        String role = AppRoles.normalize(body.get("role"));
        if (!AppRoles.isAssignable(role)) {
            return Resp.fail(400, "角色只能是水运人员、运营人员或管理人员");
        }

        User user = userMapper.selectById(id);
        if (user == null) return Resp.fail(404, "账号不存在");

        if (isActiveAdmin(user)
                && !AppRoles.ADMIN.equals(role)
                && countAdmins() <= 1) {
            return Resp.fail(400, "系统至少需要保留一名管理人员");
        }

        if (authentication != null && authentication.getPrincipal() instanceof JWTUser principal
                && principal.getUserId().equals(id)
                && !AppRoles.ADMIN.equals(role)) {
            return Resp.fail(400, "不能降低当前登录账号自己的管理权限");
        }

        boolean enabled = !AppRoles.isBlocked(user.getPermission());
        user.setPermission(AppRoles.storedPermission(role, enabled));
        userMapper.updateById(user);
        return Resp.ok(Map.of(
                "role", role,
                "roleName", AppRoles.label(role),
                "enabled", enabled));
    }

    private String validateAccount(AccountPermissionParam body, boolean passwordRequired) {
        if (body == null || !StringUtils.hasText(body.getUserName())) return "账号不能为空";
        if (body.getUserName().trim().length() > 64) return "账号不能超过64个字符";
        if (!AppRoles.isAssignable(body.getRole())) return "请选择水运人员、运营人员或管理人员";
        if (passwordRequired && !StringUtils.hasText(body.getPassword())) return "密码不能为空";
        if (StringUtils.hasText(body.getPassword()) && body.getPassword().length() < 6) {
            return "密码不能少于6个字符";
        }
        if (StringUtils.hasText(body.getPassword()) && body.getPassword().length() > 64) {
            return "密码不能超过64个字符";
        }
        if (StringUtils.hasText(body.getRealName()) && body.getRealName().trim().length() > 64) {
            return "姓名不能超过64个字符";
        }
        return null;
    }

    private boolean userNameExists(String userName, String excludedId) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getUserName, userName)
                .ne(StringUtils.hasText(excludedId), User::getId, excludedId);
        return userMapper.selectCount(wrapper) > 0;
    }

    private boolean isCurrentUser(Authentication authentication, String id) {
        return authentication != null
                && authentication.getPrincipal() instanceof JWTUser principal
                && principal.getUserId().equals(id);
    }

    private boolean isActiveAdmin(User user) {
        return AppRoles.ADMIN.equals(AppRoles.normalize(user.getPermission()));
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) return null;
        return value.trim();
    }

    private long countAdmins() {
        return userMapper.selectList(new LambdaQueryWrapper<User>().select(User::getPermission)).stream()
                .filter(user -> AppRoles.ADMIN.equals(AppRoles.normalize(user.getPermission())))
                .count();
    }

    private Map<String, Object> toView(User user) {
        String role = AppRoles.assignedRole(user.getPermission());
        if (!AppRoles.isAssignable(role)) role = "";
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", user.getId());
        view.put("userName", user.getUserName());
        view.put("realName", user.getRealName());
        view.put("role", role);
        view.put("roleName", AppRoles.label(role));
        view.put("enabled", !AppRoles.isBlocked(user.getPermission()));
        view.put("statusName", AppRoles.isBlocked(user.getPermission()) ? "已拉黑" : "正常");
        view.put("createdAt", user.getCreatedAt());
        view.put("updatedAt", user.getUpdatedAt());
        return view;
    }
}
