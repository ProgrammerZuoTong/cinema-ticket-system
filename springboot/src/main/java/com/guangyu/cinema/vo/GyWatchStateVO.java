package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 影片想看 / 看过状态与人数，以及当前用户的评价资格
 */
@Data
public class GyWatchStateVO {
    /** 当前用户是否想看 */
    private Boolean watched;
    /** 当前用户是否看过 */
    private Boolean seen;
    /** 想看人数（mark_type=1） */
    private Long watchCount;
    /** 看过人数（mark_type=2） */
    private Long seenCount;
    /** 当前用户标记类型：0 未标记 1 想看 2 看过 */
    private Integer markType;
    /** 当前用户是否已评价 */
    private Boolean commented;
    /** 当前用户已评价条数 */
    private Long commentCount;
    /** 每人每部影片最多评价条数（含追评） */
    private Integer commentMax;
    /** 当前用户的评分（已评价时有值） */
    private BigDecimal myRating;
    /** 当前用户现在是否可以写评价 */
    private Boolean canComment;
}
