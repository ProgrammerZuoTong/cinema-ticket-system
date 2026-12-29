package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.hall.HallSaveDTO;
import com.guangyu.cinema.dto.hall.SeatConfigDTO;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.service.HallService;
import com.guangyu.cinema.vo.SeatConfigVO;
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

@Tag(name = "后台-影厅管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/halls")
public class AdminHallController {

    private final HallService hallService;

    public AdminHallController(HallService hallService) {
        this.hallService = hallService;
    }

    @Operation(summary = "影厅列表（venueId 可选，按门店筛选）")
    @GetMapping
    public Result<List<Hall>> list(@RequestParam(required = false) Long venueId) {
        return Result.ok(hallService.list(venueId));
    }

    @Operation(summary = "新增影厅（自动生成座位模板）")
    @PostMapping
    @GyAudit(module = "影厅管理", action = "新增影厅")
    public Result<Hall> create(@RequestBody HallSaveDTO dto) {
        return Result.ok("新增成功", hallService.create(dto));
    }

    @Operation(summary = "删除影厅")
    @DeleteMapping("/{id}")
    @GyAudit(module = "影厅管理", action = "删除影厅")
    public Result<Void> delete(@PathVariable Long id) {
        hallService.delete(id);
        return Result.ok("删除成功", null);
    }

    @Operation(summary = "获取影厅座位配置")
    @GetMapping("/{id}/seats")
    public Result<SeatConfigVO> seatConfig(@PathVariable Long id) {
        return Result.ok(hallService.getSeatConfig(id));
    }

    @Operation(summary = "保存影厅座位配置")
    @PutMapping("/{id}/seats")
    @GyAudit(module = "影厅管理", action = "保存座位配置")
    public Result<SeatConfigVO> saveSeatConfig(@PathVariable Long id, @RequestBody SeatConfigDTO dto) {
        return Result.ok("座位配置已保存", hallService.saveSeatConfig(id, dto));
    }
}
