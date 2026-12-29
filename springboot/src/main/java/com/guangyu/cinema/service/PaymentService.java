package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guangyu.cinema.common.enums.OrderStatus;
import com.guangyu.cinema.common.enums.PayMethod;
import com.guangyu.cinema.common.enums.PaymentStatus;
import com.guangyu.cinema.common.enums.ScheduleStatus;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.common.exception.ErrorCode;
import com.guangyu.cinema.dto.order.PayDTO;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.OrderSeat;
import com.guangyu.cinema.entity.Payment;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.OrderSeatMapper;
import com.guangyu.cinema.mapper.PaymentMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.ScheduleSeatMapper;
import com.guangyu.cinema.utils.OrderNoGenerator;
import com.guangyu.cinema.vo.OrderVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 支付服务：模拟支付宝 / 微信支付
 */
@Service
public class PaymentService {

    private final OrderMapper orderMapper;
    private final OrderSeatMapper orderSeatMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;
    private final PaymentMapper paymentMapper;
    private final ScheduleMapper scheduleMapper;
    private final HallMapper hallMapper;
    private final GyVenueMapper venueMapper;
    private final OrderService orderService;

    public PaymentService(OrderMapper orderMapper, OrderSeatMapper orderSeatMapper,
                          ScheduleSeatMapper scheduleSeatMapper, PaymentMapper paymentMapper,
                          ScheduleMapper scheduleMapper, HallMapper hallMapper,
                          GyVenueMapper venueMapper,
                          OrderService orderService) {
        this.orderMapper = orderMapper;
        this.orderSeatMapper = orderSeatMapper;
        this.scheduleSeatMapper = scheduleSeatMapper;
        this.paymentMapper = paymentMapper;
        this.scheduleMapper = scheduleMapper;
        this.hallMapper = hallMapper;
        this.venueMapper = venueMapper;
        this.orderService = orderService;
    }

    /**
     * 支付订单：锁定座位 1 -> 已售 2，写入支付流水
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO pay(Long userId, PayDTO dto) {
        if (dto == null || dto.getOrderNo() == null || dto.getOrderNo().isBlank()) {
            throw new BusinessException("订单号不能为空");
        }
        PayMethod payMethod;
        try {
            payMethod = PayMethod.valueOf(dto.getPayMethod() == null ? "" : dto.getPayMethod().trim().toUpperCase());
        } catch (Exception e) {
            throw new BusinessException("请选择支付方式");
        }
        Order order = orderService.getByOrderNo(dto.getOrderNo());
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "无权支付该订单");
        }
        if (!Objects.equals(order.getStatus(), OrderStatus.PENDING.getCode())) {
            throw new BusinessException("订单状态异常，无法支付");
        }
        LocalDateTime now = LocalDateTime.now();
        if (order.getExpireTime() != null && !order.getExpireTime().isAfter(now)) {
            throw new BusinessException("订单已超时取消，请重新选座下单");
        }
        Schedule schedule = scheduleMapper.selectById(order.getScheduleId());
        if (schedule == null || schedule.getStatus() == null
                || !Objects.equals(schedule.getStatus(), ScheduleStatus.ON_SALE.getCode())
                || schedule.getStartTime() == null || !schedule.getStartTime().isAfter(now)) {
            throw new BusinessException("场次已开场或已取消，无法支付");
        }
        Hall hall = hallMapper.selectById(schedule.getHallId());
        GyVenue venue = hall == null || hall.getVenueId() == null ? null : venueMapper.selectById(hall.getVenueId());
        if (hall == null || hall.getStatus() == null || hall.getStatus() != 1
                || venue == null || venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("场次所属门店或影厅已停业，无法支付");
        }
        List<OrderSeat> orderSeats = orderSeatMapper.selectList(new LambdaQueryWrapper<OrderSeat>().eq(OrderSeat::getOrderId, order.getId()));
        if (orderSeats.isEmpty()) {
            throw new BusinessException("订单座位信息异常，无法支付");
        }
        for (OrderSeat os : orderSeats) {
            int rows = scheduleSeatMapper.casUpdate(os.getScheduleSeatId(), 1, 2);
            if (rows != 1) {
                throw new BusinessException("座位锁定已失效，支付失败，请重新选座");
            }
        }
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PENDING.getCode())
                .set(Order::getStatus, OrderStatus.PAID.getCode())
                .set(Order::getPayMethod, payMethod.name())
                .set(Order::getPayTime, now)
                .set(Order::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("订单状态已变化，无法支付");
        }

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setPaymentNo(OrderNoGenerator.paymentNo());
        payment.setMethod(payMethod.name());
        payment.setAmount(order.getTotalAmount());
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        payment.setPayTime(now);
        payment.setCreateTime(now);
        paymentMapper.insert(payment);

        return orderService.buildOrderVO(orderMapper.selectById(order.getId()));
    }

    /**
     * 查询订单支付记录
     */
    public Payment getByOrderNo(String orderNo, Long userId, boolean admin) {
        Order order = orderService.getByOrderNo(orderNo);
        if (!admin && !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "无权查看该订单");
        }
        return paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, order.getId()).orderByDesc(Payment::getId).last("LIMIT 1"));
    }
}
