package com.guangyu.cinema.dto.common;

import lombok.Data;

/** 分页查询基础参数 */
@Data
public class PageQuery {
    private Long page = 1L;
    private Long size = 10L;

    public Long getPage() {
        return page == null || page < 1 ? 1L : page;
    }

    public Long getSize() {
        if (size == null || size < 1) return 10L;
        return Math.min(size, 100L);
    }
}
