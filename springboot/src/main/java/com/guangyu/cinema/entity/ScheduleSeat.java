package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 场次座位
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_schedule_seat")
public class ScheduleSeat extends BaseEntity {

    private Long scheduleId;

    private Integer rowNum;

    private Integer colNum;

    /** 1 普通 2 情侣 3 VIP */
    private Integer seatType;

    /** 0 可售 1 锁定 2 已售 */
    private Integer status;

    /** 乐观锁版本号 */
    @Version
    private Integer version;
}
