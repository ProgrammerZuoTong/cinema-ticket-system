package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 城市（后台城市管理维护，门店归属到城市）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_city")
public class GyCity extends BaseEntity {

    /** 城市编码，如 zhengzhou */
    private String code;

    /** 城市名称，如 郑州 */
    private String name;

    /** 拼音首字母，用于城市选择器分组 */
    private String initial;

    /** 排序（升序） */
    private Integer sort;
}
