package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 榜单条目（票房榜 / 口碑榜 / 期待榜）
 */
@Data
public class GyBoardItemVO {
    private Long movieId;
    private String title;
    private String poster;
    private String category;
    private Integer duration;
    private BigDecimal score;
    private LocalDate releaseDate;
    private Integer status;
    /** 累计票房（已支付/已完成订单金额） */
    private BigDecimal boxOffice;
    /** 想看人数 */
    private Long wantCount;
    private Integer heat;
}
