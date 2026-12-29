package com.guangyu.cinema.service;

import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.entity.GyPriceConfig;
import com.guangyu.cinema.mapper.PriceConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 价格策略：前排/中排/后排分区系数 + 情侣/VIP 特殊座位系数。
 * 最终座位单价 = 排片票价 × 分区系数 × 座位类型系数；关闭策略时统一按排片票价。
 */
@Service
public class PricingService {

    private final PriceConfigMapper priceConfigMapper;

    public PricingService(PriceConfigMapper priceConfigMapper) {
        this.priceConfigMapper = priceConfigMapper;
    }

    /** 当前价格策略（单行配置，缺失时返回默认值） */
    public GyPriceConfig current() {
        GyPriceConfig cfg = priceConfigMapper.selectById(1L);
        if (cfg != null) {
            return cfg;
        }
        cfg = new GyPriceConfig();
        cfg.setId(1L);
        cfg.setName("默认价格策略");
        cfg.setFrontRatio(new BigDecimal("0.90"));
        cfg.setMiddleRatio(new BigDecimal("1.00"));
        cfg.setBackRatio(new BigDecimal("0.90"));
        cfg.setCoupleRatio(new BigDecimal("1.20"));
        cfg.setVipRatio(new BigDecimal("1.30"));
        cfg.setFrontPercent(new BigDecimal("25.00"));
        cfg.setBackPercent(new BigDecimal("25.00"));
        cfg.setEnabled(1);
        return cfg;
    }

    @Transactional(rollbackFor = Exception.class)
    public GyPriceConfig update(GyPriceConfig input) {
        if (input == null) {
            throw new BusinessException("请求参数不能为空");
        }
        GyPriceConfig cfg = current();
        if (input.getName() != null) {
            String name = input.getName().trim();
            if (name.isEmpty() || name.length() > 40) {
                throw new BusinessException("策略名称需为 1-40 个字符");
            }
            cfg.setName(name);
        }
        cfg.setFrontRatio(ratio(input.getFrontRatio(), "前排系数", cfg.getFrontRatio()));
        cfg.setMiddleRatio(ratio(input.getMiddleRatio(), "中排系数", cfg.getMiddleRatio()));
        cfg.setBackRatio(ratio(input.getBackRatio(), "后排系数", cfg.getBackRatio()));
        cfg.setCoupleRatio(ratio(input.getCoupleRatio(), "情侣座系数", cfg.getCoupleRatio()));
        cfg.setVipRatio(ratio(input.getVipRatio(), "VIP 座系数", cfg.getVipRatio()));
        cfg.setFrontPercent(percent(input.getFrontPercent(), "前排占比", cfg.getFrontPercent()));
        cfg.setBackPercent(percent(input.getBackPercent(), "后排占比", cfg.getBackPercent()));
        if (cfg.getFrontPercent().add(cfg.getBackPercent()).compareTo(new BigDecimal("90")) > 0) {
            throw new BusinessException("前排与后排占比之和不能超过 90%");
        }
        BigDecimal maxZone = cfg.getFrontRatio().max(cfg.getMiddleRatio()).max(cfg.getBackRatio());
        BigDecimal maxSeat = cfg.getCoupleRatio().max(cfg.getVipRatio());
        if (maxZone.multiply(maxSeat).compareTo(new BigDecimal("5.00")) > 0) {
            throw new BusinessException("分区系数 × 座位类型系数不能超过 5 倍，请调整系数");
        }
        if (input.getEnabled() != null) {
            if (input.getEnabled() != 0 && input.getEnabled() != 1) {
                throw new BusinessException("启用状态不合法");
            }
            cfg.setEnabled(input.getEnabled());
        }
        GyPriceConfig existing = priceConfigMapper.selectById(1L);
        if (existing == null) {
            cfg.setId(1L);
            priceConfigMapper.insert(cfg);
        } else {
            priceConfigMapper.updateById(cfg);
        }
        return current();
    }

    /** 座位所在价格分区：front / middle / back */
    public String zoneOf(int rowNum, int rows) {
        return zoneOf(rowNum, rows, current());
    }

    public String zoneOf(int rowNum, int rows, GyPriceConfig cfg) {
        if (rows <= 0) {
            return "middle";
        }
        int frontRows = Math.max(0, Math.round(rows * cfg.getFrontPercent().floatValue() / 100f));
        int backRows = Math.max(0, Math.round(rows * cfg.getBackPercent().floatValue() / 100f));
        if (rowNum <= frontRows) {
            return "front";
        }
        if (rowNum > rows - backRows) {
            return "back";
        }
        return "middle";
    }

    /** 计算单个座位价格 */
    public BigDecimal priceOf(BigDecimal basePrice, int rowNum, int rows, int seatType) {
        return priceOf(basePrice, rowNum, rows, seatType, current());
    }

    public BigDecimal priceOf(BigDecimal basePrice, int rowNum, int rows, int seatType, GyPriceConfig cfg) {
        BigDecimal base = basePrice == null ? BigDecimal.ZERO : basePrice;
        if (cfg.getEnabled() == null || cfg.getEnabled() != 1) {
            return base.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal factor;
        String zone = zoneOf(rowNum, rows, cfg);
        if ("front".equals(zone)) {
            factor = cfg.getFrontRatio();
        } else if ("back".equals(zone)) {
            factor = cfg.getBackRatio();
        } else {
            factor = cfg.getMiddleRatio();
        }
        if (seatType == 2) {
            factor = factor.multiply(cfg.getCoupleRatio());
        } else if (seatType == 3) {
            factor = factor.multiply(cfg.getVipRatio());
        }
        // 防止极端系数叠乘出天价：总系数最多 5 倍
        if (factor.compareTo(new BigDecimal("5.00")) > 0) {
            factor = new BigDecimal("5.00");
        }
        BigDecimal price = base.multiply(factor).setScale(2, RoundingMode.HALF_UP);
        return price.compareTo(new BigDecimal("0.01")) < 0 ? new BigDecimal("0.01") : price;
    }

    private BigDecimal ratio(BigDecimal value, String label, BigDecimal fallback) {
        if (value == null) {
            return fallback;
        }
        if (value.compareTo(new BigDecimal("0.50")) < 0 || value.compareTo(new BigDecimal("3.00")) > 0) {
            throw new BusinessException(label + "需在 0.50-3.00 之间");
        }
        return value;
    }

    private BigDecimal percent(BigDecimal value, String label, BigDecimal fallback) {
        if (value == null) {
            return fallback;
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(new BigDecimal("45")) > 0) {
            throw new BusinessException(label + "需在 0-45 之间");
        }
        return value;
    }
}
