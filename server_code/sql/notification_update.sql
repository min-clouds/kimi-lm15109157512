-- 数据库更新脚本
-- 用于添加通知发送记录功能

-- 1. 为jiuzhentongzhi表添加fasongzhuangtai字段
ALTER TABLE `jiuzhentongzhi` ADD COLUMN `fasongzhuangtai` VARCHAR(50) DEFAULT '未发送' COMMENT '发送状态：未发送、已发送、发送失败' AFTER `tongzhibeizhu`;

-- 2. 创建通知发送记录表
DROP TABLE IF EXISTS `tongzhisongjilu`;
CREATE TABLE `tongzhisongjilu` (
  `id` BIGINT(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `addtime` TIMESTAMP(0) NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `tongzhibianhao` VARCHAR(200) NULL DEFAULT NULL COMMENT '关联通知编号',
  `tongzhileixing` VARCHAR(200) NULL DEFAULT NULL COMMENT '通知类型',
  `zhanghao` VARCHAR(200) NULL DEFAULT NULL COMMENT '接收人账号',
  `shouji` VARCHAR(200) NULL DEFAULT NULL COMMENT '接收手机',
  `tongzhineirong` TEXT NULL DEFAULT NULL COMMENT '通知内容',
  `songzhuangtai` VARCHAR(50) NULL DEFAULT '待发送' COMMENT '发送状态：待发送、发送中、成功、失败',
  `songshijian` DATETIME(0) NULL DEFAULT NULL COMMENT '发送时间',
  `chongshicishu` INT(11) NULL DEFAULT 0 COMMENT '重试次数',
  `max_chongshicishu` INT(11) NULL DEFAULT 3 COMMENT '最大重试次数',
  `shibaiyuanyin` TEXT NULL DEFAULT NULL COMMENT '失败原因',
  `last_chongshishijian` DATETIME(0) NULL DEFAULT NULL COMMENT '最后重试时间',
  `guanliyuanbeizhu` TEXT NULL DEFAULT NULL COMMENT '管理员备注',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_tongzhibianhao` (`tongzhibianhao`) USING BTREE,
  INDEX `idx_songzhuangtai` (`songzhuangtai`) USING BTREE
) ENGINE = INNODB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通知发送记录' ROW_FORMAT = DYNAMIC;
