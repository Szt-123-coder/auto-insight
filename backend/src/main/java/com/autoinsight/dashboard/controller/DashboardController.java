package com.autoinsight.dashboard.controller;

import com.autoinsight.common.Result;
import com.autoinsight.dashboard.dto.DashboardOverview;
import com.autoinsight.dashboard.service.DashboardService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    public Result<DashboardOverview> overview(@RequestParam(defaultValue = "2026") @Min(2020) @Max(2100) int year) {
        return Result.ok(dashboardService.overview(year));
    }
}
