package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 前台场次信息 */
@Data
public class ScheduleVO {
    private Long id;
    private Long movieId;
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
    private Integer remainSeats;
    private Integer status;
}
