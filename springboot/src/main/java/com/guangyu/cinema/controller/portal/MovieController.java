package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.dto.movie.MovieQueryDTO;
import com.guangyu.cinema.entity.Category;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.service.CategoryService;
import com.guangyu.cinema.service.MovieService;
import com.guangyu.cinema.service.ScheduleService;
import com.guangyu.cinema.vo.HomeVO;
import com.guangyu.cinema.vo.ScheduleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "前台-电影")
@Anonymous
@RestController
public class MovieController {

    private final MovieService movieService;
    private final CategoryService categoryService;
    private final ScheduleService scheduleService;

    public MovieController(MovieService movieService, CategoryService categoryService, ScheduleService scheduleService) {
        this.movieService = movieService;
        this.categoryService = categoryService;
        this.scheduleService = scheduleService;
    }

    @Operation(summary = "首页聚合数据")
    @GetMapping("/movies/home")
    public Result<HomeVO> home() {
        return Result.ok(movieService.home());
    }

    @Operation(summary = "电影分页列表")
    @GetMapping("/movies")
    public Result<PageResult<Movie>> list(MovieQueryDTO query) {
        return Result.ok(movieService.page(query));
    }

    @Operation(summary = "电影详情")
    @GetMapping("/movies/{id}")
    public Result<Movie> detail(@PathVariable Long id) {
        return Result.ok(movieService.detail(id));
    }

    @Operation(summary = "某电影指定日期的可售场次")
    @GetMapping("/movies/{id}/schedules")
    public Result<List<ScheduleVO>> schedules(@PathVariable Long id,
                                              @RequestParam(required = false) String date,
                                              @RequestParam(required = false) Long venueId) {
        return Result.ok(scheduleService.listByMovieAndDate(id, date, venueId));
    }

    @Operation(summary = "分类列表")
    @GetMapping("/categories")
    public Result<List<Category>> categories() {
        return Result.ok(categoryService.list());
    }
}
