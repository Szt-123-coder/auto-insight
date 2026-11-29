package com.autoinsight.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 经营看板：KPI 卡片 + 若干固定图表的数据。
 */
public record DashboardOverview(
        Kpi kpi,
        List<Map<String, Object>> monthlyTrend,
        List<Map<String, Object>> regionShare,
        List<Map<String, Object>> energyMix,
        List<Map<String, Object>> inventoryByRegion,
        List<Map<String, Object>> topFaultCodes) {

    /**
     * @param salesQty        年度销量（台）
     * @param salesAmount     年度销售额（万元）
     * @param nevRatio        新能源渗透率（%）
     * @param stockQty        最新月末库存（台）
     * @param serviceOrders   年度维修 + 索赔工单数
     */
    public record Kpi(long salesQty, BigDecimal salesAmount, BigDecimal nevRatio, long stockQty, long serviceOrders) {
    }
}
