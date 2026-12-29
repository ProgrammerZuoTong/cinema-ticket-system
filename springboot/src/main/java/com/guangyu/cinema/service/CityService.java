package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.city.CitySaveDTO;
import com.guangyu.cinema.entity.GyCity;
import com.guangyu.cinema.entity.GyVenue;
import com.guangyu.cinema.mapper.CityMapper;
import com.guangyu.cinema.mapper.GyVenueMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 城市服务：后台城市管理（新增/编辑/删除/列表）
 */
@Service
public class CityService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z0-9_-]{2,40}$");
    private static final Pattern INITIAL_PATTERN = Pattern.compile("^[A-Za-z]$");

    private final CityMapper cityMapper;
    private final GyVenueMapper venueMapper;

    public CityService(CityMapper cityMapper, GyVenueMapper venueMapper) {
        this.cityMapper = cityMapper;
        this.venueMapper = venueMapper;
    }

    public List<GyCity> list() {
        return cityMapper.selectList(new LambdaQueryWrapper<GyCity>()
                .orderByAsc(GyCity::getSort).orderByAsc(GyCity::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public GyCity create(CitySaveDTO dto) {
        validate(dto);
        String code = dto.getCode().trim().toLowerCase(Locale.ROOT);
        Long exists = cityMapper.selectCount(new LambdaQueryWrapper<GyCity>().eq(GyCity::getCode, code));
        if (exists != null && exists > 0) {
            throw new BusinessException("城市编码已存在");
        }
        Long sameName = cityMapper.selectCount(new LambdaQueryWrapper<GyCity>().eq(GyCity::getName, dto.getName().trim()));
        if (sameName != null && sameName > 0) {
            throw new BusinessException("城市名称已存在");
        }
        GyCity city = new GyCity();
        city.setCode(code);
        city.setName(dto.getName().trim());
        city.setInitial(dto.getInitial().trim().toUpperCase(Locale.ROOT));
        city.setSort(dto.getSort() == null ? nextSort() : dto.getSort());
        cityMapper.insert(city);
        return cityMapper.selectById(city.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public GyCity update(CitySaveDTO dto) {
        if (dto == null || dto.getId() == null) {
            throw new BusinessException("请选择要编辑的城市");
        }
        GyCity city = cityMapper.selectById(dto.getId());
        if (city == null) {
            throw new BusinessException("城市不存在");
        }
        validate(dto);
        String code = dto.getCode().trim().toLowerCase(Locale.ROOT);
        Long exists = cityMapper.selectCount(new LambdaQueryWrapper<GyCity>()
                .eq(GyCity::getCode, code).ne(GyCity::getId, dto.getId()));
        if (exists != null && exists > 0) {
            throw new BusinessException("城市编码已存在");
        }
        Long sameName = cityMapper.selectCount(new LambdaQueryWrapper<GyCity>()
                .eq(GyCity::getName, dto.getName().trim()).ne(GyCity::getId, dto.getId()));
        if (sameName != null && sameName > 0) {
            throw new BusinessException("城市名称已存在");
        }
        // 城市编码变更时同步更新门店，避免门店仍指向旧城市
        if (!Objects.equals(city.getCode(), code)) {
            Long used = venueMapper.selectCount(new LambdaQueryWrapper<GyVenue>().eq(GyVenue::getCityCode, city.getCode()));
            if (used != null && used > 0) {
                throw new BusinessException("该城市下已有门店，不能修改城市编码");
            }
        }
        city.setCode(code);
        city.setName(dto.getName().trim());
        city.setInitial(dto.getInitial().trim().toUpperCase(Locale.ROOT));
        if (dto.getSort() != null) {
            city.setSort(dto.getSort());
        }
        cityMapper.updateById(city);
        // 城市名称/首字母变化时同步门店，保证前台地区聚合显示一致
        venueMapper.update(null, new LambdaUpdateWrapper<GyVenue>()
                .eq(GyVenue::getCityCode, code)
                .set(GyVenue::getCityName, city.getName())
                .set(GyVenue::getCityInitial, city.getInitial()));
        return cityMapper.selectById(city.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        GyCity city = cityMapper.selectById(id);
        if (city == null) {
            throw new BusinessException("城市不存在");
        }
        Long used = venueMapper.selectCount(new LambdaQueryWrapper<GyVenue>().eq(GyVenue::getCityCode, city.getCode()));
        if (used != null && used > 0) {
            throw new BusinessException("该城市下存在门店，请先删除或迁移门店");
        }
        cityMapper.deleteById(id);
    }

    private int nextSort() {
        return list().stream().map(GyCity::getSort).filter(Objects::nonNull)
                .max(Integer::compareTo).orElse(0) + 1;
    }

    private void validate(CitySaveDTO dto) {
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        if (dto.getCode() == null || dto.getCode().trim().isEmpty()) {
            throw new BusinessException("请输入城市编码");
        }
        if (!CODE_PATTERN.matcher(dto.getCode().trim().toLowerCase(Locale.ROOT)).matches()) {
            throw new BusinessException("城市编码需为 2-40 位小写字母、数字、下划线或短横线");
        }
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new BusinessException("请输入城市名称");
        }
        if (dto.getName().trim().length() > 40) {
            throw new BusinessException("城市名称不能超过 40 个字符");
        }
        if (dto.getInitial() == null || !INITIAL_PATTERN.matcher(dto.getInitial().trim()).matches()) {
            throw new BusinessException("城市首字母需为 1 个英文字母");
        }
        if (dto.getSort() != null && (dto.getSort() < 0 || dto.getSort() > 999)) {
            throw new BusinessException("排序需在 0-999 之间");
        }
    }
}
