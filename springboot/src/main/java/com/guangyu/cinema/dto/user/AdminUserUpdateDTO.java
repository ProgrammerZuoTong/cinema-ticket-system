package com.guangyu.cinema.dto.user;

import lombok.Data;

/** 后台编辑用户：账号、资料、角色与密码（密码留空表示不修改） */
@Data
public class AdminUserUpdateDTO {
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private String role;
    private String password;
}
