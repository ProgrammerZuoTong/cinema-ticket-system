package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.hall.HallSaveDTO;
import com.guangyu.cinema.dto.hall.SeatConfigDTO;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.entity.Seat;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.SeatMapper;
import com.guangyu.cinema.vo.SeatConfigVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 影厅服务：影厅 CRUD + 可视化座位配置
 */
@Service
public class HallService {

    private final HallMapper hallMapper;
    private final SeatMapper seatMapper;
    private final ScheduleMapper scheduleMapper;
    private final GyVenueMapper gyVenueMapper;

    public HallService(HallMapper hallMapper, SeatMapper seatMapper, ScheduleMapper scheduleMapper,
                       GyVenueMapper gyVenueMapper) {
        this.hallMapper = hallMapper;
        this.seatMapper = seatMapper;
        this.scheduleMapper = scheduleMapper;
        this.gyVenueMapper = gyVenueMapper;
    }

    /** 影厅列表（可按门店筛选），附带门店名称与有效座位数 */
    public List<Hall> list(Long venueId) {
        LambdaQueryWrapper<Hall> wrapper = new LambdaQueryWrapper<Hall>();
        if (venueId != null) {
            wrapper.eq(Hall::getVenueId, venueId);
        }
        wrapper.orderByAsc(Hall::getVenueId).orderByAsc(Hall::getId);
        List<Hall> halls = hallMapper.selectList(wrapper);
        Map<Long, String> venueNames = new HashMap<>();
        for (GyVenue venue : gyVenueMapper.selectList(null)) {
            venueNames.put(venue.getId(), venue.getName());
        }
        for (Hall hall : halls) {
            hall.setVenueName(venueNames.getOrDefault(hall.getVenueId(), ""));
            fillValidSeats(hall);
        }
        return halls;
    }

    @Transactional(rollbackFor = Exception.class)
    public Hall create(HallSaveDTO dto) {
        if (dto == null || dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new BusinessException("请输入影厅名称");
        }
        Long venueId = dto.getVenueId() == null ? 1L : dto.getVenueId();
        GyVenue venue = gyVenueMapper.selectById(venueId);
        if (venue == null) {
            throw new BusinessException("所属门店不存在");
        }
        if (venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("所属门店已停业，无法新增影厅");
        }
        String name = dto.getName().trim();
        if (name.length() > 30) {
            throw new BusinessException("影厅名称不能超过 30 个字符");
        }
        Long exists = hallMapper.selectCount(new LambdaQueryWrapper<Hall>()
                .eq(Hall::getVenueId, venueId).eq(Hall::getName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException("该门店下影厅名称已存在");
        }
        Integer rows = dto.getRowCount();
        Integer cols = dto.getColCount();
        if (rows == null || rows < 1 || rows > 26) {
            throw new BusinessException("行数需在 1-26 之间");
        }
        if (cols == null || cols < 1 || cols > 30) {
            throw new BusinessException("列数需在 1-30 之间");
        }
        Hall hall = new Hall();
        hall.setVenueId(venueId);
        hall.setName(name);
        hall.setType(dto.getType() == null || dto.getType().trim().isEmpty() ? "普通厅" : dto.getType().trim());
        hall.setRowCount(rows);
        hall.setColCount(cols);
        hall.setStatus(1);
        hallMapper.insert(hall);
        // 默认全部为普通座位
        for (int r = 1; r <= rows; r++) {
            for (int c = 1; c <= cols; c++) {
                Seat seat = new Seat();
                seat.setHallId(hall.getId());
                seat.setRowNum(r);
                seat.setColNum(c);
                seat.setSeatType(1);
                seatMapper.insert(seat);
            }
        }
        return getHall(hall.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Hall hall = hallMapper.selectById(id);
        if (hall == null) {
            throw new BusinessException("影厅不存在");
        }
        Long scheduleCount = scheduleMapper.selectCount(new LambdaQueryWrapper<Schedule>().eq(Schedule::getHallId, id));
        if (scheduleCount != null && scheduleCount > 0) {
            throw new BusinessException("该影厅下存在排片记录，无法删除");
        }
        seatMapper.delete(new LambdaQueryWrapper<Seat>().eq(Seat::getHallId, id));
        hallMapper.deleteById(id);
    }

    public SeatConfigVO getSeatConfig(Long hallId) {
        Hall hall = getHall(hallId);
        List<Seat> seats = seatMapper.selectList(new LambdaQueryWrapper<Seat>()
                .eq(Seat::getHallId, hallId).orderByAsc(Seat::getRowNum).orderByAsc(Seat::getColNum));
        SeatConfigVO vo = new SeatConfigVO();
        vo.setHallId(hall.getId());
        vo.setHallName(hall.getName());
        vo.setHallType(hall.getType());
        vo.setRows(hall.getRowCount());
        vo.setCols(hall.getColCount());
        vo.setValidSeats(hall.getValidSeats());
        vo.setSeats(seats);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public SeatConfigVO saveSeatConfig(Long hallId, SeatConfigDTO dto) {
        Hall hall = getHall(hallId);
        if (dto == null || dto.getSeats() == null || dto.getSeats().isEmpty()) {
            throw new BusinessException("座位配置不能为空");
        }
        int rows = hall.getRowCount();
        int cols = hall.getColCount();
        if (dto.getSeats().size() != rows * cols) {
            throw new BusinessException("座位数量与影厅行列数不匹配");
        }
        Set<String> seen = new HashSet<>();
        for (SeatConfigDTO.SeatItem item : dto.getSeats()) {
            if (item.getRowNum() == null || item.getColNum() == null) {
                throw new BusinessException("座位坐标不能为空");
            }
            if (item.getRowNum() < 1 || item.getRowNum() > rows || item.getColNum() < 1 || item.getColNum() > cols) {
                throw new BusinessException("座位坐标超出影厅范围");
            }
            Integer type = item.getSeatType() == null ? 1 : item.getSeatType();
            if (type < 0 || type > 3) {
                throw new BusinessException("座位类型不合法");
            }
            if (!seen.add(item.getRowNum() + "-" + item.getColNum())) {
                throw new BusinessException("座位坐标重复");
            }
            seatMapper.update(null, new LambdaUpdateWrapper<Seat>()
                    .eq(Seat::getHallId, hallId)
                    .eq(Seat::getRowNum, item.getRowNum())
                    .eq(Seat::getColNum, item.getColNum())
                    .set(Seat::getSeatType, type)
                    .set(Seat::getUpdateTime, LocalDateTime.now()));
        }
        return getSeatConfig(hallId);
    }

    private Hall getHall(Long id) {
        Hall hall = hallMapper.selectById(id);
        if (hall == null) {
            throw new BusinessException("影厅不存在");
        }
        fillValidSeats(hall);
        GyVenue venue = gyVenueMapper.selectById(hall.getVenueId());
        hall.setVenueName(venue == null ? "" : venue.getName());
        return hall;
    }

    private void fillValidSeats(Hall hall) {
        Long count = seatMapper.selectCount(new LambdaQueryWrapper<Seat>()
                .eq(Seat::getHallId, hall.getId()).gt(Seat::getSeatType, 0));
        hall.setValidSeats(count == null ? 0 : count.intValue());
    }
}
