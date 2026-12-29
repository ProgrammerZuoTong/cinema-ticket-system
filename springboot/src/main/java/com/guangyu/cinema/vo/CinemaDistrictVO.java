package com.guangyu.cinema.vo;

import lombok.Data;

/**
 * 城市下的行政区（含商圈列表）
 */
@Data
public class CinemaDistrictVO {
    private String name;
    /** 该行政区下的商圈名称列表 */
    private java.util.List<String> areas;
}
