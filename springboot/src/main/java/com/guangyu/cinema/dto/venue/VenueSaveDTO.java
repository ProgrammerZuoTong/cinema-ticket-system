package com.guangyu.cinema.dto.venue;

import lombok.Data;

/** 后台-门店新增/编辑入参 */
@Data
public class VenueSaveDTO {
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
    /** 新增门店时是否自动初始化 1 个默认影厅（含座位） */
    private Boolean initHall;
    /** 默认影厅行数（initHall=true 时生效） */
    private Integer hallRows;
    /** 默认影厅列数（initHall=true 时生效） */
    private Integer hallCols;
}
