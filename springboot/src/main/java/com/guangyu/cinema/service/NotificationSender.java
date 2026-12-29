package com.guangyu.cinema.service;

/**
 * 通知发送接口：用于发送密码重置码。
 * 当前默认实现为日志发送（无外部依赖）；后期接入邮件（SMTP）或短信时，
 * 只需实现本接口并标注 @Primary 即可无缝替换，无需改动业务流程。
 */
public interface NotificationSender {

    /**
     * 发送密码重置码
     *
     * @param email 接收邮箱
     * @param username 用户名
     * @param code 重置码
     */
    void sendResetCode(String email, String username, String code);

    /** 渠道名称，用于前端提示文案 */
    default String channelName() {
        return "邮箱";
    }
}
