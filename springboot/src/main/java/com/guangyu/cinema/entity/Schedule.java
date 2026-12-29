package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 排片（场次）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_schedule")
public class Schedule extends BaseEntity {

    private Long movieId;

    private Long hallId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 放映版本：普通 / IMAX / 3D / 4DX */
    private String version;

    private BigDecimal price;

    /** 1 可售 0 已取消 2 已结束 */
    private Integer status;
}
