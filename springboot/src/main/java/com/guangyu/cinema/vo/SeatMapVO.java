package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 选座页数据 */
@Data
public class SeatMapVO {
    private Long scheduleId;
    private Long movieId;
    private String movieTitle;
    private String moviePoster;
    private Long venueId;
    private String venueName;
    private String venueAddress;
    private Long hallId;
    private String hallName;
    private String hallType;
    private String version;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private BigDecimal price;
    private Integer rows;
    private Integer cols;
    private List<SeatItem> seats;

    @Data
    public static class SeatItem {
        private Long id;
        private Integer rowNum;
        private Integer colNum;
        private String rowLabel;
        private Integer seatType;
        /** 该座位单价（含分区与座位类型） */
        private BigDecimal price;
        /** 价格分区：front / middle / back */
        private String zone;
        private String zoneLabel;
        /** 0 可售 1 锁定 2 已售 */
        private Integer status;
    }
}
