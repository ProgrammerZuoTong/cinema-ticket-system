package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CommentVO {
    private Long id;
    private Long userId;
    private String nickname;
    private String avatar;
    private Long movieId;
    private Long orderId;
    /** 是否来自已完成的购票订单（true 购票观影 / false 仅标记看过） */
    private Boolean purchased;
    private String movieTitle;
    private String moviePoster;
    private BigDecimal rating;
    private String content;
    private Integer status;
    private LocalDateTime createTime;
}
