package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.order.OrderQueryDTO;
import com.guangyu.cinema.service.OrderService;
import com.guangyu.cinema.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-订单管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "全部订单分页（订单号搜索 / 状态筛选）")
    @GetMapping
    public Result<PageResult<OrderVO>> page(OrderQueryDTO query) {
        return Result.ok(orderService.adminPage(query));
    }

    @Operation(summary = "订单详情")
    @GetMapping("/{orderNo}")
    public Result<OrderVO> detail(@PathVariable String orderNo) {
        return Result.ok(orderService.getDetail(orderNo, null, true));
    }
}
