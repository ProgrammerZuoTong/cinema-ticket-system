package com.guangyu.cinema.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单号 / 支付流水号生成工具
 */
public class OrderNoGenerator {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter TS_MS = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private OrderNoGenerator() {
    }

    /** 订单号：14 位时间 + 3 位用户编号 + 4 位随机数，共 21 位 */
    public static String orderNo(Long userId) {
        String time = LocalDateTime.now().format(TS);
        String user = String.format("%03d", (userId == null ? 0 : userId) % 1000);
        String random = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        return time + user + random;
    }

    /** 支付流水号 */
    public static String paymentNo() {
        String time = LocalDateTime.now().format(TS_MS);
        String random = String.format("%05d", ThreadLocalRandom.current().nextInt(100000));
        return "PAY" + time + random;
    }
}
