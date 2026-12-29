package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.venue.VenueSaveDTO;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.service.VenueManageService;
import com.guangyu.cinema.vo.VenueManageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "后台-门店管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/venues")
public class AdminVenueController {

    private final VenueManageService venueManageService;

    public AdminVenueController(VenueManageService venueManageService) {
        this.venueManageService = venueManageService;
    }

    @Operation(summary = "门店列表（可按城市筛选）")
    @GetMapping
    public Result<List<VenueManageVO>> list(@RequestParam(required = false) String cityCode) {
        return Result.ok(venueManageService.list(cityCode));
    }

    @Operation(summary = "城市选项（去重）")
    @GetMapping("/cities")
    public Result<List<Map<String, String>>> cities() {
        return Result.ok(venueManageService.cities());
    }

    @Operation(summary = "新增门店（可自动初始化影厅与座位）")
    @PostMapping
    @GyAudit(module = "门店管理", action = "新增门店")
    public Result<GyVenue> create(@RequestBody VenueSaveDTO dto) {
        return Result.ok("新增成功", venueManageService.create(dto));
    }

    @Operation(summary = "编辑门店")
    @PutMapping
    @GyAudit(module = "门店管理", action = "编辑门店")
    public Result<GyVenue> update(@RequestBody VenueSaveDTO dto) {
        return Result.ok("保存成功", venueManageService.update(dto));
    }

    @Operation(summary = "启用/停用门店")
    @PutMapping("/{id}/status")
    @GyAudit(module = "门店管理", action = "启停门店")
    public Result<Void> toggleStatus(@PathVariable Long id) {
        venueManageService.toggleStatus(id);
        return Result.ok("状态已更新", null);
    }

    @Operation(summary = "删除门店（需先清空影厅）")
    @DeleteMapping("/{id}")
    @GyAudit(module = "门店管理", action = "删除门店")
    public Result<Void> delete(@PathVariable Long id) {
        venueManageService.delete(id);
        return Result.ok("删除成功", null);
    }
}
