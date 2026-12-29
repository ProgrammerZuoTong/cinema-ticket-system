package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_orders")
public class Order extends BaseEntity {

    private String orderNo;

    private Long userId;

    private Long scheduleId;

    private Long movieId;

    private Long hallId;

    /** 座位描述，如：C排7座、C排6座 */
    private String seatInfo;

    private Integer ticketCount;

    private BigDecimal totalAmount;

    /** 0 待支付 1 已支付 2 已退票 3 已完成 4 已取消 */
    private Integer status;

    private String payMethod;

    private LocalDateTime payTime;

    private LocalDateTime refundTime;

    private LocalDateTime expireTime;
}
