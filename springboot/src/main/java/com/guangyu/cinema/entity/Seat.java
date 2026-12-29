package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 座位模板（影厅座位配置）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_seat")
public class Seat extends BaseEntity {

    private Long hallId;

    private Integer rowNum;

    private Integer colNum;

    /** 1 普通 2 情侣 3 VIP 0 不可用 */
    private Integer seatType;
}
