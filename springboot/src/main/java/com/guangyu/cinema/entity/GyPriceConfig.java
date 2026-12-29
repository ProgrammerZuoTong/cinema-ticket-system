package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/** 价格策略（分区系数 + 特殊座位系数，单行配置） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_price_config")
public class GyPriceConfig extends BaseEntity {

    private String name;
    private BigDecimal frontRatio;
    private BigDecimal middleRatio;
    private BigDecimal backRatio;
    private BigDecimal coupleRatio;
    private BigDecimal vipRatio;
    private BigDecimal frontPercent;
    private BigDecimal backPercent;
    /** 1 启用 0 关闭（关闭后统一按排片票价） */
    private Integer enabled;
}
