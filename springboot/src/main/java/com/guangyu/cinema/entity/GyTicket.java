package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 电子票（一单一票，二维码闸机核验） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_ticket")
public class GyTicket extends BaseEntity {

    private String ticketNo;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long scheduleId;
    private Long movieId;
    private Long hallId;
    private String seatInfo;
    private Integer seatCount;
    private BigDecimal amount;
    private String qrToken;
    /** 0 未核验 1 已核验 2 已作废 */
    private Integer status;
    private LocalDateTime checkTime;
    private Long checkOperator;
}
