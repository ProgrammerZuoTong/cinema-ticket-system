package com.guangyu.cinema.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.vo.DashboardVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderMapper extends BaseMapper<Order> {

    /** 统计时间段内已支付/已完成订单金额（按支付时间） */
    BigDecimal sumPaidAmount(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** 按天统计票房（最近 N 天趋势） */
    List<DashboardVO.TrendItem> selectDailyBoxOffice(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /** 电影票房排行（近 30 天） */
    List<DashboardVO.RankingItem> selectMovieRanking(@Param("start") LocalDateTime start, @Param("limit") int limit);
}
