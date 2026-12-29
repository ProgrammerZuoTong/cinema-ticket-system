package com.guangyu.cinema.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guangyu.cinema.entity.ScheduleSeat;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface ScheduleSeatMapper extends BaseMapper<ScheduleSeat> {

    /** 乐观双检 + 版本号自增的原子更新（防超卖核心） */
    @Update("UPDATE gy_schedule_seat SET status = #{target}, version = version + 1, update_time = NOW() " +
            "WHERE id = #{id} AND status = #{expect}")
    int casUpdate(@Param("id") Long id, @Param("expect") Integer expect, @Param("target") Integer target);
}
