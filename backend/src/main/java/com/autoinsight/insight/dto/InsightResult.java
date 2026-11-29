package com.autoinsight.insight.dto;

import java.util.List;
import java.util.Map;

public record InsightResult(
        String question,
        String sql,
        String explanation,
        List<String> columns,
        List<Map<String, Object>> rows,
        ChartSpec chart,
        boolean fromCache,
        long costMs) {

    public InsightResult withCache(boolean fromCache, long costMs) {
        return new InsightResult(question, sql, explanation, columns, rows, chart, fromCache, costMs);
    }
}
