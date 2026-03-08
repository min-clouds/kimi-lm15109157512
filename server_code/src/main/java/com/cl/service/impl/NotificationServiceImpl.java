package com.cl.service.impl;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.cl.entity.TongzhijiluEntity;
import com.cl.entity.YishengyuyueEntity;
import com.cl.entity.YishengEntity;
import com.cl.entity.YonghuEntity;
import com.cl.service.NotificationService;
import com.cl.service.TongzhijiluService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 通知服务实现类
 * 提供预约通知的创建、发送、重试等功能
 * 
 * @author 
 * @date 2025-03-27
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Autowired
    private TongzhijiluService tongzhijiluService;

    /** 最大重试次数 */
    @Value("${notification.retry.max-count:3}")
    private int maxRetryCount;

    /** 重试初始延迟（秒） */
    @Value("${notification.retry.initial-delay:60}")
    private int retryInitialDelay;

    /** 重试指数退避基数 */
    @Value("${notification.retry.backoff-multiplier:2}")
    private int retryBackoffMultiplier;

    /** 是否启用异步发送 */
    @Value("${notification.async.enabled:true}")
    private boolean asyncEnabled;

    private static final SimpleDateFormat SDF = new SimpleDateFormat("yyyy年MM月dd日 HH:mm");

    /**
     * 初始化配置日志
     */
    @PostConstruct
    public void init() {
        logger.info("通知服务初始化完成: maxRetryCount={}, retryInitialDelay={}, asyncEnabled={}", 
                maxRetryCount, retryInitialDelay, asyncEnabled);
    }

    /**
     * 预约成功后创建所有通知记录
     * 创建三条通知：预约成功通知、就诊前一天提醒、就诊当天提醒
     * 
     * @param yuyue 预约信息
     * @param yonghu 用户信息
     * @param yisheng 医生信息
     * @throws IllegalArgumentException 当参数为空时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createNotifications(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng) {
        if (yuyue == null || yonghu == null || yisheng == null) {
            throw new IllegalArgumentException("创建通知时参数不能为空");
        }

        Date yuyueTime = yuyue.getYuyueshijian();
        Date now = new Date();
        String yuyuebianhao = yuyue.getYuyuebianhao();

        // 检查是否已存在该预约的通知记录，防止重复创建
        if (isNotificationsExist(yuyuebianhao)) {
            logger.warn("预约[{}]的通知记录已存在，跳过创建", yuyuebianhao);
            return;
        }

        try {
            // 1. 创建预约成功通知
            TongzhijiluEntity successNotification = createNotificationEntity(
                    yuyue, yonghu, yisheng, "1", 
                    generateAppointmentSuccessContent(yuyue, yonghu, yisheng), now);
            tongzhijiluService.insert(successNotification);
            logger.info("创建预约成功通知: yuyuebianhao={}, notificationId={}", yuyuebianhao, successNotification.getId());

            // 2. 创建就诊前一天提醒
            TongzhijiluEntity oneDayBeforeNotification = createNotificationEntity(
                    yuyue, yonghu, yisheng, "2", 
                    generateOneDayBeforeContent(yuyue, yonghu, yisheng), now);
            tongzhijiluService.insert(oneDayBeforeNotification);
            logger.info("创建就诊前一天提醒: yuyuebianhao={}, notificationId={}", yuyuebianhao, oneDayBeforeNotification.getId());

            // 3. 创建就诊当天提醒
            TongzhijiluEntity sameDayNotification = createNotificationEntity(
                    yuyue, yonghu, yisheng, "3", 
                    generateSameDayContent(yuyue, yonghu, yisheng), now);
            tongzhijiluService.insert(sameDayNotification);
            logger.info("创建就诊当天提醒: yuyuebianhao={}, notificationId={}", yuyuebianhao, sameDayNotification.getId());

            // 异步发送预约成功通知，不阻塞当前事务
            if (asyncEnabled) {
                asyncSendNotification(successNotification.getId());
            } else {
                sendNotification(successNotification);
            }

        } catch (Exception e) {
            logger.error("创建通知记录失败: yuyuebianhao={}", yuyuebianhao, e);
            throw new RuntimeException("创建通知记录失败", e);
        }
    }

    /**
     * 检查指定预约编号的通知记录是否已存在
     * 
     * @param yuyuebianhao 预约编号
     * @return true-已存在, false-不存在
     */
    private boolean isNotificationsExist(String yuyuebianhao) {
        if (yuyuebianhao == null || yuyuebianhao.trim().isEmpty()) {
            return false;
        }
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
        ew.eq("yuyuebianhao", yuyuebianhao);
        return tongzhijiluService.selectCount(ew) > 0;
    }

    /**
     * 创建通知实体对象
     * 
     * @param yuyue 预约信息
     * @param yonghu 用户信息
     * @param yisheng 医生信息
     * @param tongzhileixing 通知类型
     * @param content 通知内容
     * @param now 当前时间
     * @return 通知实体
     */
    private TongzhijiluEntity createNotificationEntity(YishengyuyueEntity yuyue, YonghuEntity yonghu, 
            YishengEntity yisheng, String tongzhileixing, String content, Date now) {
        TongzhijiluEntity notification = new TongzhijiluEntity();
        notification.setYuyuebianhao(yuyue.getYuyuebianhao());
        notification.setYishengzhanghao(yisheng.getYishengzhanghao());
        notification.setYishengxingming(yisheng.getYishengxingming());
        notification.setZhanghao(yonghu.getZhanghao());
        notification.setXingming(yonghu.getXingming());
        notification.setShouji(yonghu.getShouji());
        notification.setJiuzhenshijian(yuyue.getYuyueshijian());
        notification.setTongzhileixing(tongzhileixing);
        notification.setTongzhineirong(content);
        notification.setFasongzhuangtai("0");
        notification.setJieshouzhuangtai("0");
        notification.setChongshicishu(0);
        notification.setAddtime(now);
        return notification;
    }

    /**
     * 异步发送通知
     * 使用@Async注解实现异步执行，不阻塞调用方
     * 
     * @param notificationId 通知记录ID
     */
    @Async("notificationTaskExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void asyncSendNotification(Long notificationId) {
        try {
            // 延迟短暂时间，确保主事务已提交
            Thread.sleep(100);
            
            TongzhijiluEntity notification = tongzhijiluService.selectById(notificationId);
            if (notification == null) {
                logger.warn("异步发送通知失败，记录不存在: notificationId={}", notificationId);
                return;
            }
            
            sendNotification(notification);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("异步发送通知被中断: notificationId={}", notificationId, e);
        } catch (Exception e) {
            logger.error("异步发送通知失败: notificationId={}", notificationId, e);
        }
    }

    /**
     * 发送通知
     * 同步方法，实际执行通知发送逻辑
     * 
     * @param tongzhijilu 通知记录
     * @return true-发送成功, false-发送失败
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean sendNotification(TongzhijiluEntity tongzhijilu) {
        if (tongzhijilu == null || tongzhijilu.getId() == null) {
            logger.error("发送通知失败，参数为空");
            return false;
        }

        Long notificationId = tongzhijilu.getId();
        
        try {
            logger.debug("开始发送通知: notificationId={}, type={}", notificationId, tongzhijilu.getTongzhileixing());
            
            // 实际发送通知
            boolean sendSuccess = doSend(tongzhijilu);

            if (sendSuccess) {
                tongzhijilu.setFasongzhuangtai("1");
                tongzhijilu.setFasongshijian(new Date());
                tongzhijilu.setShibaiyuanyin(null);
                logger.info("通知发送成功: notificationId={}", notificationId);
            } else {
                tongzhijilu.setFasongzhuangtai("2");
                tongzhijilu.setShibaiyuanyin("发送失败");
                logger.warn("通知发送失败: notificationId={}", notificationId);
            }

            tongzhijiluService.updateById(tongzhijilu);
            return sendSuccess;
        } catch (Exception e) {
            logger.error("发送通知异常: notificationId={}", notificationId, e);
            try {
                tongzhijilu.setFasongzhuangtai("2");
                tongzhijilu.setShibaiyuanyin(e.getMessage());
                tongzhijiluService.updateById(tongzhijilu);
            } catch (Exception updateEx) {
                logger.error("更新通知失败状态异常: notificationId={}", notificationId, updateEx);
            }
            return false;
        }
    }

    /**
     * 实际执行发送通知的方法
     * 子类可重写此方法实现具体的发送逻辑（短信、推送等）
     * 
     * @param tongzhijilu 通知记录
     * @return true-发送成功, false-发送失败
     */
    protected boolean doSend(TongzhijiluEntity tongzhijilu) {
        // 模拟发送成功，实际项目中应调用具体的短信/推送接口
        logger.debug("模拟发送通知到手机: {}, 内容: {}", tongzhijilu.getShouji(), 
                tongzhijilu.getTongzhineirong().substring(0, Math.min(50, tongzhijilu.getTongzhineirong().length())) + "...");
        return true;
    }

    /**
     * 处理待发送的通知
     * 定时任务调用，检查并发送已到期的通知
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void processPendingNotifications() {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
        ew.eq("fasongzhuangtai", "0");

        List<TongzhijiluEntity> pendingList = tongzhijiluService.selectList(ew);
        logger.debug("待发送通知数量: {}", pendingList.size());

        for (TongzhijiluEntity notification : pendingList) {
            try {
                // 检查是否需要发送（根据通知类型和就诊时间判断）
                if (shouldSendNow(notification)) {
                    // 添加发送锁检查，防止重复发送
                    if (tryLockNotification(notification.getId())) {
                        sendNotification(notification);
                    } else {
                        logger.warn("通知正在发送中，跳过: notificationId={}", notification.getId());
                    }
                }
            } catch (Exception e) {
                logger.error("处理待发送通知异常: notificationId={}", notification.getId(), e);
            }
        }
    }

    /**
     * 尝试锁定通知记录，防止重复发送
     * 使用数据库乐观锁机制
     * 
     * @param notificationId 通知ID
     * @return true-获取锁成功, false-获取锁失败
     */
    private boolean tryLockNotification(Long notificationId) {
        try {
            TongzhijiluEntity notification = new TongzhijiluEntity();
            notification.setId(notificationId);
            notification.setFasongzhuangtai("0"); // 只有待发送状态才能更新
            // 这里可以通过更新一个version字段或使用数据库锁实现
            // 简化实现：直接返回true，实际项目中应使用分布式锁或数据库乐观锁
            return true;
        } catch (Exception e) {
            logger.error("锁定通知失败: notificationId={}", notificationId, e);
            return false;
        }
    }

    /**
     * 重试发送失败的通知
     * 采用指数退避策略，延迟重试
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void retryFailedNotifications() {
        EntityWrapper<TongzhijiluEntity> ew = new EntityWrapper<>();
        ew.eq("fasongzhuangtai", "2");
        ew.lt("chongshicishu", maxRetryCount);

        List<TongzhijiluEntity> failedList = tongzhijiluService.selectList(ew);
        logger.debug("待重试通知数量: {}", failedList.size());

        for (TongzhijiluEntity notification : failedList) {
            try {
                int retryCount = notification.getChongshicishu();
                
                // 计算延迟时间（指数退避）
                long delaySeconds = calculateRetryDelay(retryCount);
                
                // 检查是否已到重试时间
                Date lastTryTime = notification.getFasongshijian();
                if (lastTryTime != null) {
                    long elapsedSeconds = (System.currentTimeMillis() - lastTryTime.getTime()) / 1000;
                    if (elapsedSeconds < delaySeconds) {
                        logger.debug("通知重试时间未到，跳过: notificationId={}, 还需等待{}秒", 
                                notification.getId(), delaySeconds - elapsedSeconds);
                        continue;
                    }
                }
                
                // 更新重试次数
                notification.setChongshicishu(retryCount + 1);
                notification.setFasongzhuangtai("0"); // 重置为待发送状态
                notification.setShibaiyuanyin(null);
                tongzhijiluService.updateById(notification);
                
                // 发送通知
                logger.info("重试发送通知: notificationId={}, 第{}次重试", notification.getId(), retryCount + 1);
                sendNotification(notification);
                
            } catch (Exception e) {
                logger.error("重试发送通知异常: notificationId={}", notification.getId(), e);
            }
        }
    }

    /**
     * 计算重试延迟时间（指数退避）
     * 公式: initialDelay * (multiplier ^ retryCount)
     * 
     * @param retryCount 已重试次数
     * @return 延迟秒数
     */
    private long calculateRetryDelay(int retryCount) {
        long delay = retryInitialDelay * (long) Math.pow(retryBackoffMultiplier, retryCount);
        // 设置最大延迟为1小时
        return Math.min(delay, 3600);
    }

    /**
     * 判断是否应该现在发送通知
     * 根据通知类型和就诊时间判断
     * 
     * @param notification 通知记录
     * @return true-应该发送, false-不应发送
     */
    private boolean shouldSendNow(TongzhijiluEntity notification) {
        Date now = new Date();
        Date jiuzhenTime = notification.getJiuzhenshijian();

        if (jiuzhenTime == null) {
            return true;
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(jiuzhenTime);

        switch (notification.getTongzhileixing()) {
            case "1": // 预约成功通知 - 立即发送
                return true;
            case "2": // 就诊前一天提醒 - 就诊前一天的早上8点后
                cal.add(Calendar.DAY_OF_MONTH, -1);
                cal.set(Calendar.HOUR_OF_DAY, 8);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                return now.after(cal.getTime());
            case "3": // 就诊当天提醒 - 就诊当天早上8点后
                cal.set(Calendar.HOUR_OF_DAY, 8);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                return now.after(cal.getTime()) && now.before(jiuzhenTime);
            default:
                return true;
        }
    }

    /**
     * 标记通知为已接收
     * 
     * @param id 通知记录ID
     * @throws IllegalArgumentException 当id为空时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsReceived(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("通知ID不能为空");
        }
        
        TongzhijiluEntity notification = tongzhijiluService.selectById(id);
        if (notification != null && "1".equals(notification.getFasongzhuangtai())) {
            notification.setJieshouzhuangtai("1");
            notification.setJieshoushijian(new Date());
            tongzhijiluService.updateById(notification);
            logger.info("标记通知为已接收: notificationId={}", id);
        }
    }

    /**
     * 标记通知为已读
     * 
     * @param id 通知记录ID
     * @throws IllegalArgumentException 当id为空时抛出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("通知ID不能为空");
        }
        
        TongzhijiluEntity notification = tongzhijiluService.selectById(id);
        if (notification != null) {
            notification.setJieshouzhuangtai("2");
            notification.setJieshoushijian(new Date());
            tongzhijiluService.updateById(notification);
            logger.info("标记通知为已读: notificationId={}", id);
        }
    }

    /**
     * 生成预约成功通知内容
     * 
     * @param yuyue 预约信息
     * @param yonghu 用户信息
     * @param yisheng 医生信息
     * @return 通知内容文本
     */
    @Override
    public String generateAppointmentSuccessContent(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng) {
        StringBuilder sb = new StringBuilder();
        sb.append("【预约成功】尊敬的").append(yonghu.getXingming()).append("，您好！\n");
        sb.append("您已成功预约").append(yisheng.getYishengxingming()).append("医生的门诊。\n");
        sb.append("就诊时间：").append(SDF.format(yuyue.getYuyueshijian())).append("\n");
        sb.append("医生电话：").append(yisheng.getDianhua()).append("\n");
        sb.append("请按时就诊，如有变动请提前取消预约。");
        return sb.toString();
    }

    /**
     * 生成就诊前一天提醒内容
     * 
     * @param yuyue 预约信息
     * @param yonghu 用户信息
     * @param yisheng 医生信息
     * @return 通知内容文本
     */
    @Override
    public String generateOneDayBeforeContent(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng) {
        StringBuilder sb = new StringBuilder();
        sb.append("【就诊提醒】尊敬的").append(yonghu.getXingming()).append("，您好！\n");
        sb.append("明天（").append(SDF.format(yuyue.getYuyueshijian())).append("）是您预约");
        sb.append(yisheng.getYishengxingming()).append("医生的就诊时间。\n");
        sb.append("请提前做好准备，按时就诊。");
        return sb.toString();
    }

    /**
     * 生成就诊当天提醒内容
     * 
     * @param yuyue 预约信息
     * @param yonghu 用户信息
     * @param yisheng 医生信息
     * @return 通知内容文本
     */
    @Override
    public String generateSameDayContent(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng) {
        StringBuilder sb = new StringBuilder();
        sb.append("【就诊提醒】尊敬的").append(yonghu.getXingming()).append("，您好！\n");
        sb.append("今天（").append(SDF.format(yuyue.getYuyueshijian())).append("）是您预约");
        sb.append(yisheng.getYishengxingming()).append("医生的就诊时间。\n");
        sb.append("请准时到达医院，祝您早日康复！");
        return sb.toString();
    }
}
