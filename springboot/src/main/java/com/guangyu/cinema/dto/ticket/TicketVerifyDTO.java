package com.guangyu.cinema.dto.ticket;

import lombok.Data;

/** 闸机核验入参：二维码内容/令牌/票号 */
@Data
public class TicketVerifyDTO {
    private String code;
}
