package com.guangyu.cinema.dto.auth;

import lombok.Data;

/** 忘记密码-发送重置码入参 */
@Data
public class ForgotSendDTO {
    private String username;
    private String email;
    /** 图形验证码 key */
    private String captchaKey;
    /** 图形验证码答案 */
    private String captchaCode;
}
