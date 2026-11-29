package com.autoinsight.dashboard.service;

import com.autoinsight.dashboard.dto.DashboardOverview;
import com.autoinsight.dashboard.mapper.DashboardMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 经营看板。
 * <ul>
 *   <li>6 组聚合查询互不依赖，用 CompletableFuture 并行执行，总耗时 ≈ 最慢的一条，而不是相加</li>
 *   <li>结果缓存 10 分钟；缓存失效瞬间多个请求同时打到数据库（缓存击穿），用本地锁 + 双重检查只放一个请求回源</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final String CACHE_PREFIX = "dashboard:overview:";
    private final ReentrantLock rebuildLock = new ReentrantLock();

    private final DashboardMapper mapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    @Qualifier("bizExecutor")
    private final Executor bizExecutor;

    public DashboardOverview overview(int year) {
        String key = CACHE_PREFIX + year;
        DashboardOverview cached = readCache(key);
        if (cached != null) {
            return cached;
        }
        // 单机用 ReentrantLock 足够；多实例部署时应换成 Redis 分布式锁（SET NX PX + Lua 释放）
        boolean locked = false;
        try {
            locked = rebuildLock.tryLock(3, TimeUnit.SECONDS);
            cached = readCache(key);   // 双重检查：拿到锁后可能已被其他线程重建
            if (cached != null) {
                return cached;
            }
            DashboardOverview fresh = load(year);
            redisTemplate.opsForValue().set(key, fresh, Duration.ofMinutes(10));
            return fresh;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return load(year);
        } finally {
            if (locked) {
                rebuildLock.unlock();
            }
        }
    }

    private DashboardOverview readCache(String key) {
        Object v = redisTemplate.opsForValue().get(key);
        return v == null ? null : objectMapper.convertValue(v, DashboardOverview.class);
    }

    private DashboardOverview load(int year) {
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = start.plusYears(1);
        long t0 = System.currentTimeMillis();

        CompletableFuture<Map<String, Object>> kpiF = supply(() -> mapper.salesKpi(start, end));
        CompletableFuture<Long> stockF = supply(mapper::latestStockQty);
        CompletableFuture<Long> serviceF = supply(() -> mapper.serviceOrderCount(start, end));
        CompletableFuture<List<Map<String, Object>>> trendF = supply(() -> mapper.monthlyTrend(start, end));
        CompletableFuture<List<Map<String, Object>>> regionF = supply(() -> mapper.regionShare(start, end));
        CompletableFuture<List<Map<String, Object>>> energyF = supply(() -> mapper.energyMix(start, end));
        CompletableFuture<List<Map<String, Object>>> invF = supply(mapper::inventoryByRegion);
        CompletableFuture<List<Map<String, Object>>> faultF = supply(() -> mapper.topFaultCodes(start, end, 8));

        CompletableFuture.allOf(kpiF, stockF, serviceF, trendF, regionF, energyF, invF, faultF).join();

        Map<String, Object> k = kpiF.join();
        DashboardOverview.Kpi kpi = new DashboardOverview.Kpi(
                toLong(k.get("salesQty")),
                toDecimal(k.get("salesAmount")),
                toDecimal(k.get("nevRatio")),
                stockF.join(),
                serviceF.join());
        log.debug("看板数据加载完成 year={} cost={}ms", year, System.currentTimeMillis() - t0);
        return new DashboardOverview(kpi, trendF.join(), regionF.join(), energyF.join(), invF.join(), faultF.join());
    }

    private <T> CompletableFuture<T> supply(java.util.function.Supplier<T> s) {
        return CompletableFuture.supplyAsync(s, bizExecutor);
    }

    private static long toLong(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }

    private static BigDecimal toDecimal(Object o) {
        return o == null ? BigDecimal.ZERO : new BigDecimal(o.toString());
    }
}
