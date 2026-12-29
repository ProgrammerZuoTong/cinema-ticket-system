package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 订单视图对象 */
@Data
public class OrderVO {
    private Long id;
    private String orderNo;
    private Long userId;
    private String username;
    private String nickname;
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
    private String seatInfo;
    private List<String> seats;
    private Integer ticketCount;
    private BigDecimal totalAmount;
    private Integer status;
    private String statusText;
    private String payMethod;
    private LocalDateTime payTime;
    private LocalDateTime refundTime;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
    /** 待支付订单剩余秒数 */
    private Long remainingSeconds;
    /** 是否已评价 */
    private Boolean commented;
    /** 当前用户在此影片已评价条数 */
    private Long commentCount;
    /** 每人每部影片最多评价条数 */
    private Integer commentMax;
    /** 是否可退票（已支付且距开场超过 30 分钟） */
    private Boolean canRefund;
    /** 是否可评价（已完成且未评价） */
    private Boolean canComment;
    /** 是否已出票 */
    private Boolean ticketed;
    private String ticketNo;
    /** 票据状态：0 未核验 1 已核验 2 已作废 */
    private Integer ticketStatus;
}
