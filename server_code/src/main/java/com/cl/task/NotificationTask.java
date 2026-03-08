package com.cl.task;

import com.cl.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 通知定时任务
 */
@Component
public class NotificationTask {

    @Autowired
    private NotificationService notificationService;

    /**
     * 处理待发送的通知
     * 每5分钟执行一次
     */
    @Scheduled(cron = "0 0/5 * * * ?")
    public void processPendingNotifications() {
        System.out.println("开始处理待发送通知...");
        notificationService.processPendingNotifications();
        System.out.println("待发送通知处理完成");
    }

    /**
     * 重试发送失败的通知
     * 每10分钟执行一次
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void retryFailedNotifications() {
        System.out.println("开始重试失败的通知...");
        notificationService.retryFailedNotifications();
        System.out.println("失败通知重试完成");
    }
}
