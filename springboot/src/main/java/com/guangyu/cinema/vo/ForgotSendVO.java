package com.guangyu.cinema.vo;

import lombok.Data;

/** 忘记密码-发送结果 */
@Data
public class ForgotSendVO {
    /** 重置码有效期（秒） */
    private Integer expireSeconds = 600;
    /** 开发模式下直接返回重置码，方便无邮件环境联调；生产环境为 null */
    private String devCode;
    /** 提示文案 */
    private String message = "重置码已发送，请查收邮箱";
}
