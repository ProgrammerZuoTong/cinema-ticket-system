package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.enums.OrderStatus;
import com.guangyu.cinema.common.enums.PaymentStatus;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.common.exception.ErrorCode;
import com.guangyu.cinema.dto.order.CreateOrderDTO;
import com.guangyu.cinema.dto.order.OrderQueryDTO;
import com.guangyu.cinema.entity.Comment;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.entity.GyPriceConfig;
import com.guangyu.cinema.entity.GyTicket;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.OrderSeat;
import com.guangyu.cinema.entity.Payment;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.entity.ScheduleSeat;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.CommentMapper;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.TicketMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.OrderSeatMapper;
import com.guangyu.cinema.mapper.PaymentMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.ScheduleSeatMapper;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.utils.OrderNoGenerator;
import com.guangyu.cinema.vo.OrderVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单服务：
 * - 选座下单（SELECT ... FOR UPDATE 行级悲观锁 + 乐观双检 + 版本号）
 * - 订单查询 / 取消 / 退票
 * - 超时订单自动释放、已支付订单自动完成
 */
@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderSeatMapper orderSeatMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;
    private final ScheduleMapper scheduleMapper;
    private final MovieMapper movieMapper;
    private final HallMapper hallMapper;
    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final PaymentMapper paymentMapper;
    private final GyVenueMapper venueMapper;
    private final PricingService pricingService;
    private final TicketMapper ticketMapper;
    private final CommentConfigService commentConfigService;
    private final TicketService ticketService;

    @Value("${app.order.expire-minutes:15}")
    private int expireMinutes;

    @Value("${app.order.refund-before-minutes:30}")
    private int refundBeforeMinutes;

    public OrderService(OrderMapper orderMapper, OrderSeatMapper orderSeatMapper,
                        ScheduleSeatMapper scheduleSeatMapper, ScheduleMapper scheduleMapper,
                        MovieMapper movieMapper, HallMapper hallMapper, UserMapper userMapper,
                        CommentMapper commentMapper, PaymentMapper paymentMapper,
                        GyVenueMapper venueMapper, PricingService pricingService,
                        TicketMapper ticketMapper, CommentConfigService commentConfigService,
                        TicketService ticketService) {
        this.orderMapper = orderMapper;
        this.orderSeatMapper = orderSeatMapper;
        this.scheduleSeatMapper = scheduleSeatMapper;
        this.scheduleMapper = scheduleMapper;
        this.movieMapper = movieMapper;
        this.hallMapper = hallMapper;
        this.userMapper = userMapper;
        this.commentMapper = commentMapper;
        this.paymentMapper = paymentMapper;
        this.venueMapper = venueMapper;
        this.pricingService = pricingService;
        this.ticketMapper = ticketMapper;
        this.commentConfigService = commentConfigService;
        this.ticketService = ticketService;
    }

    // ==================== 创建订单 ====================

    /**
     * 选座下单：三层并发控制防超卖
     * 1. SELECT ... FOR UPDATE 行级悲观锁锁定目标座位
     * 2. UPDATE ... WHERE id = ? AND status = 0 原子更新 + 二次校验
     * 3. version 版本号自增
     */
    @Transactional(rollbackFor = Exception.class)
    public OrderVO createOrder(Long userId, CreateOrderDTO dto) {
        if (dto == null || dto.getScheduleId() == null) {
            throw new BusinessException("请选择观影场次");
        }
        if (dto.getSeatIds() == null || dto.getSeatIds().isEmpty()) {
            throw new BusinessException("请先选择座位");
        }
        Set<Long> uniqueSeatIds = new LinkedHashSet<>(dto.getSeatIds());
        if (uniqueSeatIds.size() > 10) {
            throw new BusinessException("单笔订单最多选择 10 个座位");
        }
        Schedule schedule = scheduleMapper.selectById(dto.getScheduleId());
        if (schedule == null) {
            throw new BusinessException("场次不存在");
        }
        if (schedule.getStatus() == null || schedule.getStatus() != 1) {
            throw new BusinessException("该场次已取消或已结束");
        }
        if (!schedule.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("该场次已开场，停止售票");
        }
        Hall hall = hallMapper.selectById(schedule.getHallId());
        if (hall == null || hall.getStatus() == null || hall.getStatus() != 1) {
            throw new BusinessException("该场次所属影厅已停用");
        }
        GyVenue venue = hall.getVenueId() == null ? null : venueMapper.selectById(hall.getVenueId());
        if (venue == null || venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("该场次所属门店已停业");
        }
        // 1. 行级悲观锁
        List<ScheduleSeat> seats = scheduleSeatMapper.selectList(new LambdaQueryWrapper<ScheduleSeat>()
                .eq(ScheduleSeat::getScheduleId, schedule.getId())
                .in(ScheduleSeat::getId, uniqueSeatIds)
                .orderByAsc(ScheduleSeat::getId)
                .last("FOR UPDATE"));
        if (seats.size() != uniqueSeatIds.size()) {
            throw new BusinessException("所选座位无效，请重新选择");
        }
        for (ScheduleSeat seat : seats) {
            if (seat.getSeatType() == null || seat.getSeatType() == 0) {
                throw new BusinessException("所选座位不可用，请重新选择");
            }
            if (seat.getStatus() == null || seat.getStatus() != 0) {
                throw new BusinessException("手慢了，所选座位已被锁定或售出，请重新选择");
            }
        }
        // 2 + 3. 乐观双检 + 版本号自增
        for (ScheduleSeat seat : seats) {
            int rows = scheduleSeatMapper.casUpdate(seat.getId(), 0, 1);
            if (rows != 1) {
                throw new BusinessException("手慢了，所选座位刚被其他用户锁定，请重新选择");
            }
        }
        seats.sort(Comparator.comparing(ScheduleSeat::getRowNum).thenComparing(ScheduleSeat::getColNum));

        LocalDateTime now = LocalDateTime.now();
        // 按价格策略计算每个座位的实际单价（分区 + 座位类型），总价为座位单价之和
        GyPriceConfig priceConfig = pricingService.current();
        int hallRows = hall.getRowCount() == null ? 0 : hall.getRowCount();
        BigDecimal totalAmount = BigDecimal.ZERO;
        Map<Long, BigDecimal> seatPriceMap = new java.util.HashMap<>();
        Map<Long, String> seatZoneMap = new java.util.HashMap<>();
        for (ScheduleSeat seat : seats) {
            int rowNum = seat.getRowNum() == null ? 1 : seat.getRowNum();
            int seatType = seat.getSeatType() == null ? 1 : seat.getSeatType();
            BigDecimal price = pricingService.priceOf(schedule.getPrice(), rowNum, hallRows, seatType, priceConfig);
            seatPriceMap.put(seat.getId(), price);
            seatZoneMap.put(seat.getId(), pricingService.zoneOf(rowNum, hallRows, priceConfig));
            totalAmount = totalAmount.add(price);
        }

        // 订单号：14 位时间 + 3 位用户编号 + 4 位随机数；极小概率重复时重新生成
        String orderNo = OrderNoGenerator.orderNo(userId);
        int guard = 0;
        while (guard++ < 5 && orderMapper.selectCount(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo)) > 0) {
            orderNo = OrderNoGenerator.orderNo(userId);
        }
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setScheduleId(schedule.getId());
        order.setMovieId(schedule.getMovieId());
        order.setHallId(schedule.getHallId());
        order.setTicketCount(seats.size());
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.PENDING.getCode());
        order.setExpireTime(now.plusMinutes(expireMinutes));
        order.setCreateTime(now);
        order.setUpdateTime(now);
        order.setSeatInfo(seats.stream().map(s -> label(s.getRowNum(), s.getColNum())).collect(Collectors.joining("、")));
        orderMapper.insert(order);

        for (ScheduleSeat seat : seats) {
            OrderSeat os = new OrderSeat();
            os.setOrderId(order.getId());
            os.setScheduleSeatId(seat.getId());
            os.setRowNum(seat.getRowNum());
            os.setColNum(seat.getColNum());
            os.setSeatLabel(label(seat.getRowNum(), seat.getColNum()));
            os.setSeatType(seat.getSeatType());
            os.setPrice(seatPriceMap.get(seat.getId()));
            os.setZone(seatZoneMap.get(seat.getId()));
            os.setCreateTime(now);
            orderSeatMapper.insert(os);
        }
        return buildOrderVO(order);
    }

    // ==================== 查询 ====================

    public PageResult<OrderVO> myOrders(Long userId, OrderQueryDTO dto) {
        if (dto == null) {
            dto = new OrderQueryDTO();
        }
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>().eq(Order::getUserId, userId);
        if (dto.getStatus() != null) {
            wrapper.eq(Order::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(Order::getCreateTime).orderByDesc(Order::getId);
        Page<Order> page = new Page<>(dto.getPage(), dto.getSize());
        Page<Order> result = orderMapper.selectPage(page, wrapper);
        List<OrderVO> records = result.getRecords().stream().map(this::buildOrderVO).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public Order getByOrderNo(String orderNo) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException("订单号不能为空");
        }
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo.trim()));
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    public OrderVO getDetail(String orderNo, Long userId, boolean admin) {
        Order order = getByOrderNo(orderNo);
        if (!admin && !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "无权查看该订单");
        }
        return buildOrderVO(order);
    }

    public PageResult<OrderVO> adminPage(OrderQueryDTO dto) {
        if (dto == null) {
            dto = new OrderQueryDTO();
        }
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (dto.getOrderNo() != null && !dto.getOrderNo().isBlank()) {
            wrapper.like(Order::getOrderNo, dto.getOrderNo().trim());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(Order::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(Order::getCreateTime).orderByDesc(Order::getId);
        Page<Order> page = new Page<>(dto.getPage(), dto.getSize());
        Page<Order> result = orderMapper.selectPage(page, wrapper);
        List<OrderVO> records = result.getRecords().stream().map(this::buildOrderVO).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    // ==================== 取消 / 退票 ====================

    @Transactional(rollbackFor = Exception.class)
    public OrderVO cancelPending(String orderNo, Long userId) {
        Order order = getByOrderNo(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "无权操作该订单");
        }
        if (!Objects.equals(order.getStatus(), OrderStatus.PENDING.getCode())) {
            throw new BusinessException("订单状态异常，无法取消");
        }
        LocalDateTime now = LocalDateTime.now();
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PENDING.getCode())
                .set(Order::getStatus, OrderStatus.CANCELLED.getCode())
                .set(Order::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("订单状态已变化，请刷新后重试");
        }
        releaseSeats(order.getId(), 1, 0);
        return buildOrderVO(orderMapper.selectById(order.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderVO refund(String orderNo, Long userId) {
        Order order = getByOrderNo(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "无权操作该订单");
        }
        if (!Objects.equals(order.getStatus(), OrderStatus.PAID.getCode())) {
            throw new BusinessException("仅已支付的订单可以退票");
        }
        Schedule schedule = scheduleMapper.selectById(order.getScheduleId());
        if (schedule == null) {
            throw new BusinessException("场次信息不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (schedule.getStartTime().isBefore(now.plusMinutes(refundBeforeMinutes))) {
            throw new BusinessException("距开场不足 " + refundBeforeMinutes + " 分钟，无法退票");
        }
        // 已核验入场的电子票不可退票
        ticketService.assertRefundable(order.getId());
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                .eq(Order::getId, order.getId())
                .eq(Order::getStatus, OrderStatus.PAID.getCode())
                .set(Order::getStatus, OrderStatus.REFUNDED.getCode())
                .set(Order::getRefundTime, now)
                .set(Order::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("订单状态已变化，无法退票");
        }
        releaseSeats(order.getId(), 2, 0);
        // 作废该订单尚未核验的电子票
        ticketService.voidByOrder(order.getId());
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, order.getId()).last("LIMIT 1"));
        if (payment != null) {
            payment.setStatus(PaymentStatus.REFUNDED.getCode());
            payment.setRefundTime(now);
            paymentMapper.updateById(payment);
        }
        return buildOrderVO(orderMapper.selectById(order.getId()));
    }

    /**
     * 释放订单占用的座位（expectStatus -> targetStatus）
     */
    private void releaseSeats(Long orderId, int expectStatus, int targetStatus) {
        List<OrderSeat> orderSeats = orderSeatMapper.selectList(new LambdaQueryWrapper<OrderSeat>().eq(OrderSeat::getOrderId, orderId));
        for (OrderSeat os : orderSeats) {
            scheduleSeatMapper.casUpdate(os.getScheduleSeatId(), expectStatus, targetStatus);
        }
    }

    // ==================== 定时任务 ====================

    /**
     * 取消超时未支付订单并释放锁定座位（每分钟执行）
     */
    @Transactional(rollbackFor = Exception.class)
    public int cancelExpiredOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Order> expired = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.PENDING.getCode())
                .lt(Order::getExpireTime, now));
        int count = 0;
        for (Order order : expired) {
            int rows = orderMapper.update(null, new LambdaUpdateWrapper<Order>()
                    .eq(Order::getId, order.getId())
                    .eq(Order::getStatus, OrderStatus.PENDING.getCode())
                    .set(Order::getStatus, OrderStatus.CANCELLED.getCode())
                    .set(Order::getUpdateTime, now));
            if (rows != 1) {
                continue;
            }
            releaseSeats(order.getId(), 1, 0);
            count++;
        }
        return count;
    }

    /**
     * 已支付且场次已散场的订单自动标记为已完成
     */
    @Transactional(rollbackFor = Exception.class)
    public int completeOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Order> paidOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, OrderStatus.PAID.getCode()));
        if (paidOrders.isEmpty()) {
            return 0;
        }
        Set<Long> scheduleIds = paidOrders.stream().map(Order::getScheduleId).collect(Collectors.toSet());
        Map<Long, Schedule> scheduleMap = scheduleMapper.selectBatchIds(scheduleIds).stream()
                .collect(Collectors.toMap(Schedule::getId, Function.identity()));
        int count = 0;
        for (Order order : paidOrders) {
            Schedule schedule = scheduleMap.get(order.getScheduleId());
            if (schedule != null && schedule.getEndTime() != null && schedule.getEndTime().isBefore(now)) {
                order.setStatus(OrderStatus.COMPLETED.getCode());
                order.setUpdateTime(now);
                orderMapper.updateById(order);
                count++;
            }
        }
        return count;
    }

    // ==================== VO 组装 ====================

    public OrderVO buildOrderVO(Order order) {
        Schedule schedule = scheduleMapper.selectById(order.getScheduleId());
        Movie movie = movieMapper.selectById(order.getMovieId());
        Hall hall = hallMapper.selectById(order.getHallId());
        List<OrderSeat> orderSeats = orderSeatMapper.selectList(new LambdaQueryWrapper<OrderSeat>()
                .eq(OrderSeat::getOrderId, order.getId()).orderByAsc(OrderSeat::getRowNum).orderByAsc(OrderSeat::getColNum));
        LocalDateTime now = LocalDateTime.now();

        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        User user = userMapper.selectById(order.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
        }
        vo.setScheduleId(order.getScheduleId());
        vo.setMovieId(order.getMovieId());
        vo.setMovieTitle(movie == null ? "" : movie.getTitle());
        vo.setMoviePoster(movie == null ? "" : movie.getPoster());
        GyVenue venue = hall == null || hall.getVenueId() == null ? null : venueMapper.selectById(hall.getVenueId());
        vo.setVenueId(venue == null ? null : venue.getId());
        vo.setVenueName(venue == null ? "" : venue.getName());
        vo.setVenueAddress(venue == null ? "" : venue.getAddress());
        vo.setHallId(order.getHallId());
        vo.setHallName(hall == null ? "" : hall.getName());
        vo.setHallType(hall == null ? "" : hall.getType());
        vo.setVersion(schedule == null ? "" : schedule.getVersion());
        vo.setStartTime(schedule == null ? null : schedule.getStartTime());
        vo.setEndTime(schedule == null ? null : schedule.getEndTime());
        vo.setSeatInfo(order.getSeatInfo());
        vo.setSeats(orderSeats.stream().map(OrderSeat::getSeatLabel).collect(Collectors.toList()));
        vo.setTicketCount(order.getTicketCount());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setStatus(order.getStatus());
        OrderStatus statusEnum = OrderStatus.of(order.getStatus());
        vo.setStatusText(statusEnum == null ? "" : statusEnum.getLabel());
        vo.setPayMethod(order.getPayMethod());
        vo.setPayTime(order.getPayTime());
        vo.setRefundTime(order.getRefundTime());
        vo.setExpireTime(order.getExpireTime());
        vo.setCreateTime(order.getCreateTime());
        if (Objects.equals(order.getStatus(), OrderStatus.PENDING.getCode()) && order.getExpireTime() != null) {
            long seconds = Duration.between(now, order.getExpireTime()).getSeconds();
            vo.setRemainingSeconds(Math.max(seconds, 0));
        }
        // 每人每部电影限评一次：按“用户 + 电影”判断是否已评价
        Long commentCnt = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getUserId, order.getUserId()).eq(Comment::getMovieId, order.getMovieId())
                .eq(Comment::getStatus, 1));
        int commentCount = commentCnt == null ? 0 : commentCnt.intValue();
        boolean commented = commentCount > 0;
        vo.setCommented(commented);
        int commentMax = commentConfigService.maxPerMovie();
        vo.setCommentCount((long) commentCount);
        vo.setCommentMax(commentMax);
        boolean canRefund = Objects.equals(order.getStatus(), OrderStatus.PAID.getCode()) && schedule != null
                && schedule.getStartTime() != null && !schedule.getStartTime().isBefore(now.plusMinutes(refundBeforeMinutes));
        vo.setCanRefund(canRefund);
        vo.setCanComment(Objects.equals(order.getStatus(), OrderStatus.COMPLETED.getCode()) && commentCount < commentMax);
        GyTicket ticket = ticketMapper.selectOne(new LambdaQueryWrapper<GyTicket>()
                .eq(GyTicket::getOrderId, order.getId()).last("LIMIT 1"));
        vo.setTicketed(ticket != null);
        vo.setTicketNo(ticket == null ? null : ticket.getTicketNo());
        vo.setTicketStatus(ticket == null ? null : ticket.getStatus());
        return vo;
    }

    private String label(Integer rowNum, Integer colNum) {
        return String.valueOf((char) ('A' + rowNum - 1)) + "排" + colNum + "座";
    }
}
