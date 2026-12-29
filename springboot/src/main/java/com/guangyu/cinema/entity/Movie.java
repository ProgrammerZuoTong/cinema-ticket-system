package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.LogicDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 电影
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_movie")
public class Movie extends LogicDeleteEntity {

    private String title;

    /** 外文名 / 副标题 */
    private String originalTitle;

    private String director;

    /** 主演（逗号分隔） */
    private String actors;

    /** 分类（逗号分隔，存储分类名称） */
    private String category;

    /** 片长（分钟） */
    private Integer duration;

    private String language;

    private String region;

    private LocalDate releaseDate;

    private BigDecimal score;

    /** 热度 */
    private Integer heat;

    private String poster;

    private String description;

    /** 1 正在上映 0 即将上映 */
    private Integer status;

    /** 评价数量（非数据库字段） */
    @TableField(exist = false)
    private Integer commentCount;
}
