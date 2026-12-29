package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.hall.HallSaveDTO;
import com.guangyu.cinema.dto.venue.VenueSaveDTO;
import com.guangyu.cinema.entity.GyCity;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.entity.Hall;
import com.guangyu.cinema.mapper.CityMapper;
import com.guangyu.cinema.mapper.GyVenueMapper;
import com.guangyu.cinema.mapper.HallMapper;
import com.guangyu.cinema.vo.VenueManageVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 后台门店管理服务：门店 CRUD + 新增自动初始化影厅 + 地区汇总。
 */
@Service
public class VenueManageService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[\\d\\-+() ]{6,20}$");

    private final GyVenueMapper venueMapper;
    private final CityMapper cityMapper;
    private final HallMapper hallMapper;
    private final HallService hallService;

    public VenueManageService(GyVenueMapper venueMapper, CityMapper cityMapper, HallMapper hallMapper,
                              HallService hallService) {
        this.venueMapper = venueMapper;
        this.cityMapper = cityMapper;
        this.hallMapper = hallMapper;
        this.hallService = hallService;
    }

    /** 门店列表（可按城市筛选），附影厅数 */
    public List<VenueManageVO> list(String cityCode) {
        LambdaQueryWrapper<GyVenue> wrapper = new LambdaQueryWrapper<>();
        if (cityCode != null && !cityCode.isBlank()) {
            wrapper.eq(GyVenue::getCityCode, cityCode.trim());
        }
        wrapper.orderByAsc(GyVenue::getSort).orderByAsc(GyVenue::getId);
        List<GyVenue> venues = venueMapper.selectList(wrapper);
        List<VenueManageVO> result = new ArrayList<>();
        for (GyVenue v : venues) {
            result.add(toVO(v));
        }
        return result;
    }

    /** 城市选项（来自城市管理表，供门店下拉框） */
    public List<Map<String, String>> cities() {
        List<GyCity> cities = cityMapper.selectList(new LambdaQueryWrapper<GyCity>()
                .orderByAsc(GyCity::getSort).orderByAsc(GyCity::getId));
        List<Map<String, String>> result = new ArrayList<>();
        for (GyCity city : cities) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("code", city.getCode());
            item.put("name", city.getName() == null ? city.getCode() : city.getName());
            item.put("initial", city.getInitial() == null ? "" : city.getInitial());
            result.add(item);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public GyVenue create(VenueSaveDTO dto) {
        validate(dto);
        GyCity city = requireCity(dto.getCityCode());
        // 同城市下门店名唯一（城市编码统一小写，避免大小写绕过）
        Long exists = venueMapper.selectCount(new LambdaQueryWrapper<GyVenue>()
                .eq(GyVenue::getCityCode, city.getCode())
                .eq(GyVenue::getName, dto.getName().trim()));
        if (exists != null && exists > 0) {
            throw new BusinessException("该城市下已存在同名门店");
        }
        GyVenue venue = new GyVenue();
        fill(venue, dto, city);
        if (venue.getSort() == null) {
            Integer max = venueMapper.selectList(null).stream()
                    .map(GyVenue::getSort).filter(s -> s != null).max(Integer::compareTo).orElse(0);
            venue.setSort(max + 1);
        }
        if (venue.getStatus() == null) venue.setStatus(1);
        venueMapper.insert(venue);

        // 新增门店自动初始化影厅（含座位）
        if (Boolean.TRUE.equals(dto.getInitHall())) {
            HallSaveDTO hallDto = new HallSaveDTO();
            hallDto.setVenueId(venue.getId());
            hallDto.setName("1号厅");
            hallDto.setType("普通厅");
            hallDto.setRowCount(dto.getHallRows() == null ? 8 : dto.getHallRows());
            hallDto.setColCount(dto.getHallCols() == null ? 10 : dto.getHallCols());
            hallService.create(hallDto);
        }
        return venue;
    }

    @Transactional(rollbackFor = Exception.class)
    public GyVenue update(VenueSaveDTO dto) {
        if (dto == null || dto.getId() == null) {
            throw new BusinessException("请选择要编辑的门店");
        }
        GyVenue venue = venueMapper.selectById(dto.getId());
        if (venue == null) {
            throw new BusinessException("门店不存在");
        }
        validate(dto);
        GyCity city = requireCity(dto.getCityCode());
        Long exists = venueMapper.selectCount(new LambdaQueryWrapper<GyVenue>()
                .eq(GyVenue::getCityCode, city.getCode())
                .eq(GyVenue::getName, dto.getName().trim())
                .ne(GyVenue::getId, dto.getId()));
        if (exists != null && exists > 0) {
            throw new BusinessException("该城市下已存在同名门店");
        }
        fill(venue, dto, city);
        venueMapper.updateById(venue);
        return venue;
    }

    /** 启用/停用门店（停用后前台不再展示） */
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id) {
        GyVenue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException("门店不存在");
        }
        venue.setStatus(venue.getStatus() != null && venue.getStatus() == 1 ? 0 : 1);
        venueMapper.updateById(venue);
    }

    /** 删除门店：存在影厅或排片时禁止删除，提示先清理 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        GyVenue venue = venueMapper.selectById(id);
        if (venue == null) {
            throw new BusinessException("门店不存在");
        }
        List<Hall> halls = hallMapper.selectList(new LambdaQueryWrapper<Hall>().eq(Hall::getVenueId, id));
        if (halls != null && !halls.isEmpty()) {
            throw new BusinessException("该门店下存在影厅，请先删除影厅");
        }
        venueMapper.deleteById(id);
    }

    private void validate(VenueSaveDTO dto) {
        if (dto == null) throw new BusinessException("请求参数不能为空");
        if (isBlank(dto.getName())) throw new BusinessException("请输入门店名称");
        if (dto.getName().trim().length() > 40) throw new BusinessException("门店名称不能超过 40 个字符");
        if (isBlank(dto.getCityCode())) throw new BusinessException("请输入城市编码");
        if (dto.getCityCode().trim().length() > 40) throw new BusinessException("城市编码不能超过 40 个字符");
        if (isBlank(dto.getDistrict())) throw new BusinessException("请输入行政区");
        if (dto.getDistrict().trim().length() > 40) throw new BusinessException("行政区不能超过 40 个字符");
        if (dto.getBusinessArea() != null && dto.getBusinessArea().trim().length() > 40) {
            throw new BusinessException("商圈不能超过 40 个字符");
        }
        if (isBlank(dto.getAddress())) throw new BusinessException("请输入详细地址");
        if (dto.getAddress().trim().length() > 200) throw new BusinessException("详细地址不能超过 200 个字符");
        if (dto.getSubway() != null && dto.getSubway().trim().length() > 120) {
            throw new BusinessException("交通指引不能超过 120 个字符");
        }
        if (dto.getOpenHours() != null && dto.getOpenHours().trim().length() > 40) {
            throw new BusinessException("营业时间不能超过 40 个字符");
        }
        if (dto.getTags() != null && dto.getTags().trim().length() > 255) {
            throw new BusinessException("设施标签不能超过 255 个字符");
        }
        String phone = dto.getPhone() == null ? "" : dto.getPhone().trim();
        if (phone.length() > 30) throw new BusinessException("联系电话不能超过 30 个字符");
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("联系电话格式不正确");
        }
        if (dto.getStatus() != null && dto.getStatus() != 0 && dto.getStatus() != 1) {
            throw new BusinessException("门店状态不合法");
        }
        if (dto.getSort() != null && (dto.getSort() < 0 || dto.getSort() > 999)) {
            throw new BusinessException("排序需在 0-999 之间");
        }
    }

    /** 门店必须归属城市管理里已存在的城市 */
    private GyCity requireCity(String cityCode) {
        GyCity city = cityMapper.selectOne(new LambdaQueryWrapper<GyCity>()
                .eq(GyCity::getCode, cityCode.trim().toLowerCase(java.util.Locale.ROOT)));
        if (city == null) {
            throw new BusinessException("城市不存在，请先在「城市管理」中新增城市");
        }
        return city;
    }

    private void fill(GyVenue v, VenueSaveDTO dto, GyCity city) {
        v.setName(dto.getName().trim());
        v.setCityCode(city.getCode());
        v.setCityName(city.getName());
        v.setCityInitial(city.getInitial());
        v.setDistrict(trimToNull(dto.getDistrict()));
        v.setBusinessArea(trimToNull(dto.getBusinessArea()));
        v.setAddress(trimToNull(dto.getAddress()));
        v.setSubway(trimToNull(dto.getSubway()));
        v.setPhone(trimToNull(dto.getPhone()));
        v.setOpenHours(trimToNull(dto.getOpenHours()));
        v.setTags(trimToNull(dto.getTags()));
        if (dto.getSort() != null) v.setSort(dto.getSort());
        if (dto.getStatus() != null) v.setStatus(dto.getStatus());
    }

    private VenueManageVO toVO(GyVenue v) {
        VenueManageVO vo = new VenueManageVO();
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
        vo.setTags(v.getTags());
        vo.setSort(v.getSort());
        vo.setStatus(v.getStatus());
        Long halls = hallMapper.selectCount(new LambdaQueryWrapper<Hall>().eq(Hall::getVenueId, v.getId()));
        vo.setHallCount(halls == null ? 0 : halls.intValue());
        return vo;
    }

    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
    private String trimToNull(String s) { return s == null || s.trim().isEmpty() ? null : s.trim(); }
}
