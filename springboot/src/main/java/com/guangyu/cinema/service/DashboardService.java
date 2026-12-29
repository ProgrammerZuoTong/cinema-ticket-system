package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.entity.ScheduleSeat;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.ScheduleSeatMapper;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.vo.DashboardVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台数据看板服务
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final MovieMapper movieMapper;
    private final HallMapper hallMapper;
    private final ScheduleMapper scheduleMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;

    public DashboardService(OrderMapper orderMapper, UserMapper userMapper, MovieMapper movieMapper,
                            HallMapper hallMapper, ScheduleMapper scheduleMapper, ScheduleSeatMapper scheduleSeatMapper) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.movieMapper = movieMapper;
        this.hallMapper = hallMapper;
        this.scheduleMapper = scheduleMapper;
        this.scheduleSeatMapper = scheduleSeatMapper;
    }

    public DashboardVO overview() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = todayStart.plusDays(1);
        DashboardVO vo = new DashboardVO();

        // 今日票房 / 今日订单 / 总用户数 / 正在上映
        BigDecimal todayBox = orderMapper.sumPaidAmount(todayStart, tomorrowStart);
        vo.setTodayBoxOffice((todayBox == null ? BigDecimal.ZERO : todayBox).setScale(2, RoundingMode.HALF_UP));
        Long todayOrders = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .ge(Order::getCreateTime, todayStart).lt(Order::getCreateTime, tomorrowStart));
        vo.setTodayOrders(todayOrders == null ? 0L : todayOrders);
        Long totalUsers = userMapper.selectCount(null);
        vo.setTotalUsers(totalUsers == null ? 0L : totalUsers);
        Long showing = movieMapper.selectCount(new LambdaQueryWrapper<com.guangyu.cinema.entity.Movie>()
                .eq(com.guangyu.cinema.entity.Movie::getStatus, 1));
        vo.setShowingMovies(showing == null ? 0L : showing);

        // 近 7 日票房趋势
        LocalDate trendStart = today.minusDays(6);
        List<DashboardVO.TrendItem> dbTrend = orderMapper.selectDailyBoxOffice(trendStart.atStartOfDay(), tomorrowStart);
        Map<String, BigDecimal> trendMap = new HashMap<>();
        if (dbTrend != null) {
            for (DashboardVO.TrendItem item : dbTrend) {
                trendMap.put(item.getDate(), item.getAmount() == null ? BigDecimal.ZERO : item.getAmount());
            }
        }
        List<DashboardVO.TrendItem> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String date = today.minusDays(i).format(DATE_FMT);
            DashboardVO.TrendItem item = new DashboardVO.TrendItem();
            item.setDate(date);
            BigDecimal amount = trendMap.getOrDefault(date, BigDecimal.ZERO);
            item.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
            trend.add(item);
        }
        vo.setBoxOfficeTrend(trend);

        // 各影厅上座率（今日排片：已售座位 / 总座位）
        List<Hall> halls = hallMapper.selectList(new LambdaQueryWrapper<Hall>().orderByAsc(Hall::getId));
        List<DashboardVO.OccupancyItem> occupancy = new ArrayList<>();
        for (Hall hall : halls) {
            List<Schedule> schedules = scheduleMapper.selectList(new LambdaQueryWrapper<Schedule>()
                    .eq(Schedule::getHallId, hall.getId())
                    .ne(Schedule::getStatus, 0)
                    .ge(Schedule::getStartTime, todayStart)
                    .lt(Schedule::getStartTime, tomorrowStart));
            long sold = 0L;
            long total = 0L;
            if (!schedules.isEmpty()) {
                List<Long> ids = schedules.stream().map(Schedule::getId).collect(Collectors.toList());
                total = nz(scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                        .in(ScheduleSeat::getScheduleId, ids).gt(ScheduleSeat::getSeatType, 0)));
                sold = nz(scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                        .in(ScheduleSeat::getScheduleId, ids).gt(ScheduleSeat::getSeatType, 0)
                        .eq(ScheduleSeat::getStatus, 2)));
            }
            BigDecimal rate = total == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(sold * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
            DashboardVO.OccupancyItem item = new DashboardVO.OccupancyItem();
            item.setName(hall.getName());
            item.setSold(sold);
            item.setTotal(total);
            item.setRate(rate);
            occupancy.add(item);
        }
        vo.setHallOccupancy(occupancy);

        // 电影票房排行（近 30 天）
        List<DashboardVO.RankingItem> ranking = orderMapper.selectMovieRanking(today.minusDays(29).atStartOfDay(), 7);
        vo.setMovieRanking(ranking == null ? new ArrayList<>() : ranking);
        return vo;
    }

    private long nz(Long value) {
        return value == null ? 0L : value;
    }
}
