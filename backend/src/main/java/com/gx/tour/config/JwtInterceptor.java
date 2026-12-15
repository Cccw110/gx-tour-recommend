package com.gx.tour.config;

import com.gx.tour.common.BusinessException;
import com.gx.tour.security.JwtUtil;
import com.gx.tour.security.UserContext;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录态拦截器：
 *  - 携带有效 token 时写入用户上下文（游客访问也放行，由接口自行判断是否必须登录）
 *  - 访问 /api/admin/** 或 /api/user/** 时强制校验身份，admin 路径额外校验角色
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        Claims claims = token == null ? null : jwtUtil.parse(token);
        if (claims != null) {
            UserContext.set(new UserContext.LoginUser(
                    Integer.valueOf(claims.getSubject()),
                    claims.get("username", String.class),
                    claims.get("role", String.class)));
        }

        String uri = request.getRequestURI();
        boolean needAdmin = uri.startsWith("/api/admin/");
        boolean needLogin = needAdmin || uri.startsWith("/api/user/");

        if (needLogin && UserContext.get() == null) {
            throw BusinessException.unauthorized("请先登录后再操作");
        }
        if (needAdmin && !UserContext.isAdmin()) {
            throw BusinessException.forbidden("需要管理员权限");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
