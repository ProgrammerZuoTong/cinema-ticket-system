package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 影厅
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_hall")
public class Hall extends BaseEntity {

    /** 所属门店ID（gy_venue.id） */
    private Long venueId;

    private String name;

    /** IMAX / 4DX / 普通厅 等 */
    private String type;

    private Integer rowCount;

    private Integer colCount;

    /** 1 正常 0 停用 */
    private Integer status;

    /** 有效座位数（非数据库字段） */
    @TableField(exist = false)
    private Integer validSeats;

    /** 所属门店名称（非数据库字段） */
    @TableField(exist = false)
    private String venueName;
}
