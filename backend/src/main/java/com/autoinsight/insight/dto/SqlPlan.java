package com.autoinsight.insight.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 大模型的结构化输出。Spring AI 的 BeanOutputConverter 会根据该 record 自动生成 JSON Schema
 * 拼进提示词，并把模型返回的 JSON 反序列化成对象，省去手写解析。
 */
public record SqlPlan(
        @JsonPropertyDescription("可直接在 MySQL 8 执行的单条 SELECT 语句")
        String sql,
        @JsonPropertyDescription("推荐图表类型：line（时间趋势）/ bar（分类对比）/ pie（占比，类别不超过 8 个）/ table（明细或无法图表化）")
        String chartType,
        @JsonPropertyDescription("x 轴或分类字段，必须是 SQL 结果中的列别名")
        String xField,
        @JsonPropertyDescription("数值字段列表，必须是 SQL 结果中的列别名")
        List<String> yFields,
        @JsonPropertyDescription("图表标题，中文，简短")
        String title,
        @JsonPropertyDescription("用一句话向业务人员解释这条查询统计了什么")
        String explanation) {
}
