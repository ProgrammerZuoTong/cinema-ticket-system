package com.guangyu.cinema.dto.auth;

import lombok.Data;

@Data
public class LoginDTO {
    private String username;
    private String password;
    /** user-普通用户登录  admin-管理员登录 */
    private String loginType = "user";
}
