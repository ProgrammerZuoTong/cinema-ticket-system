package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.movie.MovieQueryDTO;
import com.guangyu.cinema.dto.movie.MovieSaveDTO;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.service.MovieService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台-电影管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/movies")
public class AdminMovieController {

    private final MovieService movieService;

    public AdminMovieController(MovieService movieService) {
        this.movieService = movieService;
    }

    @Operation(summary = "电影分页列表（搜索 / 状态筛选）")
    @GetMapping
    public Result<PageResult<Movie>> page(MovieQueryDTO query) {
        return Result.ok(movieService.adminPage(query));
    }

    @Operation(summary = "新增电影")
    @PostMapping
    @GyAudit(module = "电影管理", action = "新增影片")
    public Result<Movie> create(@RequestBody MovieSaveDTO dto) {
        return Result.ok("新增成功", movieService.save(dto));
    }

    @Operation(summary = "编辑电影")
    @PutMapping("/{id}")
    @GyAudit(module = "电影管理", action = "修改影片")
    public Result<Movie> update(@PathVariable Long id, @RequestBody MovieSaveDTO dto) {
        return Result.ok("修改成功", movieService.update(id, dto));
    }

    @Operation(summary = "删除电影（逻辑删除）")
    @DeleteMapping("/{id}")
    @GyAudit(module = "电影管理", action = "删除影片")
    public Result<Void> delete(@PathVariable Long id) {
        movieService.delete(id);
        return Result.ok("删除成功", null);
    }
}
