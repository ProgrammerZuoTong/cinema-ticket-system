package com.guangyu.cinema.dto.audit;

import com.guangyu.cinema.dto.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class GyAuditLogQueryDTO extends PageQuery {
    private String module;
    private String keyword;
    /** 开始日期 yyyy-MM-dd */
    private String startDate;
    /** 结束日期 yyyy-MM-dd */
    private String endDate;
}
