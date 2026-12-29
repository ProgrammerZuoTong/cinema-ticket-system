package com.guangyu.cinema.service;

import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.vo.CaptchaVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图形验证码服务（算术验证码，纯 Java 绘制，内存缓存，带过期时间）。
 * 项目未引入 Redis，使用 ConcurrentHashMap 满足单机演示；后期可替换为 Redis 实现。
 */
@Service
public class CaptchaService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Font[] FONTS = {
            new Font("Arial", Font.BOLD, 22),
            new Font("Tahoma", Font.BOLD, 22),
            new Font("SansSerif", Font.BOLD, 22)
    };

    /** 是否启用验证码 */
    @Value("${app.captcha.enabled:true}")
    private boolean enabled;

    /** 验证码有效期（秒） */
    @Value("${app.captcha.expire-seconds:300}")
    private long expireSeconds;

    /** 开发模式下返回验证码答案，方便联调；生产请设为 false */
    @Value("${app.captcha.dev-return-code:false}")
    private boolean devReturnCode;

    private static class Entry {
        final String code;
        final long expireAt;
        int attempts;

        Entry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    /** 生成验证码 */
    public CaptchaVO generate() {
        int a = 1 + RANDOM.nextInt(20);
        int b = 1 + RANDOM.nextInt(20);
        boolean plus = RANDOM.nextBoolean();
        // 减法始终用大数减小数，避免出现负数答案
        if (!plus && a < b) {
            int t = a;
            a = b;
            b = t;
        }
        String question = a + (plus ? " + " : " - ") + b + " = ?";
        String answer = String.valueOf(plus ? a + b : a - b);
        String key = UUID.randomUUID().toString().replace("-", "");
        store.put(key, new Entry(answer, System.currentTimeMillis() + expireSeconds * 1000));
        evictExpired();

        CaptchaVO vo = new CaptchaVO();
        vo.setKey(key);
        vo.setImage(draw(question));
        vo.setEnabled(enabled);
        if (devReturnCode) {
            vo.setDevCode(answer);
        }
        return vo;
    }

    /** 校验验证码（校验通过后立即失效，防止复用） */
    public void verify(String key, String code) {
        if (!enabled) {
            return;
        }
        if (key == null || key.trim().isEmpty() || code == null || code.trim().isEmpty()) {
            throw new BusinessException("请输入图形验证码");
        }
        Entry entry = store.get(key);
        if (entry == null) {
            throw new BusinessException("验证码已失效，请点击图片刷新");
        }
        if (entry.expireAt < System.currentTimeMillis()) {
            store.remove(key);
            throw new BusinessException("验证码已过期，请点击图片刷新");
        }
        if (!entry.code.equals(code.trim())) {
            entry.attempts++;
            if (entry.attempts >= 3) {
                store.remove(key);
                throw new BusinessException("验证码错误次数过多，请点击图片刷新");
            }
            throw new BusinessException("验证码不正确");
        }
        store.remove(key);
    }

    /** 画一张带干扰线、噪点、弧度的算术验证码图片，返回 base64 data URL */
    private String draw(String text) {
        int w = 130, h = 44;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 渐变背景
        GradientPaint bg = new GradientPaint(0, 0, new Color(232, 246, 255), w, h, new Color(200, 228, 247));
        g.setPaint(bg);
        g.fillRect(0, 0, w, h);
        // 干扰线
        for (int i = 0; i < 6; i++) {
            g.setColor(new Color(RANDOM.nextInt(120) + 60, RANDOM.nextInt(120) + 90, RANDOM.nextInt(120) + 130, 150));
            g.drawLine(RANDOM.nextInt(w), RANDOM.nextInt(h), RANDOM.nextInt(w), RANDOM.nextInt(h));
        }
        // 噪点
        for (int i = 0; i < 40; i++) {
            g.setColor(new Color(RANDOM.nextInt(180), RANDOM.nextInt(180), RANDOM.nextInt(200)));
            g.fillRect(RANDOM.nextInt(w), RANDOM.nextInt(h), 1, 1);
        }
        // 文字（旋转 + 字体变化）
        g.setFont(FONTS[RANDOM.nextInt(FONTS.length)]);
        g.setColor(new Color(23, 52, 73));
        g.rotate((RANDOM.nextDouble() - 0.5) * 0.1, w / 2.0, h / 2.0);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, (w - fm.stringWidth(text)) / 2f, h / 2f + fm.getAscent() / 2f - 2);
        g.dispose();

        try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", bos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            throw new BusinessException("验证码生成失败");
        }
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
