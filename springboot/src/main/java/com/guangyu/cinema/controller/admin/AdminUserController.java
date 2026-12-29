package com.guangyu.cinema.controller.admin;

import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.common.annotation.GyAudit;
import com.guangyu.cinema.common.annotation.RequireRole;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.user.AdminUserUpdateDTO;
import com.guangyu.cinema.service.UserService;
import com.guangyu.cinema.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "后台-用户管理")
@RequireRole("ADMIN")
@RestController
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "用户分页列表（模糊搜索用户名）")
    @GetMapping
    public Result<PageResult<UserVO>> page(@RequestParam(required = false) Long page,
                                           @RequestParam(required = false) Long size,
                                           @RequestParam(required = false) String keyword) {
        return Result.ok(userService.adminPage(page, size, keyword));
    }

    @Operation(summary = "启用 / 禁用用户")
    @PutMapping("/{id}/status")
    @GyAudit(module = "用户管理", action = "启用/禁用用户")
    public Result<UserVO> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer status = body == null ? null : body.get("status");
        if (status == null) {
            throw new BusinessException("缺少状态参数");
        }
        return Result.ok(status == 1 ? "用户已启用" : "用户已禁用", userService.updateStatus(id, status, UserContext.getUserId()));
    }

    @Operation(summary = "编辑用户（账号 / 昵称 / 联系方式 / 角色 / 密码）")
    @PutMapping("/{id}")
    @GyAudit(module = "用户管理", action = "编辑用户")
    public Result<UserVO> update(@PathVariable Long id, @RequestBody AdminUserUpdateDTO dto) {
        return Result.ok("保存成功", userService.adminUpdate(id, dto, UserContext.getUserId()));
    }
}
