package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 电影分类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_category")
public class Category extends BaseEntity {

    private String name;

    private Integer sort;
}
