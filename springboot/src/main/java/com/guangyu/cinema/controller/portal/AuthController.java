package com.guangyu.cinema.controller.portal;

import com.guangyu.cinema.common.Result;
import com.guangyu.cinema.common.annotation.Anonymous;
import com.guangyu.cinema.dto.auth.ForgotResetDTO;
import com.guangyu.cinema.dto.auth.ForgotSendDTO;
import com.guangyu.cinema.dto.auth.LoginDTO;
import com.guangyu.cinema.dto.auth.RegisterDTO;
import com.guangyu.cinema.service.AuthService;
import com.guangyu.cinema.service.CaptchaService;
import com.guangyu.cinema.service.PasswordResetService;
import com.guangyu.cinema.vo.CaptchaVO;
import com.guangyu.cinema.vo.ForgotSendVO;
import com.guangyu.cinema.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "前台-认证")
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final CaptchaService captchaService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, CaptchaService captchaService,
                          PasswordResetService passwordResetService) {
        this.authService = authService;
        this.captchaService = captchaService;
        this.passwordResetService = passwordResetService;
    }

    @Anonymous
    @Operation(summary = "登录（用户 / 管理员）")
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginDTO dto) {
        return Result.ok("登录成功", authService.login(dto));
    }

    @Anonymous
    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<LoginVO> register(@RequestBody RegisterDTO dto) {
        return Result.ok("注册成功", authService.register(dto));
    }

    @Anonymous
    @Operation(summary = "获取图形验证码")
    @GetMapping("/captcha")
    public Result<CaptchaVO> captcha() {
        return Result.ok(captchaService.generate());
    }

    @Anonymous
    @Operation(summary = "忘记密码-发送重置码")
    @PostMapping("/forgot/send")
    public Result<ForgotSendVO> forgotSend(@RequestBody ForgotSendDTO dto) {
        return Result.ok(passwordResetService.send(dto));
    }

    @Anonymous
    @Operation(summary = "忘记密码-重置密码")
    @PostMapping("/forgot/reset")
    public Result<Void> forgotReset(@RequestBody ForgotResetDTO dto) {
        passwordResetService.reset(dto);
        return Result.ok("密码重置成功，请重新登录", null);
    }
}
