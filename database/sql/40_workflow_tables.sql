USE mall_manage_system;

-- ----------------------------
-- 轻量级工作流引擎表（基于LogicFlow）
-- ----------------------------

-- 流程定义表（存储LogicFlow JSON）
DROP TABLE IF EXISTS `wf_process_definition`;
CREATE TABLE `wf_process_definition` (
    `id` bigint NOT NULL COMMENT '流程定义ID',
    `process_key` varchar(100) NOT NULL COMMENT '流程标识',
    `process_name` varchar(200) NOT NULL COMMENT '流程名称',
    `process_version` int DEFAULT 1 COMMENT '流程版本',
    `category` varchar(100) DEFAULT NULL COMMENT '流程分类',
    `description` varchar(500) DEFAULT NULL COMMENT '流程描述',
    `graph_data` mediumtext COMMENT 'LogicFlow流程图JSON数据',
    `business_type` varchar(50) DEFAULT NULL COMMENT '业务类型（CONTRACT合同 MERCHANT招商 OTHER其他）',
    `form_config` text COMMENT '表单配置JSON',
    `deployed` tinyint DEFAULT 0 COMMENT '是否已发布：0否 1是',
    `deploy_time` datetime DEFAULT NULL COMMENT '发布时间',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_process_key_version` (`process_key`, `process_version`),
    KEY `idx_business_type` (`business_type`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='流程定义表';

-- 流程节点配置表
DROP TABLE IF EXISTS `wf_node_config`;
CREATE TABLE `wf_node_config` (
    `id` bigint NOT NULL COMMENT '节点配置ID',
    `process_definition_id` bigint NOT NULL COMMENT '流程定义ID',
    `node_id` varchar(100) NOT NULL COMMENT '节点标识（LogicFlow节点ID）',
    `node_name` varchar(200) NOT NULL COMMENT '节点名称',
    `node_type` varchar(50) DEFAULT 'TASK' COMMENT '节点类型（START开始 END结束 TASK任务 CONDITION条件）',
    `assignee_type` varchar(50) DEFAULT 'SPECIFIC_USER' COMMENT '审批人类型（SPECIFIC_USER指定用户 ROLE角色 DEPT部门 INITIATOR发起人）',
    `assignee_ids` varchar(500) DEFAULT NULL COMMENT '审批人ID列表（逗号分隔）',
    `assignee_names` varchar(500) DEFAULT NULL COMMENT '审批人名称列表（逗号分隔）',
    `multi_instance_type` varchar(20) DEFAULT NULL COMMENT '多实例类型（SEQUENTIAL顺序审批 PARALLEL并行审批）',
    `pass_ratio` int DEFAULT 100 COMMENT '通过比例（并行审批时，通过的比例）',
    `timeout_hours` int DEFAULT NULL COMMENT '超时时间（小时）',
    `timeout_action` varchar(50) DEFAULT NULL COMMENT '超时动作（REMIND提醒 AUTO_PASS自动通过 AUTO_REJECT自动驳回）',
    `node_properties` text COMMENT '节点扩展属性JSON',
    `sort_order` int DEFAULT 0 COMMENT '节点顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_definition_node` (`process_definition_id`, `node_id`),
    KEY `idx_process_definition_id` (`process_definition_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='流程节点配置表';

-- 流程实例表
DROP TABLE IF EXISTS `wf_process_instance`;
CREATE TABLE `wf_process_instance` (
    `id` bigint NOT NULL COMMENT '流程实例ID',
    `process_definition_id` bigint NOT NULL COMMENT '流程定义ID',
    `process_key` varchar(100) NOT NULL COMMENT '流程标识',
    `process_name` varchar(200) DEFAULT NULL COMMENT '流程名称',
    `business_type` varchar(50) NOT NULL COMMENT '业务类型（CONTRACT合同 MERCHANT招商 OTHER其他）',
    `business_id` bigint NOT NULL COMMENT '业务ID',
    `business_title` varchar(500) DEFAULT NULL COMMENT '业务标题',
    `business_url` varchar(500) DEFAULT NULL COMMENT '业务详情URL',
    `initiator_id` bigint NOT NULL COMMENT '发起人ID',
    `initiator_name` varchar(100) DEFAULT NULL COMMENT '发起人姓名',
    `initiator_dept_id` bigint DEFAULT NULL COMMENT '发起人部门ID',
    `initiator_dept_name` varchar(100) DEFAULT NULL COMMENT '发起人部门名称',
    `current_node_id` varchar(100) DEFAULT NULL COMMENT '当前节点ID',
    `current_node_name` varchar(200) DEFAULT NULL COMMENT '当前节点名称',
    `instance_status` varchar(20) DEFAULT 'RUNNING' COMMENT '流程状态（RUNNING进行中 COMPLETED已完成 REJECTED已驳回 CANCELLED已取消 SUSPENDED已挂起）',
    `result` varchar(50) DEFAULT NULL COMMENT '审批结果（APPROVED通过 REJECTED驳回）',
    `start_time` datetime DEFAULT NULL COMMENT '开始时间',
    `end_time` datetime DEFAULT NULL COMMENT '结束时间',
    `duration` bigint DEFAULT NULL COMMENT '耗时（毫秒）',
    `variables` text COMMENT '流程变量JSON',
    `graph_snapshot` mediumtext COMMENT '流程图快照（启动时的流程定义）',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_process_definition_id` (`process_definition_id`),
    KEY `idx_business` (`business_type`, `business_id`),
    KEY `idx_initiator_id` (`initiator_id`),
    KEY `idx_instance_status` (`instance_status`),
    KEY `idx_start_time` (`start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='流程实例表';

-- 任务表
DROP TABLE IF EXISTS `wf_task`;
CREATE TABLE `wf_task` (
    `id` bigint NOT NULL COMMENT '任务ID',
    `process_instance_id` bigint NOT NULL COMMENT '流程实例ID',
    `process_definition_id` bigint NOT NULL COMMENT '流程定义ID',
    `node_id` varchar(100) NOT NULL COMMENT '节点ID',
    `task_name` varchar(200) NOT NULL COMMENT '任务名称',
    `task_type` varchar(50) DEFAULT 'APPROVAL' COMMENT '任务类型（APPROVAL审批 COUNTERSIGN会签 NOTIFY知会）',
    `business_type` varchar(50) DEFAULT NULL COMMENT '业务类型',
    `business_id` bigint DEFAULT NULL COMMENT '业务ID',
    `business_title` varchar(500) DEFAULT NULL COMMENT '业务标题',
    `assignee_id` bigint DEFAULT NULL COMMENT '当前处理人ID',
    `assignee_name` varchar(100) DEFAULT NULL COMMENT '当前处理人姓名',
    `original_assignee_id` bigint DEFAULT NULL COMMENT '原处理人ID（转办前）',
    `task_status` varchar(20) DEFAULT 'PENDING' COMMENT '任务状态（PENDING待处理 COMPLETED已完成 CANCELLED已取消 TRANSFERRED已转办）',
    `action` varchar(50) DEFAULT NULL COMMENT '操作动作（APPROVE通过 REJECT驳回 TRANSFER转办）',
    `comment` varchar(2000) DEFAULT NULL COMMENT '审批意见',
    `form_data` text COMMENT '表单数据JSON',
    `receive_time` datetime DEFAULT NULL COMMENT '接收时间',
    `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
    `due_date` datetime DEFAULT NULL COMMENT '截止日期',
    `priority` int DEFAULT 50 COMMENT '优先级（0-100，越大越优先）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_process_instance_id` (`process_instance_id`),
    KEY `idx_assignee_id` (`assignee_id`),
    KEY `idx_task_status` (`task_status`),
    KEY `idx_business` (`business_type`, `business_id`),
    KEY `idx_receive_time` (`receive_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务表';

-- 审批记录表
DROP TABLE IF EXISTS `wf_approval_record`;
CREATE TABLE `wf_approval_record` (
    `id` bigint NOT NULL COMMENT '审批记录ID',
    `process_instance_id` bigint NOT NULL COMMENT '流程实例ID',
    `task_id` bigint DEFAULT NULL COMMENT '任务ID',
    `node_id` varchar(100) DEFAULT NULL COMMENT '节点ID',
    `node_name` varchar(200) DEFAULT NULL COMMENT '节点名称',
    `business_type` varchar(50) DEFAULT NULL COMMENT '业务类型',
    `business_id` bigint DEFAULT NULL COMMENT '业务ID',
    `operator_id` bigint NOT NULL COMMENT '操作人ID',
    `operator_name` varchar(100) DEFAULT NULL COMMENT '操作人姓名',
    `operator_dept_id` bigint DEFAULT NULL COMMENT '操作人部门ID',
    `operator_dept_name` varchar(100) DEFAULT NULL COMMENT '操作人部门名称',
    `action` varchar(50) NOT NULL COMMENT '操作动作（START发起 APPROVE通过 REJECT驳回 TRANSFER转办 WITHDRAW撤回 CANCEL取消）',
    `action_name` varchar(50) DEFAULT NULL COMMENT '操作动作名称',
    `comment` varchar(2000) DEFAULT NULL COMMENT '审批意见',
    `attachments` varchar(2000) DEFAULT NULL COMMENT '附件列表JSON',
    `target_user_id` bigint DEFAULT NULL COMMENT '目标用户ID（转办时）',
    `target_user_name` varchar(100) DEFAULT NULL COMMENT '目标用户姓名',
    `form_data` text COMMENT '表单数据JSON',
    `operate_time` datetime NOT NULL COMMENT '操作时间',
    `duration` bigint DEFAULT NULL COMMENT '处理耗时（毫秒）',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_process_instance_id` (`process_instance_id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_operator_id` (`operator_id`),
    KEY `idx_business` (`business_type`, `business_id`),
    KEY `idx_operate_time` (`operate_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审批记录表';

-- 业务流程关联表
DROP TABLE IF EXISTS `wf_business_process`;
CREATE TABLE `wf_business_process` (
    `id` bigint NOT NULL COMMENT '关联ID',
    `business_type` varchar(50) NOT NULL COMMENT '业务类型（CONTRACT合同 MERCHANT招商 OTHER其他）',
    `business_type_name` varchar(100) DEFAULT NULL COMMENT '业务类型名称',
    `process_definition_id` bigint NOT NULL COMMENT '流程定义ID',
    `process_key` varchar(100) NOT NULL COMMENT '流程标识',
    `process_name` varchar(200) DEFAULT NULL COMMENT '流程名称',
    `trigger_event` varchar(100) DEFAULT 'SUBMIT' COMMENT '触发事件（SUBMIT提交 CREATE创建 UPDATE更新）',
    `trigger_condition` varchar(500) DEFAULT NULL COMMENT '触发条件表达式',
    `auto_start` tinyint DEFAULT 1 COMMENT '是否自动启动：0否 1是',
    `callback_class` varchar(200) DEFAULT NULL COMMENT '业务回调类全限定名',
    `priority` int DEFAULT 0 COMMENT '优先级（多个配置时按优先级选择）',
    `effective_start_time` datetime DEFAULT NULL COMMENT '生效开始时间',
    `effective_end_time` datetime DEFAULT NULL COMMENT '生效结束时间',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_business_type` (`business_type`),
    KEY `idx_process_definition_id` (`process_definition_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务流程关联表';
