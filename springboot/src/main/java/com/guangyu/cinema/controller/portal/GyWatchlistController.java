package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.service.GyWatchlistService;
import com.guangyu.cinema.vo.GyWatchStateVO;
import com.guangyu.cinema.vo.GyWatchlistVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 想看 / 看过 片单接口（需登录，统一前缀 /api/gy/v1）
 */
@Tag(name = "前台-想看与看过")
@RestController
public class GyWatchlistController {

    private final GyWatchlistService gyWatchlistService;

    public GyWatchlistController(GyWatchlistService gyWatchlistService) {
        this.gyWatchlistService = gyWatchlistService;
    }

    @Operation(summary = "标记想看")
    @PostMapping("/movies/{id}/watch")
    public Result<GyWatchStateVO> add(@PathVariable Long id) {
        return Result.ok("已加入想看片单", gyWatchlistService.add(UserContext.getUserId(), id));
    }

    @Operation(summary = "标记看过（标记后可写评价）")
    @PostMapping("/movies/{id}/seen")
    public Result<GyWatchStateVO> seen(@PathVariable Long id) {
        return Result.ok("已标记看过，可以写评价啦", gyWatchlistService.markSeen(UserContext.getUserId(), id));
    }

    @Operation(summary = "取消想看 / 看过")
    @DeleteMapping("/movies/{id}/watch")
    public Result<GyWatchStateVO> remove(@PathVariable Long id) {
        return Result.ok("已取消标记", gyWatchlistService.remove(UserContext.getUserId(), id));
    }

    @Operation(summary = "查询我的想看/看过状态、人数与评价资格")
    @GetMapping("/movies/{id}/watch")
    public Result<GyWatchStateVO> status(@PathVariable Long id) {
        return Result.ok(gyWatchlistService.status(UserContext.getUserId(), id));
    }

    @Operation(summary = "我的片单（type：1 想看 2 看过，不传返回全部）")
    @GetMapping("/my/watchlist")
    public Result<PageResult<GyWatchlistVO>> mine(@RequestParam(required = false) Long page,
                                                  @RequestParam(required = false) Long size,
                                                  @RequestParam(required = false) Integer type) {
        return Result.ok(gyWatchlistService.myWatchlist(UserContext.getUserId(), page, size, type));
    }
}
