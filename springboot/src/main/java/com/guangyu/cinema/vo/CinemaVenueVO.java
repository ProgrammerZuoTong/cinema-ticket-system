package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 影院门店（地区 + 地址 + 今日排片概览）
 */
@Data
public class CinemaVenueVO {
    private Long id;
    private String name;
    private String cityCode;
    private String cityName;
    private String cityInitial;
    private String district;
    private String businessArea;
    private String address;
    private String subway;
    private String phone;
    private String openHours;
    private List<String> tags;
    /** 营业影厅数 */
    private Integer hallCount;
    /** 今日仍可购票的场次数 */
    private Integer todayShows;
    /** 今日可售场次最低票价 */
    private BigDecimal minPrice;
}
