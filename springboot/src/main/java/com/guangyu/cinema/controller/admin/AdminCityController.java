package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.city.CitySaveDTO;
import com.guangyu.cinema.entity.GyCity;
import com.guangyu.cinema.service.CityService;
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

import java.util.List;

@Tag(name = "后台-城市管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/cities")
public class AdminCityController {

    private final CityService cityService;

    public AdminCityController(CityService cityService) {
        this.cityService = cityService;
    }

    @Operation(summary = "城市列表")
    @GetMapping
    public Result<List<GyCity>> list() {
        return Result.ok(cityService.list());
    }

    @Operation(summary = "新增城市")
    @PostMapping
    @GyAudit(module = "城市管理", action = "新增城市")
    public Result<GyCity> create(@RequestBody CitySaveDTO dto) {
        return Result.ok("新增成功", cityService.create(dto));
    }

    @Operation(summary = "编辑城市")
    @PutMapping
    @GyAudit(module = "城市管理", action = "编辑城市")
    public Result<GyCity> update(@RequestBody CitySaveDTO dto) {
        return Result.ok("保存成功", cityService.update(dto));
    }

    @Operation(summary = "删除城市（城市下有门店时不可删）")
    @DeleteMapping("/{id}")
    @GyAudit(module = "城市管理", action = "删除城市")
    public Result<Void> delete(@PathVariable Long id) {
        cityService.delete(id);
        return Result.ok("删除成功", null);
    }
}
