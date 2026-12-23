package com.parking.common;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 当前登录用户上下文
 */
public class AuthContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    public static String getRole() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getRole();
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(getRole());
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static void requireAdmin() {
        if (!isAdmin()) {
            throw new BizException(403, "仅物业管理员可执行该操作");
        }
    }

    @Data
    @AllArgsConstructor
    public static class LoginUser {
        private Long userId;
        private String username;
        private String role;
    }
}
