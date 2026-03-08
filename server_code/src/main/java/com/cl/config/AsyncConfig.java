package com.cl.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import javax.annotation.PostConstruct;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务配置类
 * 配置通知发送等异步任务的线程池
 * 
 * @author 
 * @date 2025-03-27
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    private static final Logger logger = LoggerFactory.getLogger(AsyncConfig.class);

    /** 核心线程数 */
    @Value("${notification.async.core-pool-size:5}")
    private int corePoolSize;

    /** 最大线程数 */
    @Value("${notification.async.max-pool-size:20}")
    private int maxPoolSize;

    /** 队列容量 */
    @Value("${notification.async.queue-capacity:500}")
    private int queueCapacity;

    /** 线程名前缀 */
    @Value("${notification.async.thread-name-prefix:notification-}")
    private String threadNamePrefix;

    /**
     * 初始化配置日志
     */
    @PostConstruct
    public void init() {
        logger.info("异步任务配置初始化: corePoolSize={}, maxPoolSize={}, queueCapacity={}", 
                corePoolSize, maxPoolSize, queueCapacity);
    }

    /**
     * 通知任务执行器
     * 用于异步发送通知
     * 
     * @return 线程池执行器
     */
    @Bean("notificationTaskExecutor")
    public Executor notificationTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix(threadNamePrefix);
        
        // 拒绝策略：由调用线程执行
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        
        // 等待所有任务完成后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        
        executor.initialize();
        logger.info("通知任务执行器初始化完成");
        return executor;
    }
}
