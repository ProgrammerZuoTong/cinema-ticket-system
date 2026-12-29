package com.guangyu.cinema.dto.movie;

import com.guangyu.cinema.dto.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class MovieQueryDTO extends PageQuery {
    private String keyword;
    private String category;
    private Integer status;
    /** default / score / heat / release */
    private String sort = "default";
}
