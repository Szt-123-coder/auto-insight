package com.autoinsight.insight.service;

import com.autoinsight.config.AppProperties;
import com.autoinsight.infra.CacheKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 从 information_schema 读取白名单表的结构和注释，生成喂给大模型的 schema 描述。
 * 表结构很少变化，结果缓存在 Redis，避免每次提问都查元数据。
 */
@Component
@RequiredArgsConstructor
public class SchemaProvider {

    /** 业务口径：模型不知道"销量"怎么算，必须显式告诉它，否则不同问题会得出不一致的口径 */
    private static final String BUSINESS_RULES = """
            业务口径说明：
            - 销量 = SUM(fact_vehicle_sales.quantity)；销售额 = SUM(deal_price * quantity)，单位元，展示时可除以 10000 换算为万元
            - 平均优惠 = AVG(discount_amount)；新能源 = energy_type IN ('插混','纯电')
            - 库存看月末快照 fact_inventory_snapshot，"当前库存"指最大 snapshot_date 那一天
            - 库存周转天数 ≈ 月末库存 / 当月日均销量
            - 售后：返修/故障相关统计排除 service_type = '保养'；故障码字段为 fault_code
            - 数据时间范围 2025-01-01 至 2026-10-31，"今年"指 2026 年，"去年"指 2025 年
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final AppProperties props;

    public String describe() {
        String cached = redis.opsForValue().get(CacheKeys.SCHEMA_DESC);
        if (cached != null) {
            return cached;
        }
        MapSqlParameterSource params = new MapSqlParameterSource("tables", props.insight().allowedTables());
        List<Map<String, Object>> tables = jdbc.queryForList("""
                SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN (:tables)
                """, params);
        List<Map<String, Object>> columns = jdbc.queryForList("""
                SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME IN (:tables)
                ORDER BY TABLE_NAME, ORDINAL_POSITION
                """, params);

        Map<String, StringBuilder> byTable = new LinkedHashMap<>();
        for (Map<String, Object> t : tables) {
            byTable.put((String) t.get("TABLE_NAME"),
                    new StringBuilder("表 %s（%s）:\n".formatted(t.get("TABLE_NAME"), t.get("TABLE_COMMENT"))));
        }
        for (Map<String, Object> c : columns) {
            StringBuilder sb = byTable.get((String) c.get("TABLE_NAME"));
            if (sb != null) {
                sb.append("  - %s %s %s\n".formatted(c.get("COLUMN_NAME"), c.get("COLUMN_TYPE"), c.get("COLUMN_COMMENT")));
            }
        }
        StringBuilder all = new StringBuilder();
        byTable.values().forEach(sb -> all.append(sb).append('\n'));
        all.append("""
                表关系：fact_* 表的 dealer_id 关联 dim_dealer.id，model_id 关联 dim_vehicle_model.id
                """).append(BUSINESS_RULES);

        String desc = all.toString();
        redis.opsForValue().set(CacheKeys.SCHEMA_DESC, desc, Duration.ofHours(1));
        return desc;
    }
}
