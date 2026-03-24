-- 流程通知配置表
CREATE TABLE `wf_process_notification_config` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `process_definition_id` bigint(20) NOT NULL COMMENT '流程定义ID',
  `process_key` varchar(100) NOT NULL COMMENT '流程标识',
  `notify_creator` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否通知申请人',
  `notify_prev_approver` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否通知上一步审批人',
  `notify_roles` varchar(500) DEFAULT NULL COMMENT '通知角色,逗号分隔',
  `comment_required` tinyint(1) NOT NULL DEFAULT 1 COMMENT '驳回时是否必须填写原因',
  `enable_notification` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否启用流程级通知',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '删除标志（0-未删除，1-已删除）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_process_definition_id` (`process_definition_id`),
  KEY `idx_process_key` (`process_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流程通知配置表';
