package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.entity.GyTicket;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.OrderSeat;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.OrderSeatMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.TicketMapper;
import com.guangyu.cinema.vo.TicketVO;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 电子票服务：出票、查询、二维码生成、闸机核验。
 * 一单一票；二维码内容为可访问的票据链接，含 orderNo 与随机令牌，无法被猜测。
 */
@Service
public class TicketService {

    private final TicketMapper ticketMapper;
    private final OrderMapper orderMapper;
    private final OrderSeatMapper orderSeatMapper;
    private final ScheduleMapper scheduleMapper;
    private final MovieMapper movieMapper;
    private final HallMapper hallMapper;
    private final GyVenueMapper venueMapper;

    @Value("${app.public-base-url:http://localhost:5173}")
    private String publicBaseUrl;

    public TicketService(TicketMapper ticketMapper, OrderMapper orderMapper,
                         OrderSeatMapper orderSeatMapper, ScheduleMapper scheduleMapper,
                         MovieMapper movieMapper, HallMapper hallMapper,
                         GyVenueMapper venueMapper) {
        this.ticketMapper = ticketMapper;
        this.orderMapper = orderMapper;
        this.orderSeatMapper = orderSeatMapper;
        this.scheduleMapper = scheduleMapper;
        this.movieMapper = movieMapper;
        this.hallMapper = hallMapper;
        this.venueMapper = venueMapper;
    }

    /** 出票（幂等：已出票直接返回） */
    @Transactional(rollbackFor = Exception.class)
    public TicketVO issue(String orderNo, Long userId, boolean admin) {
        Order order = requireOrder(orderNo, userId, admin);
        if (order.getStatus() == null || (order.getStatus() != 1 && order.getStatus() != 3)) {
            throw new BusinessException("仅已支付或已完成的订单可以出票");
        }
        GyTicket exist = findByOrderId(order.getId());
        if (exist != null) {
            return toVO(exist, "该订单已出票");
        }
        GyTicket ticket = new GyTicket();
        ticket.setTicketNo("T" + order.getOrderNo());
        ticket.setOrderId(order.getId());
        ticket.setOrderNo(order.getOrderNo());
        ticket.setUserId(order.getUserId());
        ticket.setScheduleId(order.getScheduleId());
        ticket.setMovieId(order.getMovieId());
        ticket.setHallId(order.getHallId());
        ticket.setSeatInfo(order.getSeatInfo());
        ticket.setSeatCount(order.getTicketCount());
        ticket.setAmount(order.getTotalAmount());
        ticket.setQrToken(UUID.randomUUID().toString().replace("-", ""));
        ticket.setStatus(0);
        try {
            ticketMapper.insert(ticket);
        } catch (DuplicateKeyException e) {
            // 并发重复出票：唯一键兜底，返回已生成的票据
            GyTicket existTicket = findByOrderId(order.getId());
            if (existTicket != null) {
                return toVO(existTicket, "该订单已出票");
            }
            throw new BusinessException("出票失败，请重试");
        }
        return toVO(ticketMapper.selectById(ticket.getId()), "出票成功");
    }

    /** 查询某订单的电子票 */
    public TicketVO get(String orderNo, Long userId, boolean admin) {
        Order order = requireOrder(orderNo, userId, admin);
        GyTicket ticket = findByOrderId(order.getId());
        if (ticket == null) {
            throw new BusinessException("该订单尚未出票");
        }
        return toVO(ticket, null);
    }

    /** 二维码令牌查询（公开，用于手机扫码查看票据） */
    public TicketVO viewByToken(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException("票据令牌不能为空");
        }
        GyTicket ticket = ticketMapper.selectOne(new LambdaQueryWrapper<GyTicket>()
                .eq(GyTicket::getQrToken, token.trim()).last("LIMIT 1"));
        if (ticket == null) {
            throw new BusinessException("票据不存在或二维码无效");
        }
        TicketVO vo = toVO(ticket, null);
        // 公开票据页不暴露内部用户 ID
        vo.setUserId(null);
        return vo;
    }

    /** 闸机核验：支持扫码得到的链接/令牌或票号 */
    @Transactional(rollbackFor = Exception.class)
    public TicketVO verify(String code, Long operatorId) {
        String raw = code == null ? "" : code.trim();
        if (raw.isEmpty()) {
            throw new BusinessException("请扫码或输入票号/令牌");
        }
        if (raw.length() > 200) {
            throw new BusinessException("核验内容过长，请检查二维码或票号");
        }
        String token = raw;
        int idx = raw.indexOf("token=");
        if (idx >= 0) {
            token = raw.substring(idx + 6);
            int amp = token.indexOf('&');
            if (amp >= 0) {
                token = token.substring(0, amp);
            }
        }
        GyTicket ticket = ticketMapper.selectOne(new LambdaQueryWrapper<GyTicket>()
                .eq(GyTicket::getQrToken, token).last("LIMIT 1"));
        if (ticket == null) {
            ticket = ticketMapper.selectOne(new LambdaQueryWrapper<GyTicket>()
                    .eq(GyTicket::getTicketNo, raw).last("LIMIT 1"));
        }
        if (ticket == null) {
            throw new BusinessException("票不存在，请检查二维码或票号");
        }
        if (ticket.getStatus() != null && ticket.getStatus() == 1) {
            throw new BusinessException("该票已于 "
                    + (ticket.getCheckTime() == null ? "" : ticket.getCheckTime().toString().replace('T', ' ').substring(0, 19))
                    + " 核验过，禁止重复入场");
        }
        if (ticket.getStatus() != null && ticket.getStatus() == 2) {
            throw new BusinessException("该票已作废，无法核验");
        }
        int rows = ticketMapper.update(null, new LambdaUpdateWrapper<GyTicket>()
                .eq(GyTicket::getId, ticket.getId())
                .eq(GyTicket::getStatus, 0)
                .set(GyTicket::getStatus, 1)
                .set(GyTicket::getCheckTime, LocalDateTime.now())
                .set(GyTicket::getCheckOperator, operatorId)
                .set(GyTicket::getUpdateTime, LocalDateTime.now()));
        if (rows != 1) {
            // 并发下已被其他闸机核验
            GyTicket latest = ticketMapper.selectById(ticket.getId());
            if (latest != null && latest.getStatus() != null && latest.getStatus() == 2) {
                throw new BusinessException("该票已作废，无法核验");
            }
            throw new BusinessException("该票已被核验，请勿重复入场");
        }
        return toVO(ticketMapper.selectById(ticket.getId()), "核验成功，可以入场");
    }

    /** 后台票据列表 */
    public PageResult<TicketVO> adminPage(Long page, Long size, Integer status, String keyword) {
        Page<GyTicket> p = new Page<>(page == null || page < 1 ? 1 : page,
                size == null || size < 1 ? 10 : Math.min(size, 100));
        LambdaQueryWrapper<GyTicket> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(GyTicket::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(GyTicket::getTicketNo, kw).or().like(GyTicket::getOrderNo, kw));
        }
        wrapper.orderByDesc(GyTicket::getCreateTime).orderByDesc(GyTicket::getId);
        Page<GyTicket> result = ticketMapper.selectPage(p, wrapper);
        List<TicketVO> records = result.getRecords().stream().map(t -> toVO(t, null, false)).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /** 退款前校验：已核验的电子票不可退票 */
    public void assertRefundable(Long orderId) {
        GyTicket ticket = findByOrderId(orderId);
        if (ticket != null && ticket.getStatus() != null && ticket.getStatus() == 1) {
            throw new BusinessException("电子票已核验入场，无法退票");
        }
    }

    /** 订单退款/取消后作废未核验票据 */
    @Transactional(rollbackFor = Exception.class)
    public void voidByOrder(Long orderId) {
        GyTicket ticket = findByOrderId(orderId);
        if (ticket != null && ticket.getStatus() != null && ticket.getStatus() == 0) {
            ticket.setStatus(2);
            ticketMapper.updateById(ticket);
        }
    }

    private GyTicket findByOrderId(Long orderId) {
        return ticketMapper.selectOne(new LambdaQueryWrapper<GyTicket>()
                .eq(GyTicket::getOrderId, orderId).last("LIMIT 1"));
    }

    private Order requireOrder(String orderNo, Long userId, boolean admin) {
        if (orderNo == null || orderNo.isBlank()) {
            throw new BusinessException("订单号不能为空");
        }
        Order order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                .eq(Order::getOrderNo, orderNo.trim()).last("LIMIT 1"));
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!admin && !order.getUserId().equals(userId)) {
            throw new BusinessException(403, "无权查看该订单票据");
        }
        return order;
    }

    private TicketVO toVO(GyTicket t, String message) {
        return toVO(t, message, true);
    }

    private TicketVO toVO(GyTicket t, String message, boolean withQr) {
        TicketVO vo = new TicketVO();
        vo.setId(t.getId());
        vo.setTicketNo(t.getTicketNo());
        vo.setOrderId(t.getOrderId());
        vo.setOrderNo(t.getOrderNo());
        vo.setUserId(t.getUserId());
        vo.setScheduleId(t.getScheduleId());
        vo.setMovieId(t.getMovieId());
        Movie movie = movieMapper.selectById(t.getMovieId());
        vo.setMovieTitle(movie == null ? "" : movie.getTitle());
        vo.setMoviePoster(movie == null ? "" : movie.getPoster());
        Schedule schedule = scheduleMapper.selectById(t.getScheduleId());
        vo.setStartTime(schedule == null ? null : schedule.getStartTime());
        vo.setEndTime(schedule == null ? null : schedule.getEndTime());
        Hall hall = hallMapper.selectById(t.getHallId());
        vo.setHallName(hall == null ? "" : hall.getName());
        vo.setHallType(hall == null ? "" : hall.getType());
        GyVenue venue = hall == null || hall.getVenueId() == null ? null : venueMapper.selectById(hall.getVenueId());
        vo.setVenueName(venue == null ? "" : venue.getName());
        vo.setVenueAddress(venue == null ? "" : venue.getAddress());
        List<OrderSeat> orderSeats = orderSeatMapper.selectList(new LambdaQueryWrapper<OrderSeat>()
                .eq(OrderSeat::getOrderId, t.getOrderId())
                .orderByAsc(OrderSeat::getRowNum).orderByAsc(OrderSeat::getColNum));
        vo.setSeats(orderSeats.stream().map(OrderSeat::getSeatLabel).collect(Collectors.toList()));
        vo.setSeatInfo(t.getSeatInfo());
        vo.setSeatCount(t.getSeatCount());
        vo.setAmount(t.getAmount() == null ? BigDecimal.ZERO : t.getAmount());
        vo.setStatus(t.getStatus());
        vo.setStatusText(t.getStatus() == null ? "" : (t.getStatus() == 0 ? "未核验" : (t.getStatus() == 1 ? "已核验" : "已作废")));
        vo.setCheckTime(t.getCheckTime());
        vo.setCreateTime(t.getCreateTime());
        vo.setMessage(message);
        String base = publicBaseUrl == null || publicBaseUrl.isBlank() ? "http://localhost:5173" : publicBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (withQr) {
            String qrContent = base + "/ticket?token=" + t.getQrToken();
            vo.setQrContent(qrContent);
            vo.setQrImage(qrImage(qrContent));
        }
        return vo;
    }

    private String qrImage(String content) {
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 320, 320, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(MatrixToImageWriter.toBufferedImage(matrix), "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new BusinessException("二维码生成失败");
        }
    }
}
