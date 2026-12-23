package com.parking.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.parking.common.AuthContext;
import com.parking.common.JwtUtil;
import com.parking.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 认证与精简请求耗时日志拦截器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private static final String ATTR_START_MS = "_req_start_ms";
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        request.setAttribute(ATTR_START_MS, System.currentTimeMillis());
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            writeUnauthorized(response, "未登录或令牌缺失");
            return false;
        }
        String token = header.substring(7);
        try {
            AuthContext.set(jwtUtil.parseToken(token));
            return true;
        } catch (Exception e) {
            writeUnauthorized(response, "登录已过期，请重新登录");
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object startObj = request.getAttribute(ATTR_START_MS);
        if (startObj instanceof Long startMs) {
            long cost = System.currentTimeMillis() - startMs;
            AuthContext.LoginUser user = AuthContext.get();
            String actor = user == null ? "anonymous" : (user.getUsername() + "(" + user.getRole() + ")");
            log.info("[API] {} {} | user={} | status={} | {}ms",
                    request.getMethod(), request.getRequestURI(), actor, response.getStatus(), cost);
        }
        AuthContext.clear();
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws Exception {
        log.warn("认证拦截: {}", message);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(401, message)));
    }
}
