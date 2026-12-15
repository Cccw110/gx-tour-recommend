package com.gx.tour.security;

/**
 * 当前登录用户上下文（由 JwtInterceptor 写入，请求结束后清理）
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /** 未登录返回 null */
    public static Integer userId() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.userId();
    }

    /** 必须登录，否则抛出 401 */
    public static Integer requireUserId() {
        Integer id = userId();
        if (id == null) {
            throw com.gx.tour.common.BusinessException.unauthorized("请先登录后再操作");
        }
        return id;
    }

    public static boolean isAdmin() {
        LoginUser u = HOLDER.get();
        return u != null && "ADMIN".equals(u.role());
    }

    public record LoginUser(Integer userId, String username, String role) {
    }
}
