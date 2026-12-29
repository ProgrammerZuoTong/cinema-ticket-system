package com.guangyu.cinema.vo;

import com.guangyu.cinema.entity.Seat;
import lombok.Data;

import java.util.List;

@Data
public class SeatConfigVO {
    private Long hallId;
    private String hallName;
    private String hallType;
    private Integer rows;
    private Integer cols;
    private Integer validSeats;
    private List<Seat> seats;
}
