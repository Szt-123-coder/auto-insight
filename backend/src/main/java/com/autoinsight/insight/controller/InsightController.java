package com.autoinsight.insight.controller;

import com.autoinsight.common.Result;
import com.autoinsight.common.UserContext;
import com.autoinsight.insight.dto.InsightRequest;
import com.autoinsight.insight.dto.InsightResult;
import com.autoinsight.insight.entity.QueryLog;
import com.autoinsight.insight.service.InsightService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/insight")
@RequiredArgsConstructor
public class InsightController {

    private final InsightService insightService;

    /** 自然语言查数：返回 SQL、表格数据和图表配置 */
    @PostMapping("/query")
    public Result<InsightResult> query(@Valid @RequestBody InsightRequest request) {
        return Result.ok(insightService.query(UserContext.get(), request.question()));
    }

    /** 最近 20 条查询记录 */
    @GetMapping("/history")
    public Result<List<QueryLog>> history() {
        return Result.ok(insightService.history(UserContext.get()));
    }

    /** 推荐问题，前端展示为快捷标签 */
    @GetMapping("/suggestions")
    public Result<List<String>> suggestions() {
        return Result.ok(List.of(
                "2026 年每个月的销量和销售额趋势",
                "今年各大区销量占比",
                "今年销量最高的 5 家经销商",
                "各车型新能源和燃油的销量对比",
                "2026 年 10 月各大区库存和平均库龄",
                "今年故障工单最多的 5 个故障码",
                "各车系的平均优惠金额"));
    }
}
