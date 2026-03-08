package com.cl.utils;

import com.cl.entity.JiuzhentongzhiEntity;
import com.cl.entity.TongzhisongjiluEntity;
import com.cl.entity.YishengyuyueEntity;
import com.cl.service.JiuzhentongzhiService;
import com.cl.service.TongzhisongjiluService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 通知工具类
 * 处理预约通知的创建、发送和重试逻辑
 */
@Component
public class NotificationUtil {

    private static final Logger logger = LoggerFactory.getLogger(NotificationUtil.class);

    @Autowired
    private JiuzhentongzhiService jiuzhentongzhiService;

    @Autowired
    private TongzhisongjiluService tongzhisongjiluService;

    @Value("${notification.max-retry-count:3}")
    private int maxRetryCount;

    private static final SimpleDateFormat SDF = new SimpleDateFormat("yyyyMMddHHmmss");
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy年MM月dd日 HH:mm");

    /**
     * 预约成功后创建所有通知记录（事务内执行）
     * @param yuyue 预约信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createNotificationsOnReservation(YishengyuyueEntity yuyue) {
        if (yuyue == null) {
            logger.warn("预约信息为空，跳过通知创建");
            return;
        }
        
        String baseTongzhiNo = SDF.format(new Date());

        // 创建预约成功通知
        createNotificationInternal(yuyue, baseTongzhiNo + "01", "预约成功通知", 
            "您好，您的预约已成功！预约时间：" + formatDate(yuyue.getYuyueshijian()));

        // 创建就诊前一天提醒
        createNotificationInternal(yuyue, baseTongzhiNo + "02", "就诊前一天提醒", 
            "您好，明天您有预约就诊，请记得准时前往！预约时间：" + formatDate(yuyue.getYuyueshijian()));

        // 创建就诊当天提醒
        createNotificationInternal(yuyue, baseTongzhiNo + "03", "就诊当天提醒", 
            "您好，今天您有预约就诊，请准时前往！预约时间：" + formatDate(yuyue.getYuyueshijian()));
        
        logger.info("预约[{}]通知记录创建完成", yuyue.getYuyuebianhao());
    }

    /**
     * 医生审核后发送通知
     * @param yuyue 预约信息
     * @param approved 是否审核通过
     * @param reply 审核回复
     */
    @Transactional(rollbackFor = Exception.class)
    public void createAuditNotification(YishengyuyueEntity yuyue, boolean approved, String reply) {
        if (yuyue == null) {
            logger.warn("预约信息为空，跳过审核通知创建");
            return;
        }
        
        String baseTongzhiNo = SDF.format(new Date());
        String content = approved 
            ? "您好，您的预约已审核通过！预约时间：" + formatDate(yuyue.getYuyueshijian()) 
            : "您好，您的预约未通过审核，原因：" + (reply != null ? reply : "无");
        
        String type = approved ? "预约审核通过通知" : "预约审核拒绝通知";
        
        createNotificationInternal(yuyue, baseTongzhiNo + "04", type, content);
        logger.info("预约[{}]审核通知创建完成，状态：{}", yuyue.getYuyuebianhao(), approved ? "通过" : "拒绝");
    }

    /**
     * 内部方法：创建单个通知记录（不发送）
     */
    private void createNotificationInternal(YishengyuyueEntity yuyue, String tongzhiNo, 
                                          String tongzhiType, String content) {
        // 创建就诊通知记录
        JiuzhentongzhiEntity jiuzhentongzhi = new JiuzhentongzhiEntity();
        jiuzhentongzhi.setTongzhibianhao(tongzhiNo);
        jiuzhentongzhi.setYishengzhanghao(yuyue.getYishengzhanghao());
        jiuzhentongzhi.setDianhua(yuyue.getDianhua());
        jiuzhentongzhi.setJiuzhenshijian(yuyue.getYuyueshijian());
        jiuzhentongzhi.setTongzhishijian(new Date());
        jiuzhentongzhi.setZhanghao(yuyue.getZhanghao());
        jiuzhentongzhi.setShouji(yuyue.getShouji());
        jiuzhentongzhi.setTongzhibeizhu(tongzhiType);
        jiuzhentongzhi.setFasongzhuangtai("未发送");
        jiuzhentongzhi.setAddtime(new Date());
        
        jiuzhentongzhiService.insert(jiuzhentongzhi);

        // 创建通知发送记录
        TongzhisongjiluEntity songjilu = new TongzhisongjiluEntity();
        songjilu.setTongzhibianhao(tongzhiNo);
        songjilu.setTongzhileixing(tongzhiType);
        songjilu.setZhanghao(yuyue.getZhanghao());
        songjilu.setShouji(yuyue.getShouji());
        songjilu.setTongzhineirong(content);
        songjilu.setSongzhuangtai("待发送");
        songjilu.setChongshicishu(0);
        songjilu.setMaxChongshicishu(maxRetryCount);
        songjilu.setAddtime(new Date());
        
        tongzhisongjiluService.insert(songjilu);
    }

    /**
     * 异步发送通知
     * @param recordId 通知发送记录ID
     */
    @Async("notificationExecutor")
    public void sendNotificationAsync(Long recordId) {
        if (recordId == null) {
            logger.warn("通知记录ID为空，跳过发送");
            return;
        }
        
        TongzhisongjiluEntity record = tongzhisongjiluService.selectById(recordId);
        if (record == null) {
            logger.warn("通知记录不存在，ID：{}", recordId);
            return;
        }
        
        sendNotification(record);
    }

    /**
     * 发送通知
     * @param record 通知发送记录
     */
    public void sendNotification(TongzhisongjiluEntity record) {
        if (record == null) {
            logger.warn("通知记录为空，跳过发送");
            return;
        }
        
        Long recordId = record.getId();
        String tongzhibianhao = record.getTongzhibianhao();
        
        try {
            logger.info("开始发送通知，记录ID：{}，通知编号：{}", recordId, tongzhibianhao);
            
            // 更新状态为发送中
            record.setSongzhuangtai("发送中");
            record.setSongshijian(new Date());
            tongzhisongjiluService.updateById(record);

            // 模拟发送通知（实际项目中替换为真实的短信/邮件/推送服务）
            boolean sendSuccess = simulateSendNotification(record);

            if (sendSuccess) {
                // 发送成功
                record.setSongzhuangtai("成功");
                record.setLastChongshishijian(new Date());
                logger.info("通知发送成功，记录ID：{}", recordId);
            } else {
                // 发送失败，增加重试次数
                Integer currentRetry = record.getChongshicishu() == null ? 0 : record.getChongshicishu();
                Integer newRetryCount = currentRetry + 1;
                
                record.setChongshicishu(newRetryCount);
                record.setLastChongshishijian(new Date());
                
                // 检查是否超过最大重试次数
                if (newRetryCount >= record.getMaxChongshicishu()) {
                    record.setSongzhuangtai("失败");
                    record.setShibaiyuanyin("重试次数已达上限：" + newRetryCount + "次");
                    logger.error("通知发送失败，已达最大重试次数，记录ID：{}", recordId);
                } else {
                    record.setSongzhuangtai("失败");
                    record.setShibaiyuanyin("模拟发送失败，等待重试");
                    logger.warn("通知发送失败，等待重试，记录ID：{}，当前重试次数：{}", recordId, newRetryCount);
                }
            }
            
            tongzhisongjiluService.updateById(record);

            // 同时更新就诊通知的状态
            updateJiuzhentongzhiStatus(tongzhibianhao, sendSuccess ? "已发送" : "发送失败");

        } catch (Exception e) {
            logger.error("通知发送异常，记录ID：{}", recordId, e);
            
            Integer currentRetry = record.getChongshicishu() == null ? 0 : record.getChongshicishu();
            Integer newRetryCount = currentRetry + 1;
            
            record.setChongshicishu(newRetryCount);
            record.setLastChongshishijian(new Date());
            record.setShibaiyuanyin("发送异常：" + e.getMessage());
            
            if (newRetryCount >= record.getMaxChongshicishu()) {
                record.setSongzhuangtai("失败");
            } else {
                record.setSongzhuangtai("失败");
            }
            
            tongzhisongjiluService.updateById(record);
            updateJiuzhentongzhiStatus(tongzhibianhao, "发送失败");
        }
    }

    /**
     * 模拟通知发送
     * @param record 通知发送记录
     * @return 是否发送成功
     */
    private boolean simulateSendNotification(TongzhisongjiluEntity record) {
        // 这里模拟发送，90%成功率
        return Math.random() > 0.1;
    }

    /**
     * 更新就诊通知状态
     * @param tongzhibianhao 通知编号
     * @param status 状态
     */
    private void updateJiuzhentongzhiStatus(String tongzhibianhao, String status) {
        if (StringUtils.isEmpty(tongzhibianhao)) {
            return;
        }
        
        try {
            JiuzhentongzhiEntity query = new JiuzhentongzhiEntity();
            query.setTongzhibianhao(tongzhibianhao);
            JiuzhentongzhiEntity jiuzhentongzhi = jiuzhentongzhiService.selectOne(
                new com.baomidou.mybatisplus.mapper.EntityWrapper<>(query));
            
            if (jiuzhentongzhi != null) {
                jiuzhentongzhi.setFasongzhuangtai(status);
                jiuzhentongzhiService.updateById(jiuzhentongzhi);
            }
        } catch (Exception e) {
            logger.error("更新就诊通知状态失败，通知编号：{}", tongzhibianhao, e);
        }
    }

    /**
     * 格式化日期
     * @param date 日期
     * @return 格式化后的日期字符串
     */
    private String formatDate(Date date) {
        if (date == null) return "";
        return DATE_FORMAT.format(date);
    }
}
