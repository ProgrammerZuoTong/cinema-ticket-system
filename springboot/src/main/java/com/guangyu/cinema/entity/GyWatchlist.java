package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 影片标记（想看 / 看过，光屿电影自有功能）
 */
@Data
@TableName("gy_watchlist")
public class GyWatchlist {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long movieId;

    /** 1 想看 2 看过 */
    private Integer markType;

    private LocalDateTime createTime;
}
