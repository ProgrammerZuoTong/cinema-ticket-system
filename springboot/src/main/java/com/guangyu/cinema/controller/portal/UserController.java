package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.UserContext;
import com.guangyu.cinema.dto.user.PasswordUpdateDTO;
import com.guangyu.cinema.dto.user.UserUpdateDTO;
import com.guangyu.cinema.service.UserService;
import com.guangyu.cinema.vo.UserOverviewVO;
import com.guangyu.cinema.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台-个人中心")
@RestController
@RequestMapping("/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "获取个人资料")
    @GetMapping("/profile")
    public Result<UserVO> profile() {
        return Result.ok(userService.getProfile(UserContext.getUserId()));
    }

    @Operation(summary = "「我的」中心概览（等级、消费与统计）")
    @GetMapping("/overview")
    public Result<UserOverviewVO> overview() {
        return Result.ok(userService.overview(UserContext.getUserId()));
    }

    @Operation(summary = "修改个人资料")
    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@RequestBody UserUpdateDTO dto) {
        return Result.ok("保存成功", userService.updateProfile(UserContext.getUserId(), dto));
    }

    @Operation(summary = "修改密码")
    @PutMapping("/password")
    public Result<Void> updatePassword(@RequestBody PasswordUpdateDTO dto) {
        userService.updatePassword(UserContext.getUserId(), dto);
        return Result.ok("密码修改成功", null);
    }
}
