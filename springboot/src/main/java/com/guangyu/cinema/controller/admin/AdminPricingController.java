package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.entity.GyPriceConfig;
import com.guangyu.cinema.service.PricingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-价格策略")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/pricing")
public class AdminPricingController {

    private final PricingService pricingService;

    public AdminPricingController(PricingService pricingService) {
        this.pricingService = pricingService;
    }

    @Operation(summary = "查询价格策略")
    @GetMapping
    public Result<GyPriceConfig> get() {
        return Result.ok(pricingService.current());
    }

    @Operation(summary = "保存价格策略（分区系数 / 特殊座位系数 / 前后排占比）")
    @PutMapping
    @GyAudit(module = "价格策略", action = "保存价格策略")
    public Result<GyPriceConfig> update(@RequestBody GyPriceConfig config) {
        return Result.ok("保存成功", pricingService.update(config));
    }
}
