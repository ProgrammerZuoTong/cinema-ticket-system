package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 电影评论
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_comment")
public class Comment extends BaseEntity {

    private Long userId;

    private Long movieId;

    private Long orderId;

    /** 评分 0-10 */
    private BigDecimal rating;

    private String content;

    /** 1 显示 0 隐藏 */
    private Integer status;

    @TableLogic
    private Integer isDeleted;
}
