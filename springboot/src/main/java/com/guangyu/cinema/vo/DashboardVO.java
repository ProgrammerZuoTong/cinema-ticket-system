package com.guangyu.cinema.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 后台数据看板 */
@Data
public class DashboardVO {
    private BigDecimal todayBoxOffice;
    private Long todayOrders;
    private Long totalUsers;
    private Long showingMovies;
    private List<TrendItem> boxOfficeTrend;
    private List<OccupancyItem> hallOccupancy;
    private List<RankingItem> movieRanking;

    @Data
    public static class TrendItem {
        private String date;
        private BigDecimal amount;
    }

    @Data
    public static class OccupancyItem {
        private String name;
        private BigDecimal rate;
        private Long sold;
        private Long total;
    }

    @Data
    public static class RankingItem {
        private String title;
        private BigDecimal amount;
    }
}
