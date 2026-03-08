package com.cl.service;

import com.cl.entity.YishengyuyueEntity;
import com.cl.entity.YonghuEntity;
import com.cl.entity.YishengEntity;
import com.cl.entity.TongzhijiluEntity;

import java.util.Date;
import java.util.List;

/**
 * 通知服务接口
 */
public interface NotificationService {

    /**
     * 预约成功后创建所有通知记录
     * @param yuyue 预约信息
     * @param yonghu 用户信息
     * @param yisheng 医生信息
     */
    void createNotifications(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng);

    /**
     * 发送通知
     * @param tongzhijilu 通知记录
     * @return 是否发送成功
     */
    boolean sendNotification(TongzhijiluEntity tongzhijilu);

    /**
     * 处理待发送的通知（定时任务调用）
     */
    void processPendingNotifications();

    /**
     * 重试发送失败的通知（定时任务调用）
     */
    void retryFailedNotifications();

    /**
     * 标记通知为已接收
     * @param id 通知记录ID
     */
    void markAsReceived(Long id);

    /**
     * 标记通知为已读
     * @param id 通知记录ID
     */
    void markAsRead(Long id);

    /**
     * 生成预约成功通知内容
     */
    String generateAppointmentSuccessContent(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng);

    /**
     * 生成就诊前一天提醒内容
     */
    String generateOneDayBeforeContent(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng);

    /**
     * 生成就诊当天提醒内容
     */
    String generateSameDayContent(YishengyuyueEntity yuyue, YonghuEntity yonghu, YishengEntity yisheng);
}
