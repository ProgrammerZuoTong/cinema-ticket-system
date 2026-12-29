package com.guangyu.cinema.dto.order;

import lombok.Data;

@Data
public class PayDTO {
    private String orderNo;
    /** ALIPAY / WECHAT */
    private String payMethod;
}
