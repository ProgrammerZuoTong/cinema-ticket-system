package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.enums.OrderStatus;
import com.guangyu.cinema.common.enums.ScheduleStatus;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.schedule.ScheduleCreateDTO;
import com.guangyu.cinema.dto.schedule.ScheduleQueryDTO;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.entity.GyPriceConfig;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.OrderSeat;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.entity.ScheduleSeat;
import com.guangyu.cinema.entity.Seat;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.OrderSeatMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.ScheduleSeatMapper;
import com.guangyu.cinema.mapper.SeatMapper;
import com.guangyu.cinema.vo.ScheduleAdminVO;
import com.guangyu.cinema.vo.ScheduleVO;
import com.guangyu.cinema.vo.SeatMapVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 排片服务：前台场次/选座图、后台排片管理（时间冲突检测、取消）
 */
@Service
public class ScheduleService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final ScheduleMapper scheduleMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;
    private final MovieMapper movieMapper;
    private final HallMapper hallMapper;
    private final SeatMapper seatMapper;
    private final OrderMapper orderMapper;
    private final OrderSeatMapper orderSeatMapper;
    private final GyVenueMapper venueMapper;
    private final PricingService pricingService;

    @Value("${app.schedule.clean-minutes:15}")
    private int cleanMinutes;

    public ScheduleService(ScheduleMapper scheduleMapper, ScheduleSeatMapper scheduleSeatMapper,
                           MovieMapper movieMapper, HallMapper hallMapper, SeatMapper seatMapper,
                           OrderMapper orderMapper, OrderSeatMapper orderSeatMapper,
                           GyVenueMapper venueMapper, PricingService pricingService) {
        this.scheduleMapper = scheduleMapper;
        this.scheduleSeatMapper = scheduleSeatMapper;
        this.movieMapper = movieMapper;
        this.hallMapper = hallMapper;
        this.seatMapper = seatMapper;
        this.orderMapper = orderMapper;
        this.orderSeatMapper = orderSeatMapper;
        this.venueMapper = venueMapper;
        this.pricingService = pricingService;
    }

    // ==================== 前台 ====================

    /**
     * 查询某电影某天、指定门店的可售场次（venueId 缺省为光屿中心店）
     */
    public List<ScheduleVO> listByMovieAndDate(Long movieId, String dateStr, Long venueId) {
        LocalDate date;
        try {
            date = (dateStr == null || dateStr.isBlank()) ? LocalDate.now() : LocalDate.parse(dateStr, DATE_FMT);
        } catch (Exception e) {
            throw new BusinessException("日期格式不正确");
        }
        GyVenue venue = resolveActiveVenue(venueId);
        List<Long> hallIds = hallIdsOf(venue.getId());
        if (hallIds.isEmpty()) {
            return new ArrayList<>();
        }
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        LocalDateTime now = LocalDateTime.now();
        List<Schedule> schedules = scheduleMapper.selectList(new LambdaQueryWrapper<Schedule>()
                .eq(Schedule::getMovieId, movieId)
                .eq(Schedule::getStatus, ScheduleStatus.ON_SALE.getCode())
                .in(Schedule::getHallId, hallIds)
                .ge(Schedule::getStartTime, dayStart)
                .lt(Schedule::getStartTime, dayEnd)
                .orderByAsc(Schedule::getStartTime));
        List<ScheduleVO> result = new ArrayList<>();
        for (Schedule s : schedules) {
            Hall hall = hallMapper.selectById(s.getHallId());
            ScheduleVO vo = new ScheduleVO();
            vo.setId(s.getId());
            vo.setMovieId(s.getMovieId());
            vo.setVenueId(venue == null ? null : venue.getId());
            vo.setVenueName(venue == null ? "" : venue.getName());
            vo.setHallId(s.getHallId());
            vo.setHallName(hall == null ? "" : hall.getName());
            vo.setHallType(hall == null ? "" : hall.getType());
            vo.setVersion(s.getVersion());
            vo.setStartTime(s.getStartTime());
            vo.setEndTime(s.getEndTime());
            vo.setPrice(s.getPrice());
            // 当天已开场/已散场的场次保留展示，标记为已结束（2），前端置灰不可选
            vo.setStatus(s.getStartTime().isAfter(now) ? ScheduleStatus.ON_SALE.getCode() : ScheduleStatus.ENDED.getCode());
            Long total = scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                    .eq(ScheduleSeat::getScheduleId, s.getId()).gt(ScheduleSeat::getSeatType, 0));
            Long remain = scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                    .eq(ScheduleSeat::getScheduleId, s.getId()).gt(ScheduleSeat::getSeatType, 0)
                    .eq(ScheduleSeat::getStatus, 0));
            vo.setTotalSeats(total == null ? 0 : total.intValue());
            vo.setRemainSeats(remain == null ? 0 : remain.intValue());
            result.add(vo);
        }
        return result;
    }

    private List<Long> hallIdsOf(Long venueId) {
        return hallMapper.selectList(new LambdaQueryWrapper<Hall>()
                        .eq(Hall::getVenueId, venueId).eq(Hall::getStatus, 1))
                .stream().map(Hall::getId).collect(Collectors.toList());
    }

    /** 解析门店并校验营业状态：缺省为光屿中心店 */
    private GyVenue resolveActiveVenue(Long venueId) {
        long id = venueId == null ? 1L : venueId;
        GyVenue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException("门店不存在");
        }
        if (venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("门店已停业，暂不售票");
        }
        return venue;
    }

    /**
     * 选座页座位图
     */
    public SeatMapVO getSeatMap(Long scheduleId) {
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null) {
            throw new BusinessException("场次不存在");
        }
        if (schedule.getStatus() == null || schedule.getStatus() != ScheduleStatus.ON_SALE.getCode()) {
            throw new BusinessException("该场次已取消或已结束");
        }
        if (!schedule.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("该场次已开场，停止售票");
        }
        Movie movie = movieMapper.selectById(schedule.getMovieId());
        Hall hall = hallMapper.selectById(schedule.getHallId());
        if (hall == null || hall.getStatus() == null || hall.getStatus() != 1) {
            throw new BusinessException("该场次所属影厅已停用");
        }
        GyVenue venue = hall.getVenueId() == null ? null : venueMapper.selectById(hall.getVenueId());
        if (venue == null || venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("该场次所属门店已停业");
        }
        List<ScheduleSeat> seats = scheduleSeatMapper.selectList(new LambdaQueryWrapper<ScheduleSeat>()
                .eq(ScheduleSeat::getScheduleId, scheduleId)
                .orderByAsc(ScheduleSeat::getRowNum).orderByAsc(ScheduleSeat::getColNum));
        SeatMapVO vo = new SeatMapVO();
        vo.setScheduleId(scheduleId);
        vo.setMovieId(schedule.getMovieId());
        vo.setMovieTitle(movie == null ? "" : movie.getTitle());
        vo.setMoviePoster(movie == null ? "" : movie.getPoster());
        vo.setVenueId(venue == null ? null : venue.getId());
        vo.setVenueName(venue == null ? "" : venue.getName());
        vo.setVenueAddress(venue == null ? "" : venue.getAddress());
        vo.setHallId(schedule.getHallId());
        vo.setHallName(hall == null ? "" : hall.getName());
        vo.setHallType(hall == null ? "" : hall.getType());
        vo.setVersion(schedule.getVersion());
        vo.setStartTime(schedule.getStartTime());
        vo.setEndTime(schedule.getEndTime());
        vo.setPrice(schedule.getPrice());
        vo.setRows(hall == null ? 0 : hall.getRowCount());
        vo.setCols(hall == null ? 0 : hall.getColCount());
        List<SeatMapVO.SeatItem> items = new ArrayList<>();
        GyPriceConfig priceConfig = pricingService.current();
        int hallRows = hall == null || hall.getRowCount() == null ? 0 : hall.getRowCount();
        for (ScheduleSeat s : seats) {
            SeatMapVO.SeatItem item = new SeatMapVO.SeatItem();
            item.setId(s.getId());
            item.setRowNum(s.getRowNum());
            item.setColNum(s.getColNum());
            item.setRowLabel(String.valueOf((char) ('A' + s.getRowNum() - 1)));
            item.setSeatType(s.getSeatType());
            item.setStatus(s.getStatus());
            int rowNum = s.getRowNum() == null ? 1 : s.getRowNum();
            int seatType = s.getSeatType() == null ? 1 : s.getSeatType();
            item.setPrice(pricingService.priceOf(schedule.getPrice(), rowNum, hallRows, seatType, priceConfig));
            String zone = pricingService.zoneOf(rowNum, hallRows, priceConfig);
            item.setZone(zone);
            item.setZoneLabel("front".equals(zone) ? "前排" : ("back".equals(zone) ? "后排" : "中排"));
            items.add(item);
        }
        vo.setSeats(items);
        return vo;
    }

    // ==================== 后台 ====================

    public PageResult<ScheduleAdminVO> adminPage(ScheduleQueryDTO dto) {
        if (dto == null) {
            dto = new ScheduleQueryDTO();
        }
        LambdaQueryWrapper<Schedule> wrapper = new LambdaQueryWrapper<>();
        try {
            if (dto.getStartDate() != null && !dto.getStartDate().isBlank()) {
                wrapper.ge(Schedule::getStartTime, LocalDate.parse(dto.getStartDate(), DATE_FMT).atStartOfDay());
            }
            if (dto.getEndDate() != null && !dto.getEndDate().isBlank()) {
                wrapper.lt(Schedule::getStartTime, LocalDate.parse(dto.getEndDate(), DATE_FMT).plusDays(1).atStartOfDay());
            }
        } catch (Exception e) {
            throw new BusinessException("日期格式不正确");
        }
        if (dto.getStatus() != null) {
            wrapper.eq(Schedule::getStatus, dto.getStatus());
        }
        if (dto.getVenueId() != null) {
            List<Long> ids = hallIdsOf(dto.getVenueId());
            if (ids.isEmpty()) {
                return PageResult.of(new ArrayList<ScheduleAdminVO>(), 0L, dto.getPage(), dto.getSize());
            }
            wrapper.in(Schedule::getHallId, ids);
        }
        wrapper.orderByDesc(Schedule::getStartTime).orderByDesc(Schedule::getId);
        Page<Schedule> page = new Page<>(dto.getPage(), dto.getSize());
        Page<Schedule> result = scheduleMapper.selectPage(page, wrapper);
        List<ScheduleAdminVO> records = result.getRecords().stream().map(this::buildAdminVO).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Transactional(rollbackFor = Exception.class)
    public ScheduleAdminVO create(ScheduleCreateDTO dto) {
        if (dto == null || dto.getMovieId() == null || dto.getHallId() == null || dto.getStartTime() == null) {
            throw new BusinessException("请完整填写排片信息");
        }
        Movie movie = movieMapper.selectById(dto.getMovieId());
        if (movie == null) {
            throw new BusinessException("所选电影不存在");
        }
        // 对影厅行加锁：同一影厅的排片创建串行化，避免并发下重复占用同一时段
        Hall hall = hallMapper.selectOne(new LambdaQueryWrapper<Hall>()
                .eq(Hall::getId, dto.getHallId()).last("FOR UPDATE"));
        if (hall == null) {
            throw new BusinessException("所选影厅不存在");
        }
        if (hall.getStatus() == null || hall.getStatus() != 1) {
            throw new BusinessException("该影厅已停用，无法排片");
        }
        if (dto.getPrice() == null || dto.getPrice().compareTo(BigDecimal.ZERO) <= 0 || dto.getPrice().compareTo(new BigDecimal("999")) > 0) {
            throw new BusinessException("票价需在 0-999 元之间");
        }
        LocalDateTime start = dto.getStartTime();
        if (!start.isAfter(LocalDateTime.now())) {
            throw new BusinessException("开场时间必须晚于当前时间");
        }
        LocalDateTime end = start.plusMinutes(movie.getDuration() + cleanMinutes);
        // 排片时间冲突检测
        List<Schedule> conflicts = scheduleMapper.selectConflicts(dto.getHallId(), start, end, null);
        if (conflicts != null && !conflicts.isEmpty()) {
            Schedule c = conflicts.get(0);
            Movie cm = movieMapper.selectById(c.getMovieId());
            throw new BusinessException("排片冲突：" + hall.getName() + " 在 " + c.getStartTime().format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
                    + " - " + c.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                    + " 已有《" + (cm == null ? "其他影片" : cm.getTitle()) + "》排片，请调整时间或影厅");
        }
        String version = dto.getVersion() == null || dto.getVersion().isBlank() ? "普通" : dto.getVersion().trim();
        Schedule schedule = new Schedule();
        schedule.setMovieId(dto.getMovieId());
        schedule.setHallId(dto.getHallId());
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        schedule.setVersion(version);
        schedule.setPrice(dto.getPrice().setScale(2, java.math.RoundingMode.HALF_UP));
        schedule.setStatus(ScheduleStatus.ON_SALE.getCode());
        scheduleMapper.insert(schedule);
        // 按影厅座位模板生成场次座位
        List<Seat> seats = seatMapper.selectList(new LambdaQueryWrapper<Seat>()
                .eq(Seat::getHallId, hall.getId()).orderByAsc(Seat::getRowNum).orderByAsc(Seat::getColNum));
        if (seats.isEmpty()) {
            throw new BusinessException("该影厅尚未配置座位，请先配置座位");
        }
        for (Seat seat : seats) {
            ScheduleSeat ss = new ScheduleSeat();
            ss.setScheduleId(schedule.getId());
            ss.setRowNum(seat.getRowNum());
            ss.setColNum(seat.getColNum());
            ss.setSeatType(seat.getSeatType());
            ss.setStatus(0);
            ss.setVersion(0);
            scheduleSeatMapper.insert(ss);
        }
        return buildAdminVO(scheduleMapper.selectById(schedule.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        Schedule schedule = scheduleMapper.selectById(id);
        if (schedule == null) {
            throw new BusinessException("排片不存在");
        }
        if (Objects.equals(schedule.getStatus(), ScheduleStatus.CANCELLED.getCode())) {
            throw new BusinessException("该场次已取消");
        }
        if (Objects.equals(schedule.getStatus(), ScheduleStatus.ENDED.getCode()) || schedule.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("该场次已结束，无法取消");
        }
        List<Order> orders = orderMapper.selectList(new LambdaQueryWrapper<Order>().eq(Order::getScheduleId, id));
        // 已退票订单不再占用座位，不应阻止取消排片
        boolean hasSold = orders.stream().anyMatch(o -> Objects.equals(o.getStatus(), OrderStatus.PAID.getCode())
                || Objects.equals(o.getStatus(), OrderStatus.COMPLETED.getCode()));
        if (hasSold) {
            throw new BusinessException("该场次已售出影票，无法取消排片");
        }
        // 取消仍处于待支付状态的订单并释放锁定座位
        LocalDateTime now = LocalDateTime.now();
        for (Order order : orders) {
            if (Objects.equals(order.getStatus(), OrderStatus.PENDING.getCode())) {
                // 条件更新：只有仍为待支付才能取消；若此刻用户已支付，则整笔取消排片失败回滚
                int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                        .eq(Order::getId, order.getId())
                        .eq(Order::getStatus, OrderStatus.PENDING.getCode())
                        .set(Order::getStatus, OrderStatus.CANCELLED.getCode())
                        .set(Order::getUpdateTime, now));
                if (rows != 1) {
                    throw new BusinessException("订单状态已变化（可能刚完成支付），请刷新后重试");
                }
                List<OrderSeat> orderSeats = orderSeatMapper.selectList(new LambdaQueryWrapper<OrderSeat>().eq(OrderSeat::getOrderId, order.getId()));
                for (OrderSeat os : orderSeats) {
                    scheduleSeatMapper.casUpdate(os.getScheduleSeatId(), 1, 0);
                }
            }
        }
        int rows = scheduleMapper.update(null, new LambdaUpdateWrapper<Schedule>()
                .eq(Schedule::getId, id)
                .eq(Schedule::getStatus, ScheduleStatus.ON_SALE.getCode())
                .set(Schedule::getStatus, ScheduleStatus.CANCELLED.getCode())
                .set(Schedule::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("排片状态已变化，请刷新后重试");
        }
    }

    /**
     * 定时任务调用：把已过散场时间的可售排片标记为已结束
     */
    public int finishEndedSchedules() {
        return scheduleMapper.update(null, new LambdaUpdateWrapper<Schedule>()
                .eq(Schedule::getStatus, ScheduleStatus.ON_SALE.getCode())
                .lt(Schedule::getEndTime, LocalDateTime.now())
                .set(Schedule::getStatus, ScheduleStatus.ENDED.getCode())
                .set(Schedule::getUpdateTime, LocalDateTime.now()));
    }

    private ScheduleAdminVO buildAdminVO(Schedule s) {
        Movie movie = movieMapper.selectById(s.getMovieId());
        Hall hall = hallMapper.selectById(s.getHallId());
        Long total = scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                .eq(ScheduleSeat::getScheduleId, s.getId()).gt(ScheduleSeat::getSeatType, 0));
        Long sold = scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                .eq(ScheduleSeat::getScheduleId, s.getId()).eq(ScheduleSeat::getStatus, 2));
        int effectiveStatus;
        String statusText;
        if (Objects.equals(s.getStatus(), ScheduleStatus.CANCELLED.getCode())) {
            effectiveStatus = ScheduleStatus.CANCELLED.getCode();
            statusText = ScheduleStatus.CANCELLED.getLabel();
        } else if (Objects.equals(s.getStatus(), ScheduleStatus.ENDED.getCode())
                || s.getEndTime().isBefore(LocalDateTime.now())) {
            effectiveStatus = ScheduleStatus.ENDED.getCode();
            statusText = ScheduleStatus.ENDED.getLabel();
        } else {
            effectiveStatus = ScheduleStatus.ON_SALE.getCode();
            statusText = ScheduleStatus.ON_SALE.getLabel();
        }
        ScheduleAdminVO vo = new ScheduleAdminVO();
        vo.setId(s.getId());
        vo.setMovieId(s.getMovieId());
        vo.setMovieTitle(movie == null ? "" : movie.getTitle());
        vo.setMoviePoster(movie == null ? "" : movie.getPoster());
        GyVenue venue = hall == null ? null : venueMapper.selectById(hall.getVenueId());
        vo.setVenueId(venue == null ? null : venue.getId());
        vo.setVenueName(venue == null ? "" : venue.getName());
        vo.setHallId(s.getHallId());
        vo.setHallName(hall == null ? "" : hall.getName());
        vo.setHallType(hall == null ? "" : hall.getType());
        vo.setVersion(s.getVersion());
        vo.setStartTime(s.getStartTime());
        vo.setEndTime(s.getEndTime());
        vo.setPrice(s.getPrice());
        vo.setTotalSeats(total == null ? 0 : total.intValue());
        vo.setSoldSeats(sold == null ? 0 : sold.intValue());
        vo.setStatus(effectiveStatus);
        vo.setStatusText(statusText);
        vo.setCreateTime(s.getCreateTime());
        return vo;
    }
}
