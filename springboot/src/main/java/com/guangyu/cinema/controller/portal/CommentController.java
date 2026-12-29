package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.dto.comment.CommentCreateDTO;
import com.guangyu.cinema.service.CommentService;
import com.guangyu.cinema.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台-评论")
@RestController
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @Anonymous
    @Operation(summary = "电影评论列表")
    @GetMapping("/movies/{id}/comments")
    public Result<PageResult<CommentVO>> list(@PathVariable Long id,
                                              @RequestParam(required = false) Long page,
                                              @RequestParam(required = false) Long size) {
        return Result.ok(commentService.listByMovie(id, page, size));
    }

    @Operation(summary = "发布评论")
    @PostMapping("/movies/{id}/comments")
    public Result<CommentVO> add(@PathVariable Long id, @RequestBody CommentCreateDTO dto) {
        return Result.ok("评论发布成功", commentService.add(UserContext.getUserId(), id, dto));
    }

    @Operation(summary = "删除我的评论")
    @DeleteMapping("/comments/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(UserContext.getUserId(), id);
        return Result.ok("评论已删除", null);
    }

    @Operation(summary = "我的评价")
    @GetMapping("/comments/my")
    public Result<PageResult<CommentVO>> my(@RequestParam(required = false) Long page,
                                            @RequestParam(required = false) Long size) {
        return Result.ok(commentService.myComments(UserContext.getUserId(), page, size));
    }
}
