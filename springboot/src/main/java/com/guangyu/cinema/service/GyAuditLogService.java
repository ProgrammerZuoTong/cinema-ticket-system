package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.audit.GyAuditLogQueryDTO;
import com.guangyu.cinema.entity.GyAuditLog;
import com.guangyu.cinema.mapper.GyAuditLogMapper;
import com.guangyu.cinema.vo.GyAuditLogVO;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 后台操作日志服务
 */
@Service
public class GyAuditLogService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final GyAuditLogMapper gyAuditLogMapper;

    public GyAuditLogService(GyAuditLogMapper gyAuditLogMapper) {
        this.gyAuditLogMapper = gyAuditLogMapper;
    }

    public void record(Long operatorId, String operatorName, String module, String action,
                       String targetId, String detail, String ip) {
        GyAuditLog log = new GyAuditLog();
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        log.setModule(trim(module, 30));
        log.setAction(trim(action, 30));
        log.setTargetId(trim(targetId, 64));
        log.setDetail(trim(detail, 500));
        log.setIp(trim(ip, 45));
        log.setCreateTime(LocalDateTime.now());
        gyAuditLogMapper.insert(log);
    }

    public PageResult<GyAuditLogVO> page(GyAuditLogQueryDTO query) {
        if (query == null) {
            query = new GyAuditLogQueryDTO();
        }
        LambdaQueryWrapper<GyAuditLog> wrapper = new LambdaQueryWrapper<>();
        if (query.getModule() != null && !query.getModule().isBlank()) {
            wrapper.eq(GyAuditLog::getModule, query.getModule().trim());
        }
        if (query.getKeyword() != null && !query.getKeyword().isBlank()) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like(GyAuditLog::getDetail, kw)
                    .or().like(GyAuditLog::getOperatorName, kw)
                    .or().like(GyAuditLog::getTargetId, kw)
                    .or().like(GyAuditLog::getAction, kw));
        }
        if (query.getStartDate() != null && !query.getStartDate().isBlank()) {
            wrapper.ge(GyAuditLog::getCreateTime, parseDate(query.getStartDate(), "开始日期").atStartOfDay());
        }
        if (query.getEndDate() != null && !query.getEndDate().isBlank()) {
            wrapper.le(GyAuditLog::getCreateTime, parseDate(query.getEndDate(), "结束日期").atTime(23, 59, 59));
        }
        wrapper.orderByDesc(GyAuditLog::getCreateTime).orderByDesc(GyAuditLog::getId);
        Page<GyAuditLog> page = new Page<>(query.getPage(), query.getSize());
        Page<GyAuditLog> result = gyAuditLogMapper.selectPage(page, wrapper);
        List<GyAuditLogVO> records = result.getRecords().stream().map(item -> {
            GyAuditLogVO vo = new GyAuditLogVO();
            vo.setId(item.getId());
            vo.setOperatorId(item.getOperatorId());
            vo.setOperatorName(item.getOperatorName());
            vo.setModule(item.getModule());
            vo.setAction(item.getAction());
            vo.setTargetId(item.getTargetId());
            vo.setDetail(item.getDetail());
            vo.setIp(item.getIp());
            vo.setCreateTime(item.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private String trim(String value, int max) {
        if (value == null) {
            return "";
        }
        String s = value.trim();
        return s.length() <= max ? s : s.substring(0, max);
    }

    private LocalDate parseDate(String value, String label) {
        try {
            return LocalDate.parse(value.trim(), DATE_FMT);
        } catch (Exception e) {
            throw new BusinessException(label + "格式不正确，应为 yyyy-MM-dd");
        }
    }
}
