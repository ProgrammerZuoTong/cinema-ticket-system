package com.guangyu.cinema.vo;

import lombok.Data;

/** 图形验证码响应 */
@Data
public class CaptchaVO {
    /** 验证码图片唯一标识，提交答案时带上 */
    private String key;
    /** base64 图片（data:image/png;base64,...） */
    private String image;
    /** 是否启用验证码（关闭时前端可跳过） */
    private Boolean enabled = true;
    /** 开发模式下返回验证码答案，方便无人工交互的联调；生产环境为 null */
    private String devCode;
}
