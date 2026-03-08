package com.cl.task;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.cl.entity.TongzhisongjiluEntity;
import com.cl.service.TongzhisongjiluService;
import com.cl.utils.NotificationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 通知重试定时任务
 * 负责定期重试发送失败的通知
 */
@Component
public class NotificationRetryTask {

    private static final Logger logger = LoggerFactory.getLogger(NotificationRetryTask.class);

    @Autowired
    private TongzhisongjiluService tongzhisongjiluService;

    @Autowired
    private NotificationUtil notificationUtil;

    @Value("${notification.retry-interval:120000}")
    private long retryInterval;

    /**
     * 定时重试发送失败的通知
     * 每2分钟执行一次（可通过配置修改）
     */
    @Scheduled(fixedRateString = "${notification.retry-interval:120000}")
    public void retryFailedNotifications() {
        logger.info("开始执行通知重试定时任务");
        
        try {
            // 查询需要重试的通知：状态为失败且未超过最大重试次数
            EntityWrapper<TongzhisongjiluEntity> wrapper = new EntityWrapper<>();
            wrapper.eq("songzhuangtai", "失败");
            
            List<TongzhisongjiluEntity> failedList = tongzhisongjiluService.selectList(wrapper);
            
            if (failedList == null || failedList.isEmpty()) {
                logger.info("没有需要重试的通知");
                return;
            }
            
            int retryCount = 0;
            for (TongzhisongjiluEntity record : failedList) {
                // 检查是否超过最大重试次数
                Integer currentRetry = record.getChongshicishu() == null ? 0 : record.getChongshicishu();
                Integer maxRetry = record.getMaxChongshicishu() == null ? 3 : record.getMaxChongshicishu();
                
                if (currentRetry >= maxRetry) {
                    logger.debug("通知已达最大重试次数，跳过，记录ID：{}", record.getId());
                    continue;
                }
                
                // 重试发送
                notificationUtil.sendNotification(record);
                retryCount++;
            }
            
            logger.info("通知重试定时任务执行完成，共重试 {} 条通知", retryCount);
            
        } catch (Exception e) {
            logger.error("通知重试定时任务执行异常", e);
        }
    }
}
