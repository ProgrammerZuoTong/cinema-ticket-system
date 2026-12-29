package com.guangyu.cinema.common.enums;

import lombok.Getter;

/** 订单状态 */
@Getter
public enum OrderStatus {
    PENDING(0, "待支付"),
    PAID(1, "已支付"),
    REFUNDED(2, "已退票"),
    COMPLETED(3, "已完成"),
    CANCELLED(4, "已取消");

    private final Integer code;
    private final String label;

    OrderStatus(Integer code, String label) {
        this.code = code;
        this.label = label;
    }

    public static OrderStatus of(Integer code) {
        for (OrderStatus s : values()) {
            if (s.code.equals(code)) {
                return s;
            }
        }
        return null;
    }
}
