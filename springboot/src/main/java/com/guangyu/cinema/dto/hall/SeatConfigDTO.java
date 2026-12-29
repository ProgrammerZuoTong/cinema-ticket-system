package com.guangyu.cinema.dto.hall;

import lombok.Data;

import java.util.List;

@Data
public class SeatConfigDTO {
    private List<SeatItem> seats;

    @Data
    public static class SeatItem {
        private Integer rowNum;
        private Integer colNum;
        private Integer seatType;
    }
}
