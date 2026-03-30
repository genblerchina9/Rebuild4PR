-- ============================================================
-- 定时任务日志管理
-- @version 1.0.0
-- @date 2026-03-29
-- ============================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 表结构：定时任务执行日志
-- ----------------------------
DROP TABLE IF EXISTS `sys_job_log`;
CREATE TABLE `sys_job_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `task_name`   VARCHAR(100) NOT NULL                COMMENT '任务名称',
  `task_group`  VARCHAR(50)  DEFAULT 'DEFAULT'       COMMENT '任务分组',
  `cron_expr`   VARCHAR(50)  DEFAULT NULL            COMMENT 'Cron表达式',
  `status`      TINYINT      NOT NULL DEFAULT 0      COMMENT '执行状态：0=成功 1=失败',
  `start_time`  DATETIME     NOT NULL                COMMENT '开始时间',
  `end_time`    DATETIME     DEFAULT NULL            COMMENT '结束时间',
  `duration_ms` BIGINT       DEFAULT NULL            COMMENT '执行耗时(毫秒)',
  `result_msg`  VARCHAR(500) DEFAULT NULL            COMMENT '执行结果摘要',
  `error_msg`   TEXT         DEFAULT NULL            COMMENT '失败错误信息',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  INDEX `idx_task_name` (`task_name`),
  INDEX `idx_status` (`status`),
  INDEX `idx_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='定时任务执行日志';

-- ----------------------------
-- 2. 菜单：定时任务日志（挂在系统管理下）
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `deleted`)
VALUES (6000, '定时任务日志', 1, 9, 'jobLog', 'system/jobLog/index', 'C', 1, 1, 'system:job:list', 'timer', 0);

-- ----------------------------
-- 3. 按钮权限
-- ----------------------------
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `deleted`)
VALUES
(6001, '任务日志查询', 6000, 1, '', '', 'F', 1, 1, 'system:job:query', '', 0),
(6002, '任务日志删除', 6000, 2, '', '', 'F', 1, 1, 'system:job:remove', '', 0),
(6003, '任务日志导出', 6000, 3, '', '', 'F', 1, 1, 'system:job:export', '', 0),
(6004, '任务手动触发', 6000, 4, '', '', 'F', 1, 1, 'system:job:trigger', '', 0);
