package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.audit.GyAuditLogQueryDTO;
import com.guangyu.cinema.service.GyAuditLogService;
import com.guangyu.cinema.vo.GyAuditLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-操作日志")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/audit-logs")
public class GyAuditLogController {

    private final GyAuditLogService gyAuditLogService;

    public GyAuditLogController(GyAuditLogService gyAuditLogService) {
        this.gyAuditLogService = gyAuditLogService;
    }

    @Operation(summary = "操作日志分页（模块 / 关键词 / 日期范围）")
    @GetMapping
    public Result<PageResult<GyAuditLogVO>> page(GyAuditLogQueryDTO query) {
        return Result.ok(gyAuditLogService.page(query));
    }
}
