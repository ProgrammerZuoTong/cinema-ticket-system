package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 影院门店（城市 / 行政区 / 商圈 / 地址）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_venue")
public class GyVenue extends BaseEntity {

    private String name;

    /** 城市编码，如 shanghai */
    private String cityCode;

    private String cityName;

    /** 城市拼音首字母，用于城市选择器分组 */
    private String cityInitial;

    /** 行政区，如 静安区 */
    private String district;

    /** 商圈，如 南京西路 */
    private String businessArea;

    private String address;

    /** 地铁 / 交通指引 */
    private String subway;

    private String phone;

    private String openHours;

    /** 设施标签，逗号分隔 */
    private String tags;

    private Integer sort;

    /** 1 营业 0 停业 */
    private Integer status;
}
