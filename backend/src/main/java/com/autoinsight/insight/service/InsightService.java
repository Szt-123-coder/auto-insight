package com.autoinsight.insight.service;

import com.autoinsight.common.BizException;
import com.autoinsight.common.ErrorCode;
import com.autoinsight.config.AppProperties;
import com.autoinsight.infra.CacheKeys;
import com.autoinsight.infra.RedisRateLimiter;
import com.autoinsight.insight.dto.ChartSpec;
import com.autoinsight.insight.dto.InsightResult;
import com.autoinsight.insight.dto.SqlPlan;
import com.autoinsight.insight.entity.QueryLog;
import com.autoinsight.insight.mapper.QueryLogMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.jdbc.support.rowset.SqlRowSetMetaData;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executor;

/**
 * 自然语言查数：问题 → (大模型) SQL + 图表建议 → 安全校验 → 只读执行 → 结构化结果。
 */
@Slf4j
@Service
public class InsightService {

    private static final String SYSTEM_PROMPT = """
            你是汽车经销商经营分析的 SQL 专家。根据用户的问题，基于下面的 MySQL 8 表结构写出一条 SELECT 查询，并给出图表建议。
            规则：
            1. 只能使用给出的表和字段，禁止编造字段；只写一条 SELECT（可用 WITH）。
            2. 所有输出列都要起简短的中文别名，例如 SUM(quantity) AS 销量。
            3. 时间趋势按月统计时用 DATE_FORMAT(sale_date, '%%Y-%%m') AS 月份，并按月份升序。
            4. 排名类问题使用 ORDER BY ... DESC 并加 LIMIT。
            5. 金额保留两位小数。

            %s
            """;

    private final ChatClient chatClient;
    private final SchemaProvider schemaProvider;
    private final JdbcTemplate readOnlyJdbc;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisRateLimiter rateLimiter;
    private final QueryLogMapper queryLogMapper;
    private final ObjectMapper objectMapper;
    private final Executor bizExecutor;
    private final AppProperties props;
    private final SqlGuard sqlGuard;

    public InsightService(ChatClient.Builder chatClientBuilder,
                          SchemaProvider schemaProvider,
                          DataSource dataSource,
                          RedisTemplate<String, Object> redisTemplate,
                          RedisRateLimiter rateLimiter,
                          QueryLogMapper queryLogMapper,
                          ObjectMapper objectMapper,
                          @org.springframework.beans.factory.annotation.Qualifier("bizExecutor") Executor bizExecutor,
                          AppProperties props) {
        // 查数场景需要稳定输出，不复用通用问答的 ChatClient（那个带了聊天的 system prompt）
        this.chatClient = chatClientBuilder.build();
        this.schemaProvider = schemaProvider;
        this.redisTemplate = redisTemplate;
        this.rateLimiter = rateLimiter;
        this.queryLogMapper = queryLogMapper;
        this.objectMapper = objectMapper;
        this.bizExecutor = bizExecutor;
        this.props = props;
        this.sqlGuard = new SqlGuard(new HashSet<>(props.insight().allowedTables()), props.insight().maxRows());

        // 独立的 JdbcTemplate：设置查询超时和最大行数，生产环境应再配一个只读账号的数据源
        this.readOnlyJdbc = new JdbcTemplate(dataSource);
        this.readOnlyJdbc.setQueryTimeout(props.insight().queryTimeoutSeconds());
        this.readOnlyJdbc.setMaxRows(props.insight().maxRows());
    }

    public InsightResult query(Long userId, String question) {
        long start = System.currentTimeMillis();
        String normalized = question.trim();
        String cacheKey = CacheKeys.insightResult(
                DigestUtils.md5DigestAsHex(normalized.getBytes(StandardCharsets.UTF_8)));

        // 1. 缓存：相同问题直接返回，省一次模型调用（通常 2~5 秒）和一次聚合查询
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            InsightResult hit = objectMapper.convertValue(cached, InsightResult.class)
                    .withCache(true, System.currentTimeMillis() - start);
            saveLog(userId, normalized, hit, true, null, start);
            return hit;
        }

        rateLimiter.check("insight:" + userId, 10, 60);

        SqlPlan plan = null;
        try {
            // 2. 让模型生成 SQL + 图表建议（结构化输出）
            plan = chatClient.prompt()
                    .system(SYSTEM_PROMPT.formatted(schemaProvider.describe()))
                    .user(normalized)
                    .call()
                    .entity(SqlPlan.class);
            if (plan == null) {
                throw new BizException(ErrorCode.AI_SERVICE_ERROR, "模型未返回有效结果");
            }

            // 3. 安全校验 + 改写
            String safeSql = sqlGuard.check(plan.sql());

            // 4. 执行
            List<String> columns = new ArrayList<>();
            List<Map<String, Object>> rows = execute(safeSql, columns);

            InsightResult result = new InsightResult(normalized, safeSql, plan.explanation(), columns, rows,
                    buildChart(plan, columns, rows), false, System.currentTimeMillis() - start);

            // 5. 写缓存（空结果也缓存，但时间更短，防止缓存穿透）
            Duration ttl = rows.isEmpty() ? Duration.ofMinutes(1) : Duration.ofMinutes(props.insight().cacheTtlMinutes());
            redisTemplate.opsForValue().set(cacheKey, result, ttl);
            saveLog(userId, normalized, result, false, null, start);
            return result;
        } catch (BizException e) {
            saveFailLog(userId, normalized, plan, e.getMessage(), start);
            throw e;
        } catch (Exception e) {
            log.error("自然语言查数失败: {}", normalized, e);
            saveFailLog(userId, normalized, plan, e.getMessage(), start);
            throw new BizException(ErrorCode.AI_SERVICE_ERROR);
        }
    }

    public List<QueryLog> history(Long userId) {
        return queryLogMapper.selectRecentByUser(userId, 20);
    }

    private List<Map<String, Object>> execute(String sql, List<String> columnsOut) {
        try {
            SqlRowSet rs = readOnlyJdbc.queryForRowSet(sql);
            SqlRowSetMetaData meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                columnsOut.add(meta.getColumnLabel(i));
            }
            List<Map<String, Object>> rows = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> row = new LinkedHashMap<>();
                for (String col : columnsOut) {
                    Object v = rs.getObject(col);
                    // 日期类型转字符串，避免前端拿到时间戳；BigDecimal 保持数值
                    row.put(col, v instanceof java.util.Date || v instanceof java.time.temporal.Temporal ? v.toString() : v);
                }
                rows.add(row);
            }
            return rows;
        } catch (DataAccessException e) {
            throw new BizException(ErrorCode.SQL_EXEC_FAILED,
                    ErrorCode.SQL_EXEC_FAILED.getMessage() + "：" + e.getMostSpecificCause().getMessage());
        }
    }

    /** 模型给的字段名可能和真实列名对不上，这里做兜底校正 */
    private ChartSpec buildChart(SqlPlan plan, List<String> columns, List<Map<String, Object>> rows) {
        String type = Optional.ofNullable(plan.chartType()).orElse("table");
        if (rows.isEmpty() || columns.size() < 2) {
            return new ChartSpec("table", null, List.of(), plan.title());
        }
        String x = columns.contains(plan.xField()) ? plan.xField() : columns.get(0);
        List<String> ys = Optional.ofNullable(plan.yFields()).orElse(List.of()).stream()
                .filter(columns::contains).toList();
        if (ys.isEmpty()) {
            ys = columns.stream().filter(c -> !c.equals(x) && rows.get(0).get(c) instanceof Number).toList();
        }
        if (ys.isEmpty()) {
            type = "table";
        }
        if ("pie".equals(type) && rows.size() > 12) {
            type = "bar";
        }
        return new ChartSpec(type, x, ys, plan.title());
    }

    private void saveLog(Long userId, String question, InsightResult r, boolean fromCache, String error, long start) {
        QueryLog log = new QueryLog();
        log.setUserId(userId);
        log.setQuestion(question);
        log.setGeneratedSql(r.sql());
        log.setChartType(r.chart().type());
        log.setRowCount(r.rows().size());
        log.setSuccess(1);
        log.setErrorMsg(error);
        log.setFromCache(fromCache ? 1 : 0);
        log.setCostMs((int) (System.currentTimeMillis() - start));
        // 日志写入不影响主流程，异步执行
        bizExecutor.execute(() -> queryLogMapper.insert(log));
    }

    private void saveFailLog(Long userId, String question, SqlPlan plan, String error, long start) {
        QueryLog log = new QueryLog();
        log.setUserId(userId);
        log.setQuestion(question);
        log.setGeneratedSql(plan == null ? null : plan.sql());
        log.setSuccess(0);
        log.setFromCache(0);
        log.setErrorMsg(error == null ? null : error.substring(0, Math.min(error.length(), 500)));
        log.setCostMs((int) (System.currentTimeMillis() - start));
        bizExecutor.execute(() -> queryLogMapper.insert(log));
    }
}
