package com.guangyu.cinema.vo;

import lombok.Data;

import java.util.List;

/**
 * 城市（地区选择器：热门城市 + 拼音首字母分组 + 下辖行政区）
 */
@Data
public class CinemaRegionVO {
    private String code;
    private String name;
    /** 拼音首字母（A-Z） */
    private String initial;
    /** 是否热门城市 */
    private Boolean hot;
    private List<CinemaDistrictVO> districts;
}
