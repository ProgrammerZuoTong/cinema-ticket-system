package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.comment.CommentAdminUpdateDTO;
import com.guangyu.cinema.service.CommentService;
import com.guangyu.cinema.service.CommentConfigService;
import com.guangyu.cinema.entity.GyCommentConfig;
import com.guangyu.cinema.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "后台-评论管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/comments")
public class AdminCommentController {

    private final CommentService commentService;
    private final CommentConfigService commentConfigService;

    public AdminCommentController(CommentService commentService, CommentConfigService commentConfigService) {
        this.commentService = commentService;
        this.commentConfigService = commentConfigService;
    }

    @Operation(summary = "查询评价规则（每人每部最多评价次数）")
    @GetMapping("/config")
    public Result<GyCommentConfig> config() {
        return Result.ok(commentConfigService.current());
    }

    @Operation(summary = "保存评价规则")
    @PutMapping("/config")
    @GyAudit(module = "评价管理", action = "保存评价规则")
    public Result<GyCommentConfig> updateConfig(@RequestBody GyCommentConfig body) {
        return Result.ok("保存成功", commentConfigService.update(body == null ? null : body.getMaxPerMovie()));
    }

    @Operation(summary = "评论分页列表（可按状态筛选）")
    @GetMapping
    public Result<PageResult<CommentVO>> page(@RequestParam(required = false) Long page,
                                              @RequestParam(required = false) Long size,
                                              @RequestParam(required = false) Integer status) {
        return Result.ok(commentService.adminPage(page, size, status));
    }

    @Operation(summary = "隐藏 / 显示评论")
    @PutMapping("/{id}/status")
    @GyAudit(module = "评价管理", action = "隐藏/显示评价")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer status = body == null ? null : body.get("status");
        if (status == null) {
            throw new BusinessException("缺少状态参数");
        }
        commentService.updateStatus(id, status);
        return Result.ok(status == 1 ? "评论已显示" : "评论已隐藏", null);
    }

    @Operation(summary = "编辑评价内容 / 评分 / 状态")
    @PutMapping("/{id}")
    @GyAudit(module = "评价管理", action = "编辑评价")
    public Result<CommentVO> update(@PathVariable Long id, @RequestBody CommentAdminUpdateDTO dto) {
        return Result.ok("保存成功", commentService.adminUpdate(id, dto));
    }

    @Operation(summary = "删除评价（逻辑删除）")
    @DeleteMapping("/{id}")
    @GyAudit(module = "评价管理", action = "删除评价")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.adminDelete(id);
        return Result.ok("删除成功", null);
    }
}
