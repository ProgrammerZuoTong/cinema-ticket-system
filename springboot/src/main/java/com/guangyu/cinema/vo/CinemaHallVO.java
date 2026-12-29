package com.guangyu.cinema.vo;

import lombok.Data;

/**
 * 影院影厅公开信息
 */
@Data
public class CinemaHallVO {
    private Long id;
    private String name;
    private String type;
    private Integer rowCount;
    private Integer colCount;
    /** 有效座位数（不含不可用座位） */
    private Integer totalSeats;
}
