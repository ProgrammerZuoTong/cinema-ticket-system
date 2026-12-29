package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.service.GyCinemaService;
import com.guangyu.cinema.vo.CinemaHallVO;
import com.guangyu.cinema.vo.CinemaRegionVO;
import com.guangyu.cinema.vo.CinemaScheduleVO;
import com.guangyu.cinema.vo.CinemaVenueVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "前台-影院")
@RestController
public class GyCinemaController {

    private final GyCinemaService gyCinemaService;

    public GyCinemaController(GyCinemaService gyCinemaService) {
        this.gyCinemaService = gyCinemaService;
    }

    @Anonymous
    @Operation(summary = "地区列表（城市 / 拼音首字母 / 行政区 / 商圈）")
    @GetMapping("/cinema/regions")
    public Result<List<CinemaRegionVO>> regions() {
        return Result.ok(gyCinemaService.regions());
    }

    @Anonymous
    @Operation(summary = "门店列表（cityCode / district / area 可选）")
    @GetMapping("/cinema/venues")
    public Result<List<CinemaVenueVO>> venues(@RequestParam(required = false) String cityCode,
                                              @RequestParam(required = false) String district,
                                              @RequestParam(required = false) String area) {
        return Result.ok(gyCinemaService.venues(cityCode, district, area));
    }

    @Anonymous
    @Operation(summary = "门店详情（含地址与今日场次）")
    @GetMapping("/cinema/venues/{id}")
    public Result<CinemaVenueVO> venue(@PathVariable Long id) {
        return Result.ok(gyCinemaService.venue(id));
    }

    @Anonymous
    @Operation(summary = "门店影厅列表（venueId 缺省为光屿中心店）")
    @GetMapping("/cinema/halls")
    public Result<List<CinemaHallVO>> halls(@RequestParam(required = false) Long venueId) {
        return Result.ok(gyCinemaService.halls(venueId));
    }

    @Anonymous
    @Operation(summary = "门店排片表（date yyyy-MM-dd，movieId / venueId 可选）")
    @GetMapping("/cinema/schedules")
    public Result<List<CinemaScheduleVO>> schedules(@RequestParam(required = false) String date,
                                                    @RequestParam(required = false) Long movieId,
                                                    @RequestParam(required = false) Long venueId) {
        return Result.ok(gyCinemaService.schedules(date, movieId, venueId));
    }
}
