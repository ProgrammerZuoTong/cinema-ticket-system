package com.guangyu.cinema.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.auth.ForgotResetDTO;
import com.guangyu.cinema.dto.auth.ForgotSendDTO;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.vo.ForgotSendVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 忘记密码服务：校验用户名与邮箱 → 发送重置码 → 校验重置码并重置密码。
 * 重置码存内存（单机演示），后期可替换为 Redis。
 */
@Service
public class PasswordResetService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern EMAIL_PATTERN = java.util.regex.Pattern.compile("^[\\w.-]+@[\\w-]+(\\.[\\w-]+)+$");

    @Value("${app.password-reset.expire-seconds:600}")
    private long expireSeconds;

    /** 开发模式下返回重置码，方便无邮件环境联调 */
    @Value("${app.password-reset.dev-return-code:false}")
    private boolean devReturnCode;

    @Value("${app.password-reset.max-attempts:5}")
    private int maxAttempts;

    private final UserMapper userMapper;
    private final CaptchaService captchaService;
    private final NotificationSender notificationSender;

    private static class Entry {
        final String code;
        final long expireAt;
        int attempts;

        Entry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }

    /** key = 用户名 + '|' + 邮箱 */
    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    /** 发送频率限制：key = 用户名，value = 上次发送时间 */
    private final Map<String, Long> lastSend = new ConcurrentHashMap<>();

    public PasswordResetService(UserMapper userMapper, CaptchaService captchaService,
                                NotificationSender notificationSender) {
        this.userMapper = userMapper;
        this.captchaService = captchaService;
        this.notificationSender = notificationSender;
    }

    public ForgotSendVO send(ForgotSendDTO dto) {
        if (dto == null || isBlank(dto.getUsername()) || isBlank(dto.getEmail())) {
            throw new BusinessException("请输入用户名和邮箱");
        }
        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }
        // 先校验图形验证码，防止邮箱枚举与刷接口
        captchaService.verify(dto.getCaptchaKey(), dto.getCaptchaCode());

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        // 统一提示，避免通过接口枚举用户名/邮箱/账号状态
        if (user == null || user.getEmail() == null
                || !user.getEmail().trim().equalsIgnoreCase(email)
                || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("用户名或邮箱不正确，或账号不可用");
        }

        // 60 秒内不允许重复发送
        long now = System.currentTimeMillis();
        String limitKey = username.toLowerCase();
        Long prev = lastSend.get(limitKey);
        if (prev != null && now - prev < 60_000L) {
            long wait = (60_000L - (now - prev)) / 1000 + 1;
            throw new BusinessException("发送过于频繁，请 " + wait + " 秒后重试");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        store.put(cacheKey(username, email), new Entry(code, now + expireSeconds * 1000));
        lastSend.put(limitKey, now);
        notificationSender.sendResetCode(email, username, code);
        evictExpired();

        ForgotSendVO vo = new ForgotSendVO();
        vo.setExpireSeconds((int) expireSeconds);
        vo.setMessage("重置码已发送至" + maskEmail(email) + "，请查收" + notificationSender.channelName());
        if (devReturnCode) {
            vo.setDevCode(code);
            vo.setMessage(vo.getMessage() + "（开发模式已开启：请查看后端控制台日志获取重置码）");
        }
        return vo;
    }

    public void reset(ForgotResetDTO dto) {
        if (dto == null || isBlank(dto.getUsername()) || isBlank(dto.getEmail())
                || isBlank(dto.getCode()) || isBlank(dto.getNewPassword())) {
            throw new BusinessException("请填写完整信息");
        }
        String username = dto.getUsername().trim();
        String email = dto.getEmail().trim();
        String key = cacheKey(username, email);
        Entry entry = store.get(key);
        if (entry == null) {
            throw new BusinessException("重置码无效，请重新获取");
        }
        if (entry.expireAt < System.currentTimeMillis()) {
            store.remove(key);
            throw new BusinessException("重置码已过期，请重新获取");
        }
        if (!entry.code.equals(dto.getCode().trim())) {
            entry.attempts++;
            if (entry.attempts >= maxAttempts) {
                store.remove(key);
                throw new BusinessException("重置码错误次数过多，请重新获取");
            }
            throw new BusinessException("重置码不正确");
        }
        String newPassword = dto.getNewPassword();
        if (newPassword.length() < 6 || newPassword.length() > 20) {
            throw new BusinessException("新密码长度需为 6-20 位");
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (user == null || user.getEmail() == null
                || !user.getEmail().trim().equalsIgnoreCase(email)
                || user.getStatus() == null || user.getStatus() != 1) {
            store.remove(key);
            throw new BusinessException("用户名或邮箱不正确，或账号不可用");
        }
        user.setPassword(BCrypt.hashpw(newPassword, BCrypt.gensalt()));
        userMapper.updateById(user);
        // 重置成功后使重置码失效
        store.remove(key);
        lastSend.remove(username.toLowerCase());
    }

    private String cacheKey(String username, String email) {
        return username.toLowerCase() + "|" + email.toLowerCase();
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return email;
        }
        return email.substring(0, 1) + "***" + email.substring(at);
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private void evictExpired() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Entry> e : store.entrySet()) {
            if (e.getValue().expireAt < now) {
                store.remove(e.getKey(), e.getValue());
            }
        }
    }
}
