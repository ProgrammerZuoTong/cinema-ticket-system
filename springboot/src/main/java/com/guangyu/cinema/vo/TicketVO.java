package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 电子票信息 */
@Data
public class TicketVO {
    private Long id;
    private String ticketNo;
    private Long orderId;
    private String orderNo;
    private Long userId;
    private Long scheduleId;
    private Long movieId;
    private String movieTitle;
    private String moviePoster;
    private String venueName;
    private String venueAddress;
    private String hallName;
    private String hallType;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String seatInfo;
    private List<String> seats;
    private Integer seatCount;
    private BigDecimal amount;
    /** 0 未核验 1 已核验 2 已作废 */
    private Integer status;
    private String statusText;
    private LocalDateTime checkTime;
    private LocalDateTime createTime;
    /** 二维码内容（含订单号与核验令牌） */
    private String qrContent;
    /** 二维码 PNG base64（data:image/png;base64,...） */
    private String qrImage;
    private String message;
}
