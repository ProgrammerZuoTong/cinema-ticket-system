package com.guangyu.cinema.dto.schedule;

import com.guangyu.cinema.dto.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ScheduleQueryDTO extends PageQuery {
    private String startDate;
    private String endDate;
    private Integer status;
    /** 门店ID（按门店筛选排片，通过影厅关联） */
    private Long venueId;
}
