package com.guangyu.cinema.dto.hall;

import lombok.Data;

@Data
public class HallSaveDTO {
    /** 所属门店ID，缺省为 1（光屿中心店） */
    private Long venueId;
    private String name;
    private String type;
    private Integer rowCount;
    private Integer colCount;
}
