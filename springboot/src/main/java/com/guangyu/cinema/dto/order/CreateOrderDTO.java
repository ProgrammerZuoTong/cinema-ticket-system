package com.guangyu.cinema.dto.order;

import lombok.Data;

import java.util.List;

@Data
public class CreateOrderDTO {
    private Long scheduleId;
    private List<Long> seatIds;
}
