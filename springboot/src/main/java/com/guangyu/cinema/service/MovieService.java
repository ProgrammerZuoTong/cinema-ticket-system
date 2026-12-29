package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.constant.CommonConstant;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.movie.MovieQueryDTO;
import com.guangyu.cinema.dto.movie.MovieSaveDTO;
import com.guangyu.cinema.entity.Category;
import com.guangyu.cinema.entity.Comment;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.Schedule;
import com.guangyu.cinema.mapper.CommentMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.ScheduleMapper;
import com.guangyu.cinema.vo.HomeVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 电影服务：首页数据、前台列表/详情、后台 CRUD
 */
@Service
public class MovieService {

    private final MovieMapper movieMapper;
    private final CommentMapper commentMapper;
    private final ScheduleMapper scheduleMapper;
    private final OrderMapper orderMapper;
    private final CategoryService categoryService;

    public MovieService(MovieMapper movieMapper, CommentMapper commentMapper,
                        ScheduleMapper scheduleMapper, OrderMapper orderMapper,
                        CategoryService categoryService) {
        this.movieMapper = movieMapper;
        this.commentMapper = commentMapper;
        this.scheduleMapper = scheduleMapper;
        this.orderMapper = orderMapper;
        this.categoryService = categoryService;
    }

    /**
     * 首页聚合数据：轮播、正在热映、即将上映、分类、好评榜
     */
    public HomeVO home() {
        HomeVO vo = new HomeVO();
        LambdaQueryWrapper<Movie> showing = new LambdaQueryWrapper<Movie>()
                .eq(Movie::getStatus, 1).orderByDesc(Movie::getHeat).orderByDesc(Movie::getScore);
        vo.setBanners(movieMapper.selectList(showing.clone().last("LIMIT 5")));
        vo.setHotMovies(movieMapper.selectList(new LambdaQueryWrapper<Movie>()
                .eq(Movie::getStatus, 1).orderByDesc(Movie::getHeat).orderByDesc(Movie::getScore).last("LIMIT 4")));
        vo.setComingMovies(movieMapper.selectList(new LambdaQueryWrapper<Movie>()
                .eq(Movie::getStatus, 0).orderByAsc(Movie::getReleaseDate).last("LIMIT 8")));
        vo.setCategories(categoryService.list());
        vo.setRankings(movieMapper.selectList(new LambdaQueryWrapper<Movie>()
                .eq(Movie::getStatus, 1).orderByDesc(Movie::getScore).orderByDesc(Movie::getHeat).last("LIMIT 7")));
        return vo;
    }

    /**
     * 前台电影分页（分类 / 状态 / 关键词 / 排序）
     */
    public PageResult<Movie> page(MovieQueryDTO dto) {
        if (dto == null) {
            dto = new MovieQueryDTO();
        }
        Page<Movie> page = new Page<>(dto.getPage(), dto.getSize());
        movieMapper.selectMoviePage(page, dto);
        return PageResult.of(page);
    }

    /**
     * 后台电影分页
     */
    public PageResult<Movie> adminPage(MovieQueryDTO dto) {
        if (dto == null) {
            dto = new MovieQueryDTO();
        }
        if (dto.getSort() == null || dto.getSort().isEmpty()) {
            dto.setSort("default");
        }
        Page<Movie> page = new Page<>(dto.getPage(), dto.getSize());
        movieMapper.selectMoviePage(page, dto);
        return PageResult.of(page);
    }

    public Movie detail(Long id) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new BusinessException("电影不存在或已下架");
        }
        Long count = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getMovieId, id).eq(Comment::getStatus, 1));
        movie.setCommentCount(count == null ? 0 : count.intValue());
        return movie;
    }

    public Movie save(MovieSaveDTO dto) {
        Movie movie = new Movie();
        applyDto(movie, dto);
        movieMapper.insert(movie);
        return movieMapper.selectById(movie.getId());
    }

    public Movie update(Long id, MovieSaveDTO dto) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new BusinessException("电影不存在或已删除");
        }
        applyDto(movie, dto);
        movieMapper.updateById(movie);
        return movieMapper.selectById(id);
    }

    public void delete(Long id) {
        Movie movie = movieMapper.selectById(id);
        if (movie == null) {
            throw new BusinessException("电影不存在或已删除");
        }
        Long scheduleCount = scheduleMapper.selectCount(new LambdaQueryWrapper<Schedule>()
                .eq(Schedule::getMovieId, id));
        if (scheduleCount != null && scheduleCount > 0) {
            throw new BusinessException("该电影存在排片记录，请先取消相关排片");
        }
        Long orderCount = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                .eq(Order::getMovieId, id));
        if (orderCount != null && orderCount > 0) {
            throw new BusinessException("该电影存在订单记录，无法删除");
        }
        movieMapper.deleteById(id);
    }

    private void applyDto(Movie movie, MovieSaveDTO dto) {
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        String title = dto.getTitle() == null ? "" : dto.getTitle().trim();
        if (title.isEmpty()) {
            throw new BusinessException("请输入电影名称");
        }
        if (title.length() > 100) {
            throw new BusinessException("电影名称不能超过 100 个字符");
        }
        List<String> categories = dto.getCategories();
        if (categories == null || categories.isEmpty()) {
            throw new BusinessException("请至少选择一个电影分类");
        }
        Set<String> validNames = new HashSet<>(categoryService.list().stream().map(Category::getName).collect(Collectors.toList()));
        List<String> cleaned = new ArrayList<>();
        for (String c : categories) {
            if (c != null && !c.trim().isEmpty() && validNames.contains(c.trim()) && !cleaned.contains(c.trim())) {
                cleaned.add(c.trim());
            }
        }
        if (cleaned.isEmpty()) {
            throw new BusinessException("所选分类不存在，请重新选择");
        }
        if (dto.getDuration() == null || dto.getDuration() < 1 || dto.getDuration() > 400) {
            throw new BusinessException("片长需在 1-400 分钟之间");
        }
        if (dto.getReleaseDate() == null) {
            throw new BusinessException("请选择上映日期");
        }
        BigDecimal score = dto.getScore() == null ? BigDecimal.ZERO : dto.getScore();
        if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(BigDecimal.TEN) > 0) {
            throw new BusinessException("评分需在 0-10 之间");
        }
        Integer status = dto.getStatus() == null ? 1 : dto.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException("电影状态不合法");
        }
        String originalTitle = dto.getOriginalTitle() == null ? "" : dto.getOriginalTitle().trim();
        if (originalTitle.length() > 150) {
            throw new BusinessException("外文名不能超过 150 个字符");
        }
        String director = dto.getDirector() == null ? "" : dto.getDirector().trim();
        if (director.length() > 100) {
            throw new BusinessException("导演不能超过 100 个字符");
        }
        String actors = dto.getActors() == null ? "" : dto.getActors().trim();
        if (actors.length() > 500) {
            throw new BusinessException("主演不能超过 500 个字符");
        }
        String language = dto.getLanguage() == null ? "" : dto.getLanguage().trim();
        if (language.length() > 50) {
            throw new BusinessException("语言不能超过 50 个字符");
        }
        String region = dto.getRegion() == null ? "" : dto.getRegion().trim();
        if (region.length() > 50) {
            throw new BusinessException("地区不能超过 50 个字符");
        }
        String poster = dto.getPoster() == null ? "" : dto.getPoster().trim();
        if (poster.length() > 255) {
            throw new BusinessException("海报地址不能超过 255 个字符");
        }
        String description = dto.getDescription() == null ? "" : dto.getDescription().trim();
        if (description.length() > 2000) {
            throw new BusinessException("剧情简介不能超过 2000 个字符");
        }
        movie.setTitle(title);
        movie.setOriginalTitle(originalTitle);
        movie.setDirector(director);
        movie.setActors(actors);
        movie.setCategory(String.join(CommonConstant.CATEGORY_SEPARATOR, cleaned));
        movie.setDuration(dto.getDuration());
        movie.setLanguage(language);
        movie.setRegion(region);
        movie.setReleaseDate(dto.getReleaseDate());
        movie.setScore(score.setScale(1, java.math.RoundingMode.HALF_UP));
        movie.setHeat(dto.getHeat() == null ? 0 : Math.max(dto.getHeat(), 0));
        movie.setPoster(poster);
        movie.setDescription(description);
        movie.setStatus(status);
    }
}
