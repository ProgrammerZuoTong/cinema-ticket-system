package com.guangyu.cinema.service.impl;

import com.guangyu.cinema.service.NotificationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 默认通知实现：不依赖 SMTP/短信，仅将重置码写入日志。
 * 后期接入真实邮件/短信渠道时，新增一个 NotificationSender 实现并标注 @Primary 即可覆盖本实现，
 * 业务流程（PasswordResetService）无需改动。
 */
@Component
public class LogNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LogNotificationSender.class);

    @Override
    public void sendResetCode(String email, String username, String code) {
        log.info("【密码重置码】用户={} 邮箱={} 重置码={}（10 分钟内有效，生产环境请接入邮件/短信渠道）",
                username, email, code);
    }
}
