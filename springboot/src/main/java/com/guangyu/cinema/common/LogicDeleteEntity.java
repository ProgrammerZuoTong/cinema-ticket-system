package com.guangyu.cinema.common;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 逻辑删除基础实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LogicDeleteEntity extends BaseEntity {

    /** 逻辑删除标记：0 未删除 1 已删除 */
    @TableLogic
    private Integer isDeleted;
}
