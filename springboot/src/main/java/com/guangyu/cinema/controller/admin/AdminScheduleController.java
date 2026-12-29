package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.schedule.ScheduleCreateDTO;
import com.guangyu.cinema.dto.schedule.ScheduleQueryDTO;
import com.guangyu.cinema.service.ScheduleService;
import com.guangyu.cinema.vo.ScheduleAdminVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-排片管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/schedules")
public class AdminScheduleController {

    private final ScheduleService scheduleService;

    public AdminScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @Operation(summary = "排片分页列表（日期范围 / 状态筛选）")
    @GetMapping
    public Result<PageResult<ScheduleAdminVO>> page(ScheduleQueryDTO query) {
        return Result.ok(scheduleService.adminPage(query));
    }

    @Operation(summary = "新增排片（自动检测时间段冲突）")
    @PostMapping
    @GyAudit(module = "排片管理", action = "新增排片")
    public Result<ScheduleAdminVO> create(@RequestBody ScheduleCreateDTO dto) {
        return Result.ok("排片成功", scheduleService.create(dto));
    }

    @Operation(summary = "取消排片")
    @PutMapping("/{id}/cancel")
    @GyAudit(module = "排片管理", action = "取消排片")
    public Result<Void> cancel(@PathVariable Long id) {
        scheduleService.cancel(id);
        return Result.ok("排片已取消", null);
    }
}
