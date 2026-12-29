package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.dto.order.CreateOrderDTO;
import com.guangyu.cinema.dto.order.OrderQueryDTO;
import com.guangyu.cinema.service.OrderService;
import com.guangyu.cinema.service.ScheduleService;
import com.guangyu.cinema.vo.OrderVO;
import com.guangyu.cinema.vo.SeatMapVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台-订单")
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final ScheduleService scheduleService;

    public OrderController(OrderService orderService, ScheduleService scheduleService) {
        this.orderService = orderService;
        this.scheduleService = scheduleService;
    }

    @Operation(summary = "选座页座位图")
    @GetMapping("/seat-map/{scheduleId}")
    public Result<SeatMapVO> seatMap(@PathVariable Long scheduleId) {
        return Result.ok(scheduleService.getSeatMap(scheduleId));
    }

    @Operation(summary = "选座下单（锁座）")
    @PostMapping
    public Result<OrderVO> create(@RequestBody CreateOrderDTO dto) {
        return Result.ok("下单成功", orderService.createOrder(UserContext.getUserId(), dto));
    }

    @Operation(summary = "我的订单")
    @GetMapping("/my")
    public Result<PageResult<OrderVO>> my(OrderQueryDTO query) {
        return Result.ok(orderService.myOrders(UserContext.getUserId(), query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable String orderNo) {
        return Result.ok(orderService.getDetail(orderNo, UserContext.getUserId(), false));
    }

    @Operation(summary = "取消待支付订单")
    @PostMapping("/{orderNo}/cancel")
    public Result<OrderVO> cancel(@PathVariable String orderNo) {
        return Result.ok("订单已取消", orderService.cancelPending(orderNo, UserContext.getUserId()));
    }

    @Operation(summary = "退票（开场前 30 分钟可退）")
    @PostMapping("/{orderNo}/refund")
    public Result<OrderVO> refund(@PathVariable String orderNo) {
        return Result.ok("退票成功", orderService.refund(orderNo, UserContext.getUserId()));
    }
}
