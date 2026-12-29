package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 后台排片列表视图对象 */
@Data
public class ScheduleAdminVO {
    private Long id;
    private Long movieId;
    private String movieTitle;
    private String moviePoster;
    private Long venueId;
    private String venueName;
    private Long hallId;
    private String hallName;
    private String hallType;
    private String version;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal price;
    private Integer totalSeats;
    private Integer soldSeats;
    private Integer status;
    private String statusText;
    private LocalDateTime createTime;
}
