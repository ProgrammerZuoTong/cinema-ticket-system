package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.dto.category.CategorySaveDTO;
import com.guangyu.cinema.entity.Category;
import com.guangyu.cinema.service.CategoryService;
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

@Tag(name = "后台-分类管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "分类列表")
    @GetMapping
    public Result<List<Category>> list() {
        return Result.ok(categoryService.list());
    }

    @Operation(summary = "新增分类")
    @PostMapping
    @GyAudit(module = "分类管理", action = "新增分类")
    public Result<Category> create(@RequestBody CategorySaveDTO dto) {
        return Result.ok("新增成功", categoryService.create(dto));
    }

    @Operation(summary = "编辑分类")
    @PutMapping("/{id}")
    @GyAudit(module = "分类管理", action = "修改分类")
    public Result<Category> update(@PathVariable Long id, @RequestBody CategorySaveDTO dto) {
        return Result.ok("修改成功", categoryService.update(id, dto));
    }

    @Operation(summary = "删除分类")
    @DeleteMapping("/{id}")
    @GyAudit(module = "分类管理", action = "删除分类")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok("删除成功", null);
    }
}
