package com.guangyu.cinema.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.dto.movie.MovieQueryDTO;
import com.guangyu.cinema.entity.Movie;
import org.apache.ibatis.annotations.Param;

public interface MovieMapper extends BaseMapper<Movie> {

    /** 电影分页查询（支持分类 FIND_IN_SET 过滤与多维度排序） */
    IPage<Movie> selectMoviePage(Page<Movie> page, @Param("q") MovieQueryDTO q);
}
