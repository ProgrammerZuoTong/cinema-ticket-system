package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.ticket.TicketVerifyDTO;
import com.guangyu.cinema.service.TicketService;
import com.guangyu.cinema.vo.TicketVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-出票核验")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/tickets")
public class AdminTicketController {

    private final TicketService ticketService;

    public AdminTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @Operation(summary = "票据分页（可按状态/票号/订单号筛选）")
    @GetMapping
    public Result<PageResult<TicketVO>> page(@RequestParam(required = false) Long page,
                                             @RequestParam(required = false) Long size,
                                             @RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) String keyword) {
        return Result.ok(ticketService.adminPage(page, size, status, keyword));
    }

    @Operation(summary = "闸机核验（扫码令牌 / 票号）")
    @PostMapping("/verify")
    @GyAudit(module = "出票核验", action = "核验电子票")
    public Result<TicketVO> verify(@RequestBody TicketVerifyDTO dto) {
        return Result.ok(ticketService.verify(dto == null ? null : dto.getCode(), UserContext.getUserId()));
    }
}
