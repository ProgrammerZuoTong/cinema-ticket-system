package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 「我的」中心数据概览：会员等级、消费与行为统计
 */
@Data
public class UserOverviewVO {
    private String username;
    private String nickname;
    private String avatar;

    /** 会员等级：1 普通影迷 2 银卡影迷 3 金卡影迷 4 黑金影迷 */
    private Integer levelCode;
    private String levelName;
    private String nextLevelName;
    /** 距离下一等级还需消费金额；已是最高等级时为 null */
    private BigDecimal nextNeed;
    /** 累计消费（已支付/已完成订单金额） */
    private BigDecimal totalSpent;

    private Long orderCount;
    private Long pendingCount;
    private Long paidCount;
    private Long completedCount;
    private Long refundedCount;
    private Long wantCount;
    private Long seenCount;
    private Long commentCount;
}
