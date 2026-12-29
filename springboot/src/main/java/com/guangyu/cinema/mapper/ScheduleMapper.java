package com.guangyu.cinema.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guangyu.cinema.entity.Schedule;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ScheduleMapper extends BaseMapper<Schedule> {

    /** 查询同一影厅在 [start, end) 时段内未取消的冲突排片 */
    List<Schedule> selectConflicts(@Param("hallId") Long hallId,
                                   @Param("start") LocalDateTime start,
                                   @Param("end") LocalDateTime end,
                                   @Param("excludeId") Long excludeId);
}
