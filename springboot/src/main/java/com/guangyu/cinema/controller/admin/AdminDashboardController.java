package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.service.DashboardService;
import com.guangyu.cinema.vo.DashboardVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-数据看板")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/dashboard")
public class AdminDashboardController {

    private final DashboardService dashboardService;

    public AdminDashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "看板总览（统计卡片 + 票房趋势 + 上座率 + 票房排行）")
    @GetMapping("/overview")
    public Result<DashboardVO> overview() {
        return Result.ok(dashboardService.overview());
    }
}
