package com.guangyu.cinema.task;

import com.guangyu.cinema.service.OrderService;
import com.guangyu.cinema.service.ScheduleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时任务（每分钟执行一次）：
 * 1. 释放超时未支付订单的锁定座位，并将订单标记为已取消（已过期）
 * 2. 已支付且已散场的订单自动标记为已完成
 * 3. 已散场的排片自动标记为已结束
 */
@Slf4j
@Component
public class OrderTask {

    private final OrderService orderService;
    private final ScheduleService scheduleService;

    public OrderTask(OrderService orderService, ScheduleService scheduleService) {
        this.orderService = orderService;
        this.scheduleService = scheduleService;
    }

    @Scheduled(initialDelay = 10000, fixedDelay = 60000)
    public void process() {
        try {
            int expired = orderService.cancelExpiredOrders();
            int completed = orderService.completeOrders();
            int finished = scheduleService.finishEndedSchedules();
            if (expired > 0 || completed > 0 || finished > 0) {
                log.info("定时任务执行完成：取消超时订单 {} 笔，完成订单 {} 笔，结束排片 {} 场", expired, completed, finished);
            }
        } catch (Exception e) {
            log.error("定时任务执行异常", e);
        }
    }
}
