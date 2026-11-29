package com.autoinsight.infra;

import com.autoinsight.common.BizException;
import com.autoinsight.common.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 基于 Redis + Lua 的固定窗口限流。
 * <p>
 * 为什么用 Lua：INCR 和 EXPIRE 分两次调用不是原子的，进程在中间宕机会留下永不过期的 key；
 * Lua 脚本在 Redis 中单线程原子执行，避免该问题。
 */
@Component
@RequiredArgsConstructor
public class RedisRateLimiter {

    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>("""
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            return current
            """, Long.class);

    private final StringRedisTemplate redis;

    /**
     * @param key           限流维度，如 chat:{userId}
     * @param limit         窗口内允许次数
     * @param windowSeconds 窗口长度（秒）
     */
    public void check(String key, int limit, int windowSeconds) {
        Long count = redis.execute(SCRIPT, List.of("rate:" + key), String.valueOf(windowSeconds));
        if (count != null && count > limit) {
            throw new BizException(ErrorCode.TOO_MANY_REQUESTS);
        }
    }
}
