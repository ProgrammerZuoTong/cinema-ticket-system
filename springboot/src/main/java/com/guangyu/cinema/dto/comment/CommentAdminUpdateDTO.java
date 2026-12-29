package com.guangyu.cinema.dto.comment;

import lombok.Data;

import java.math.BigDecimal;

/** 后台编辑评价入参（字段为空表示不修改） */
@Data
public class CommentAdminUpdateDTO {
    private BigDecimal rating;
    private String content;
    /** 1 显示 0 隐藏 */
    private Integer status;
}
