package com.guangyu.cinema.dto.order;

import com.guangyu.cinema.dto.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class OrderQueryDTO extends PageQuery {
    private Integer status;
    private String orderNo;
}
