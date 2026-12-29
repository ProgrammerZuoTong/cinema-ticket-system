package com.guangyu.cinema.dto.auth;

import lombok.Data;

/** 忘记密码-重置密码入参 */
@Data
public class ForgotResetDTO {
    private String username;
    private String email;
    /** 邮箱收到的 6 位重置码 */
    private String code;
    /** 新密码 6-20 位 */
    private String newPassword;
}
