package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单座位
 */
@Data
@TableName("gy_order_seat")
public class OrderSeat {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long scheduleSeatId;

    private Integer rowNum;

    private Integer colNum;

    private String seatLabel;

    /** 座位类型：1 普通 2 情侣 3 VIP */
    private Integer seatType;

    /** 该座位实际单价（含分区与座位类型） */
    private java.math.BigDecimal price;

    /** 价格分区：front / middle / back */
    private String zone;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
