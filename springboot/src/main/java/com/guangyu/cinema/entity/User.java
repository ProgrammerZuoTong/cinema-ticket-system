package com.guangyu.cinema.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guangyu.cinema.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gy_user")
public class User extends BaseEntity {

    private String username;

    @JsonIgnore
    private String password;

    private String nickname;

    private String phone;

    private String email;

    private String avatar;

    /** USER / ADMIN */
    private String role;

    /** 1 正常 0 禁用 */
    private Integer status;
}
