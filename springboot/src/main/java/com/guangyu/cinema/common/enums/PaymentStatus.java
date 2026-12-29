package com.guangyu.cinema.common.enums;

import lombok.Getter;

/** 支付状态 */
@Getter
public enum PaymentStatus {
    PENDING(0, "待支付"),
    SUCCESS(1, "已支付"),
    REFUNDED(2, "已退款");

    private final Integer code;
    private final String label;

    PaymentStatus(Integer code, String label) {
        this.code = code;
        this.label = label;
    }
}
