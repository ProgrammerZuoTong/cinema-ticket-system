package com.guangyu.cinema.vo;

import com.guangyu.cinema.entity.Category;
import com.guangyu.cinema.entity.Movie;
import lombok.Data;

import java.util.List;

@Data
public class HomeVO {
    /** 轮播推荐（热映高分/高热度） */
    private List<Movie> banners;
    /** 正在热映（前 4 部） */
    private List<Movie> hotMovies;
    /** 即将上映 */
    private List<Movie> comingMovies;
    /** 分类导航 */
    private List<Category> categories;
    /** 好评榜 */
    private List<Movie> rankings;
}
