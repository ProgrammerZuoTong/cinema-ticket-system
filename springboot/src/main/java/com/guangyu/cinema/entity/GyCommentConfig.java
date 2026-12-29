package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 评价规则配置（单行：每人每部影片最多评价条数） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_comment_config")
public class GyCommentConfig extends BaseEntity {

    /** 同一用户同一影片最多评价条数（含追评），1-10 */
    private Integer maxPerMovie;
}
