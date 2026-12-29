package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.service.TicketService;
import com.guangyu.cinema.vo.TicketVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台-电子票")
@RestController
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @Operation(summary = "订单出票（幂等，返回二维码）")
    @PostMapping("/orders/{orderNo}/ticket")
    public Result<TicketVO> issue(@PathVariable String orderNo) {
        return Result.ok("出票成功", ticketService.issue(orderNo, UserContext.getUserId(), isAdmin()));
    }

    @Operation(summary = "查询订单电子票")
    @GetMapping("/orders/{orderNo}/ticket")
    public Result<TicketVO> get(@PathVariable String orderNo) {
        return Result.ok(ticketService.get(orderNo, UserContext.getUserId(), isAdmin()));
    }

    @Anonymous
    @Operation(summary = "扫码查看票据（公开，凭二维码令牌）")
    @GetMapping("/tickets/view")
    public Result<TicketVO> view(@RequestParam("token") String token) {
        return Result.ok(ticketService.viewByToken(token));
    }

    private boolean isAdmin() {
        return "ADMIN".equals(UserContext.getRole());
    }
}
