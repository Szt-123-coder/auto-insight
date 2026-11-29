package com.autoinsight.common;

/**
 * 当前请求用户（ThreadLocal）。练手项目里由 {@link com.autoinsight.config.UserInterceptor}
 * 从请求头 X-User-Id 中解析；接入真实登录后替换为 JWT 解析即可。
 */
public final class UserContext {
    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        HOLDER.set(userId);
    }

    public static Long get() {
        Long id = HOLDER.get();
        if (id == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return id;
    }

    /** 必须在请求结束时清理，否则线程池复用线程会导致用户串号 + 内存泄漏 */
    public static void clear() {
        HOLDER.remove();
    }
}
