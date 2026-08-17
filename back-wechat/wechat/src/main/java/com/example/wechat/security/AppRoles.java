package com.example.wechat.security;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 管理平台角色定义。保留 manage/super 的兼容映射，避免老管理员在数据库迁移前无法登录。
 */
public final class AppRoles {

    public static final String WATER = "water";
    public static final String OPERATOR = "operator";
    public static final String ADMIN = "admin";
    private static final String BLOCKED_PREFIX = "blocked:";

    private static final Set<String> ASSIGNABLE_ROLES = Set.of(WATER, OPERATOR, ADMIN);
    private static final Map<String, String> ROLE_LABELS = Map.of(
            WATER, "水运人员",
            OPERATOR, "运营人员",
            ADMIN, "管理人员"
    );

    private AppRoles() {
    }

    public static String normalize(String role) {
        if (role == null) return "";
        String normalized = role.trim().toLowerCase(Locale.ROOT);
        if ("manage".equals(normalized) || "super".equals(normalized)) return ADMIN;
        return normalized;
    }

    public static boolean isAssignable(String role) {
        return ASSIGNABLE_ROLES.contains(normalize(role));
    }

    public static boolean canLoginToManagement(String role) {
        return isAssignable(role);
    }

    /**
     * 返回账号原本分配的角色；被拉黑时仍保留该角色，便于恢复账号。
     */
    public static String assignedRole(String permission) {
        String normalized = normalize(permission);
        if (normalized.startsWith(BLOCKED_PREFIX)) {
            return normalize(normalized.substring(BLOCKED_PREFIX.length()));
        }
        return normalized;
    }

    public static boolean isBlocked(String permission) {
        return normalize(permission).startsWith(BLOCKED_PREFIX);
    }

    public static String storedPermission(String role, boolean enabled) {
        String normalizedRole = normalize(role);
        if (!isAssignable(normalizedRole)) {
            throw new IllegalArgumentException("不支持的管理平台角色");
        }
        return enabled ? normalizedRole : BLOCKED_PREFIX + normalizedRole;
    }

    public static String label(String role) {
        return ROLE_LABELS.getOrDefault(normalize(role), "未分配");
    }
}
