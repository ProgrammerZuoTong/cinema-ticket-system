package com.guangyu.cinema.dto.schedule;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ScheduleCreateDTO {
    private Long movieId;
    private Long hallId;
    private LocalDateTime startTime;
    private BigDecimal price;
    private String version;
}
