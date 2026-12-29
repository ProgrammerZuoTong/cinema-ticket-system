package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.dto.order.PayDTO;
import com.guangyu.cinema.entity.Payment;
import com.guangyu.cinema.service.PaymentService;
import com.guangyu.cinema.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台-支付")
@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "模拟支付")
    @PostMapping("/pay")
    public Result<OrderVO> pay(@RequestBody PayDTO dto) {
        return Result.ok("支付成功", paymentService.pay(UserContext.getUserId(), dto));
    }

    @Operation(summary = "查询订单支付记录")
    @GetMapping("/{orderNo}")
    public Result<Payment> detail(@PathVariable String orderNo) {
        return Result.ok(paymentService.getByOrderNo(orderNo, UserContext.getUserId(), false));
    }
}
