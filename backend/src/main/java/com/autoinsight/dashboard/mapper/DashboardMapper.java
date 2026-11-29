package com.autoinsight.dashboard.mapper;

import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DashboardMapper {

    Map<String, Object> salesKpi(@Param("start") LocalDate start, @Param("end") LocalDate end);

    long latestStockQty();

    long serviceOrderCount(@Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Map<String, Object>> monthlyTrend(@Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Map<String, Object>> regionShare(@Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Map<String, Object>> energyMix(@Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Map<String, Object>> inventoryByRegion();

    List<Map<String, Object>> topFaultCodes(@Param("start") LocalDate start, @Param("end") LocalDate end,
                                            @Param("limit") int limit);
}
