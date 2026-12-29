package com.guangyu.cinema.vo;

import lombok.Data;

/** 后台门店管理列表项 */
@Data
public class VenueManageVO {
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
    private String tags;
    private Integer sort;
    private Integer status;
    private Integer hallCount;
}
