package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.common.enums.ScheduleStatus;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.entity.ScheduleSeat;
import com.guangyu.cinema.entity.Seat;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.mapper.ScheduleSeatMapper;
import com.guangyu.cinema.mapper.SeatMapper;
import com.guangyu.cinema.vo.CinemaDistrictVO;
import com.guangyu.cinema.vo.CinemaHallVO;
import com.guangyu.cinema.vo.CinemaRegionVO;
import com.guangyu.cinema.vo.CinemaScheduleVO;
import com.guangyu.cinema.vo.CinemaVenueVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 影院页服务：地区（城市/行政区/商圈）选择、门店与地址、影厅公开信息、跨影片排片表
 */
@Service
public class GyCinemaService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 默认门店：光屿中心店 */
    private static final long DEFAULT_VENUE_ID = 1L;

    private final GyVenueMapper venueMapper;
    private final HallMapper hallMapper;
    private final SeatMapper seatMapper;
    private final ScheduleMapper scheduleMapper;
    private final ScheduleSeatMapper scheduleSeatMapper;
    private final MovieMapper movieMapper;

    public GyCinemaService(GyVenueMapper venueMapper, HallMapper hallMapper, SeatMapper seatMapper,
                           ScheduleMapper scheduleMapper, ScheduleSeatMapper scheduleSeatMapper,
                           MovieMapper movieMapper) {
        this.venueMapper = venueMapper;
        this.hallMapper = hallMapper;
        this.seatMapper = seatMapper;
        this.scheduleMapper = scheduleMapper;
        this.scheduleSeatMapper = scheduleSeatMapper;
        this.movieMapper = movieMapper;
    }

    // ==================== 地区选择 ====================

    /**
     * 地区列表：城市（拼音首字母分组 + 热门标记）→ 行政区 → 商圈
     */
    public List<CinemaRegionVO> regions() {
        List<GyVenue> venues = activeVenues();
        Map<String, CinemaRegionVO> cityMap = new LinkedHashMap<>();
        Map<String, Map<String, List<String>>> areaMap = new LinkedHashMap<>();
        for (GyVenue v : venues) {
            CinemaRegionVO city = cityMap.get(v.getCityCode());
            if (city == null) {
                city = new CinemaRegionVO();
                city.setCode(v.getCityCode());
                city.setName(v.getCityName());
                city.setInitial(v.getCityInitial() == null ? "" : v.getCityInitial().toUpperCase());
                city.setHot(Boolean.TRUE);
                city.setDistricts(new ArrayList<>());
                cityMap.put(v.getCityCode(), city);
                areaMap.put(v.getCityCode(), new LinkedHashMap<>());
            }
            Map<String, List<String>> districts = areaMap.get(v.getCityCode());
            List<String> areas = districts.computeIfAbsent(v.getDistrict(), k -> new ArrayList<>());
            String area = v.getBusinessArea();
            if (area != null && !area.isBlank() && !areas.contains(area)) {
                areas.add(area);
            }
        }
        for (CinemaRegionVO city : cityMap.values()) {
            List<CinemaDistrictVO> districts = new ArrayList<>();
            for (Map.Entry<String, List<String>> e : areaMap.get(city.getCode()).entrySet()) {
                CinemaDistrictVO d = new CinemaDistrictVO();
                d.setName(e.getKey());
                d.setAreas(e.getValue());
                districts.add(d);
            }
            city.setDistricts(districts);
        }
        return new ArrayList<>(cityMap.values());
    }

    // ==================== 门店与地址 ====================

    /**
     * 门店列表（可按城市 / 行政区 / 商圈筛选），附今日场次与最低票价
     */
    public List<CinemaVenueVO> venues(String cityCode, String district, String area) {
        List<GyVenue> venues = activeVenues();
        if (cityCode != null && !cityCode.isBlank()) {
            String city = cityCode.trim();
            venues = venues.stream().filter(v -> city.equals(v.getCityCode())).collect(Collectors.toList());
        }
        if (district != null && !district.isBlank()) {
            String d = district.trim();
            venues = venues.stream().filter(v -> d.equals(v.getDistrict())).collect(Collectors.toList());
        }
        if (area != null && !area.isBlank()) {
            String a = area.trim();
            venues = venues.stream().filter(v -> a.equals(v.getBusinessArea())).collect(Collectors.toList());
        }
        List<CinemaVenueVO> result = new ArrayList<>();
        for (GyVenue v : venues) {
            result.add(buildVenueVO(v));
        }
        return result;
    }

    public CinemaVenueVO venue(Long id) {
        GyVenue venue = id == null ? null : venueMapper.selectById(id);
        if (venue == null || venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("门店不存在或已停业");
        }
        return buildVenueVO(venue);
    }

    private List<GyVenue> activeVenues() {
        return venueMapper.selectList(new LambdaQueryWrapper<GyVenue>()
                .eq(GyVenue::getStatus, 1)
                .orderByAsc(GyVenue::getSort).orderByAsc(GyVenue::getId));
    }

    private CinemaVenueVO buildVenueVO(GyVenue v) {
        CinemaVenueVO vo = new CinemaVenueVO();
        vo.setId(v.getId());
        vo.setName(v.getName());
        vo.setCityCode(v.getCityCode());
        vo.setCityName(v.getCityName());
        vo.setCityInitial(v.getCityInitial());
        vo.setDistrict(v.getDistrict());
        vo.setBusinessArea(v.getBusinessArea());
        vo.setAddress(v.getAddress());
        vo.setSubway(v.getSubway());
        vo.setPhone(v.getPhone());
        vo.setOpenHours(v.getOpenHours());
        vo.setTags(splitTags(v.getTags()));
        List<Hall> halls = venueHalls(v.getId());
        vo.setHallCount(halls.size());
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        int shows = 0;
        BigDecimal minPrice = null;
        if (!halls.isEmpty()) {
            List<Long> hallIds = halls.stream().map(Hall::getId).collect(Collectors.toList());
            List<Schedule> today = scheduleMapper.selectList(new LambdaQueryWrapper<Schedule>()
                    .in(Schedule::getHallId, hallIds)
                    .eq(Schedule::getStatus, ScheduleStatus.ON_SALE.getCode())
                    .ge(Schedule::getStartTime, dayStart)
                    .lt(Schedule::getStartTime, dayEnd)
                    .gt(Schedule::getStartTime, now));
            shows = today.size();
            for (Schedule s : today) {
                if (s.getPrice() != null && (minPrice == null || s.getPrice().compareTo(minPrice) < 0)) {
                    minPrice = s.getPrice();
                }
            }
        }
        vo.setTodayShows(shows);
        vo.setMinPrice(minPrice);
        return vo;
    }

    private List<Hall> venueHalls(Long venueId) {
        return hallMapper.selectList(new LambdaQueryWrapper<Hall>()
                .eq(Hall::getVenueId, venueId).eq(Hall::getStatus, 1).orderByAsc(Hall::getId));
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(tags.split("[,，]")).map(String::trim)
                .filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    // ==================== 影厅与排片 ====================

    /**
     * 门店影厅列表（venueId 缺省为光屿中心店）
     */
    public List<CinemaHallVO> halls(Long venueId) {
        long vid = resolveVenueId(venueId);
        List<CinemaHallVO> result = new ArrayList<>();
        for (Hall h : venueHalls(vid)) {
            CinemaHallVO vo = new CinemaHallVO();
            vo.setId(h.getId());
            vo.setName(h.getName());
            vo.setType(h.getType());
            vo.setRowCount(h.getRowCount());
            vo.setColCount(h.getColCount());
            Long seats = seatMapper.selectCount(new LambdaQueryWrapper<Seat>()
                    .eq(Seat::getHallId, h.getId()).gt(Seat::getSeatType, 0));
            vo.setTotalSeats(seats == null ? 0 : seats.intValue());
            result.add(vo);
        }
        return result;
    }

    /**
     * 门店排片表：某天、某影片（可选）、某门店（缺省光屿中心店）
     */
    public List<CinemaScheduleVO> schedules(String dateStr, Long movieId, Long venueId) {
        LocalDate date;
        try {
            date = (dateStr == null || dateStr.isBlank()) ? LocalDate.now() : LocalDate.parse(dateStr, DATE_FMT);
        } catch (Exception e) {
            throw new BusinessException("日期格式不正确");
        }
        long vid = resolveVenueId(venueId);
        List<Hall> halls = venueHalls(vid);
        if (halls.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> hallIds = halls.stream().map(Hall::getId).collect(Collectors.toList());
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        LambdaQueryWrapper<Schedule> wrapper = new LambdaQueryWrapper<Schedule>()
                .eq(Schedule::getStatus, ScheduleStatus.ON_SALE.getCode())
                .in(Schedule::getHallId, hallIds)
                .ge(Schedule::getStartTime, dayStart)
                .lt(Schedule::getStartTime, dayEnd)
                .orderByAsc(Schedule::getStartTime).orderByAsc(Schedule::getHallId);
        if (movieId != null) {
            wrapper.eq(Schedule::getMovieId, movieId);
        }
        List<Schedule> schedules = scheduleMapper.selectList(wrapper);
        LocalDateTime now = LocalDateTime.now();
        List<CinemaScheduleVO> result = new ArrayList<>();
        for (Schedule s : schedules) {
            Movie movie = movieMapper.selectById(s.getMovieId());
            Hall hall = hallMapper.selectById(s.getHallId());
            CinemaScheduleVO vo = new CinemaScheduleVO();
            vo.setId(s.getId());
            vo.setMovieId(s.getMovieId());
            vo.setMovieTitle(movie == null ? "" : movie.getTitle());
            vo.setMoviePoster(movie == null ? "" : movie.getPoster());
            vo.setDuration(movie == null ? 0 : movie.getDuration());
            vo.setVenueId(vid);
            vo.setHallId(s.getHallId());
            vo.setHallName(hall == null ? "" : hall.getName());
            vo.setHallType(hall == null ? "" : hall.getType());
            vo.setVersion(s.getVersion());
            vo.setStartTime(s.getStartTime());
            vo.setEndTime(s.getEndTime());
            vo.setPrice(s.getPrice());
            Long total = scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                    .eq(ScheduleSeat::getScheduleId, s.getId()).gt(ScheduleSeat::getSeatType, 0));
            Long remain = scheduleSeatMapper.selectCount(new LambdaQueryWrapper<ScheduleSeat>()
                    .eq(ScheduleSeat::getScheduleId, s.getId()).gt(ScheduleSeat::getSeatType, 0)
                    .eq(ScheduleSeat::getStatus, 0));
            vo.setTotalSeats(total == null ? 0 : total.intValue());
            vo.setRemainSeats(remain == null ? 0 : remain.intValue());
            vo.setStatus(s.getStartTime().isAfter(now) ? ScheduleStatus.ON_SALE.getCode() : ScheduleStatus.ENDED.getCode());
            result.add(vo);
        }
        return result;
    }

    private long resolveVenueId(Long venueId) {
        if (venueId == null) {
            venueId = DEFAULT_VENUE_ID;
        }
        GyVenue venue = venueMapper.selectById(venueId);
        if (venue == null) {
            throw new BusinessException("门店不存在");
        }
        if (venue.getStatus() == null || venue.getStatus() != 1) {
            throw new BusinessException("门店已停业，暂不售票");
        }
        return venueId;
    }
}
