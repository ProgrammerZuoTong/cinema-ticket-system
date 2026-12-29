package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.service.GyBoardService;
import com.guangyu.cinema.vo.GyBoardItemVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "前台-榜单")
@RestController
public class GyBoardController {

    private final GyBoardService gyBoardService;

    public GyBoardController(GyBoardService gyBoardService) {
        this.gyBoardService = gyBoardService;
    }

    @Anonymous
    @Operation(summary = "榜单列表（type：boxoffice 票房榜 / rating 口碑榜 / want 期待榜）")
    @GetMapping("/boards")
    public Result<List<GyBoardItemVO>> boards(@RequestParam(required = false) String type) {
        return Result.ok(gyBoardService.list(type));
    }
}
