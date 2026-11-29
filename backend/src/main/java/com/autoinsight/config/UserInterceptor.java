package com.autoinsight.config;

import com.autoinsight.common.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 简化版身份拦截器：读取 X-User-Id 头，缺省为 1（演示用户）。
 */
@Component
public class UserInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("X-User-Id");
        long userId = 1L;
        if (StringUtils.hasText(header)) {
            try {
                userId = Long.parseLong(header);
            } catch (NumberFormatException ignored) {
                // 非法值回落到演示用户
            }
        }
        UserContext.set(userId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
