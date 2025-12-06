-- ===================================
-- 测试组织架构数据
-- ===================================

-- 插入组织架构数据
INSERT INTO `sys_organization` (`id`, `org_name`, `org_code`, `org_level`, `parent_id`, `sort_order`, `status`, `leader`, `phone`, `email`, `description`, `create_time`, `update_time`, `org_path`) VALUES
(1, '总公司', 'HQ', 1, 0, 1, 1, '张总', '13800138000', 'ceo@mall.com', '总部组织', NOW(), NOW(), '/1/'),
(2, '北京分公司', 'BJ_BRANCH', 2, 1, 1, 1, '李总', '13800138001', 'bj@mall.com', '北京分公司', NOW(), NOW(), '/1/2/'),
(3, '上海分公司', 'SH_BRANCH', 2, 1, 2, 1, '王总', '13800138002', 'sh@mall.com', '上海分公司', NOW(), NOW(), '/1/3/'),
(13, '广州分公司', 'GZ_BRANCH', 2, 1, 3, 1, '陈总', '13800138003', 'gz@mall.com', '广州分公司', NOW(), NOW(), '/1/13/'),
(14, '深圳分公司', 'SZ_BRANCH', 2, 1, 4, 1, '刘总', '13800138004', 'sz@mall.com', '深圳分公司', NOW(), NOW(), '/1/14/'),
(15, '成都分公司', 'CD_BRANCH', 2, 1, 5, 1, '赵总', '13800138005', 'cd@mall.com', '成都分公司', NOW(), NOW(), '/1/15/'),
(4, '技术部', 'TECH_DEPT', 3, 2, 1, 1, '李经理', '13800138010', 'tech@mall.com', '技术部门', NOW(), NOW(), '/1/2/4/'),
(5, '市场部', 'MARKET_DEPT', 3, 2, 2, 1, '赵经理', '13800138011', 'market@mall.com', '市场部门', NOW(), NOW(), '/1/2/5/'),
(6, '财务部', 'FINANCE_DEPT', 3, 2, 3, 1, '钱经理', '13800138012', 'finance@mall.com', '财务部门', NOW(), NOW(), '/1/2/6/'),
(7, '人事部', 'HR_DEPT', 3, 2, 4, 1, '孙经理', '13800138013', 'hr@mall.com', '人事部门', NOW(), NOW(), '/1/2/7/'),
(8, '技术一部', 'TECH_TEAM_1', 4, 4, 1, 1, '周组长', '13800138020', 'tech1@mall.com', '技术一组', NOW(), NOW(), '/1/2/4/8/'),
(9, '技术二部', 'TECH_TEAM_2', 4, 4, 2, 1, '吴组长', '13800138021', 'tech2@mall.com', '技术二组', NOW(), NOW(), '/1/2/4/9/'),
(10, '运营部', 'OPERATIONS_DEPT', 3, 3, 1, 1, '郑经理', '13800138014', 'ops@mall.com', '运营部门', NOW(), NOW(), '/1/3/10/'),
(11, '销售部', 'SALES_DEPT', 3, 3, 2, 1, '冯经理', '13800138015', 'sales@mall.com', '销售部门', NOW(), NOW(), '/1/3/11/'),
(12, '客服部', 'CS_DEPT', 3, 3, 3, 1, '陈经理', '13800138016', 'cs@mall.com', '客服部门', NOW(), NOW(), '/1/3/12/');

-- 为admin用户分配组织权限
INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES
(1, 1, 1, NOW(), NOW()),   -- 总部 - 默认
(1, 2, 0, NOW(), NOW()),   -- 北京分公司
(1, 3, 0, NOW(), NOW()),   -- 上海分公司
(1, 13, 0, NOW(), NOW()),  -- 广州分公司
(1, 14, 0, NOW(), NOW()),  -- 深圳分公司
(1, 15, 0, NOW(), NOW()),  -- 成都分公司
(1, 4, 0, NOW(), NOW()),   -- 技术部（用于测试拒绝登录）
(1, 5, 0, NOW(), NOW()),  -- 市场部
(1, 6, 0, NOW(), NOW()),  -- 财务部
(1, 7, 0, NOW(), NOW()),  -- 人事部
(1, 8, 0, NOW(), NOW()),  -- 技术一部
(1, 9, 0, NOW(), NOW()),  -- 技术二部
(1, 10, 0, NOW(), NOW()), -- 运营部
(1, 11, 0, NOW(), NOW()), -- 销售部
(1, 12, 0, NOW(), NOW()); -- 客服部

-- 创建测试用户（如果有必要）
-- 注意：admin用户应该已经存在，不需要再次创建

-- 如果需要其他测试用户，可以添加：
-- INSERT INTO `sys_user` (`id`, `username`, `password`, `realname`, `email`, `status`, `create_time`, `update_time`) VALUES
-- (2, 'testuser', '$2a$10$XlJYwvfp6LM/pZi5wRjBae5BXmGynOnHvs4llKoFPLNIH2T1LbG3i', '测试用户', 'test@mall.com', 1, NOW(), NOW());

-- 为测试用户分配部分组织权限
-- INSERT INTO `sys_user_login_org` (`user_id`, `org_id`, `is_default`, `create_time`, `update_time`) VALUES
-- (2, 2, 1, NOW(), NOW()),  -- 北京分公司 - 默认
-- (2, 4, 0, NOW(), NOW()),  -- 技术部
-- (2, 5, 0, NOW(), NOW());  -- 市场部