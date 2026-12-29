package com.guangyu.cinema.common.enums;

import lombok.Getter;

/** 排片状态 */
@Getter
public enum ScheduleStatus {
    CANCELLED(0, "已取消"),
    ON_SALE(1, "可售"),
    ENDED(2, "已结束");

    private final Integer code;
    private final String label;

    ScheduleStatus(Integer code, String label) {
        this.code = code;
        this.label = label;
    }
}
