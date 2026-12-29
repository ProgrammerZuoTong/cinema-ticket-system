package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 影院排片表条目（跨影片，按影厅展示）
 */
@Data
public class CinemaScheduleVO {
    private Long id;
    private Long movieId;
    private String movieTitle;
    private String moviePoster;
    private Integer duration;
    private Long venueId;
    private Long hallId;
    private String hallName;
    private String hallType;
    private String version;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal price;
    private Integer totalSeats;
    private Integer remainSeats;
    /** 1 可售 2 已开场/已结束 */
    private Integer status;
}
