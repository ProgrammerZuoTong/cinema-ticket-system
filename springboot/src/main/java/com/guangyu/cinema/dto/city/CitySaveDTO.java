package com.guangyu.cinema.dto.city;

import lombok.Data;

/** 后台城市新增/编辑入参 */
@Data
public class CitySaveDTO {
    private Long id;
    private String code;
    private String name;
    private String initial;
    private Integer sort;
}
