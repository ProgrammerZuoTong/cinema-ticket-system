package com.guangyu.cinema.common.enums;

import lombok.Getter;

/** 支付方式 */
@Getter
public enum PayMethod {
    ALIPAY("支付宝"),
    WECHAT("微信支付");

    private final String label;

    PayMethod(String label) {
        this.label = label;
    }
}
