package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 我的片单列表项（想看 / 看过）
 */
@Data
public class GyWatchlistVO {
    private Long id;
    private Long movieId;
    private String title;
    private String originalTitle;
    private String poster;
    private String category;
    private Integer duration;
    private BigDecimal score;
    private LocalDate releaseDate;
    /** 影片状态：1 正在上映 0 即将上映 */
    private Integer movieStatus;
    /** 标记类型：1 想看 2 看过 */
    private Integer markType;
    /** 标记时间 */
    private LocalDateTime watchTime;
    /** 当前用户是否已评价该片（看过片单用于展示“写评价 / 已评价”） */
    private Boolean commented;
    /** 当前用户的评分 */
    private BigDecimal myRating;
}
