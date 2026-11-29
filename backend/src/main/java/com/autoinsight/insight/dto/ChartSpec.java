package com.autoinsight.insight.dto;

import java.util.List;

/** 前端渲染图表所需的最小信息，具体 ECharts option 由前端 ChartView 组件生成 */
public record ChartSpec(String type, String xField, List<String> yFields, String title) {
}
