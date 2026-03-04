-- ============================================================
-- 菜单图标统一升级为 Lucide 图标名称
-- 解决问题：图标缺失（DB名经过两层映射后找不到对应Lucide组件）
--           图标重复（同级菜单使用相同图标难以区分）
-- 执行时间：2026-03-01
-- ============================================================

-- ==================== 顶级菜单 (parent_id = 0) ====================
-- 12个顶级菜单使用12个不同图标
UPDATE sys_menu SET icon = 'Settings' WHERE id = 1;       -- 系统管理
UPDATE sys_menu SET icon = 'Building2' WHERE id = 10;     -- 资产管理
UPDATE sys_menu SET icon = 'Handshake' WHERE id = 1200;   -- 招商管理
UPDATE sys_menu SET icon = 'FileCheck' WHERE id = 30;     -- 合同管理
UPDATE sys_menu SET icon = 'Activity' WHERE id = 40;      -- 营运管理
UPDATE sys_menu SET icon = 'Wallet' WHERE id = 50;        -- 缴费管理
UPDATE sys_menu SET icon = 'PieChart' WHERE id = 60;      -- 报表中心
UPDATE sys_menu SET icon = 'Store' WHERE id = 70;         -- 商场管理
UPDATE sys_menu SET icon = 'Users' WHERE id = 80;         -- 租户管理
UPDATE sys_menu SET icon = 'Megaphone' WHERE id = 90;     -- 营销管理
UPDATE sys_menu SET icon = 'Zap' WHERE id = 100;          -- 能源管理
UPDATE sys_menu SET icon = 'GitBranch' WHERE id = 2000;   -- 工作流程

-- ==================== 系统管理 (parent_id = 1) ====================
UPDATE sys_menu SET icon = 'User' WHERE id = 2;           -- 用户管理
UPDATE sys_menu SET icon = 'Shield' WHERE id = 3;         -- 角色管理
UPDATE sys_menu SET icon = 'Building' WHERE id = 1007;    -- 组织管理
UPDATE sys_menu SET icon = 'List' WHERE id = 4;           -- 菜单管理
UPDATE sys_menu SET icon = 'Folder' WHERE id = 5;         -- 部门管理
UPDATE sys_menu SET icon = 'Lock' WHERE id = 6;           -- 权限分配
UPDATE sys_menu SET icon = 'Grid3x3' WHERE id = 7;        -- 权限矩阵
UPDATE sys_menu SET icon = 'FileText' WHERE id = 8;       -- 系统日志
UPDATE sys_menu SET icon = 'Tag' WHERE id = 1006;         -- 业态分类
UPDATE sys_menu SET icon = 'DollarSign' WHERE id = 2070;  -- 费用项目管理
UPDATE sys_menu SET icon = 'CreditCard' WHERE id = 2080;  -- 付款方式管理
UPDATE sys_menu SET icon = 'Calendar' WHERE id = 2090;    -- 合同分段配置
UPDATE sys_menu SET icon = 'Clock' WHERE id = 2100;       -- 月度费用分解
UPDATE sys_menu SET icon = 'ClipboardList' WHERE id = 2110; -- 应收应付计划

-- ==================== 资产管理 (parent_id = 10) ====================
UPDATE sys_menu SET icon = 'FileSpreadsheet' WHERE id = 11; -- 资产档案
UPDATE sys_menu SET icon = 'LayoutDashboard' WHERE id = 12; -- 资产总览
UPDATE sys_menu SET icon = 'Monitor' WHERE id = 13;         -- 广告位管理
UPDATE sys_menu SET icon = 'Building' WHERE id = 14;        -- 楼栋管理

-- ==================== 合同管理 (parent_id = 30) ====================
UPDATE sys_menu SET icon = 'ScrollText' WHERE id = 31;    -- 租赁合同

-- ==================== 营运管理 (parent_id = 40) ====================
UPDATE sys_menu SET icon = 'Hammer' WHERE id = 1410;        -- 开业筹备管理
UPDATE sys_menu SET icon = 'ClipboardCheck' WHERE id = 41;  -- 现场管理
UPDATE sys_menu SET icon = 'BarChart3' WHERE id = 1420;     -- 销售数据管理

-- ==================== 缴费管理 (parent_id = 50) ====================
UPDATE sys_menu SET icon = 'Receipt' WHERE id = 2120;     -- 账单管理
UPDATE sys_menu SET icon = 'FilePlus' WHERE id = 2140;    -- 费用录入

-- ==================== 报表中心 (parent_id = 60) ====================
UPDATE sys_menu SET icon = 'Building2' WHERE id = 6010;   -- 资产报表
UPDATE sys_menu SET icon = 'TrendingUp' WHERE id = 6020;  -- 招商报表
UPDATE sys_menu SET icon = 'DollarSign' WHERE id = 6030;  -- 财务报表
UPDATE sys_menu SET icon = 'LayoutDashboard' WHERE id = 61; -- 总经理驾驶舱
UPDATE sys_menu SET icon = 'BarChart' WHERE id = 62;      -- 销售报表
UPDATE sys_menu SET icon = 'LineChart' WHERE id = 63;     -- 流量报表

-- ==================== 资产报表 (parent_id = 6010) ====================
UPDATE sys_menu SET icon = 'List' WHERE id = 6011;          -- 铺位台账
UPDATE sys_menu SET icon = 'TrendingUp' WHERE id = 6012;    -- 出租率分析
UPDATE sys_menu SET icon = 'AlertTriangle' WHERE id = 6013; -- 到期预警

-- ==================== 招商报表 (parent_id = 6020) ====================
UPDATE sys_menu SET icon = 'BarChart' WHERE id = 6021;    -- 招商进度

-- ==================== 财务报表 (parent_id = 6030) ====================
UPDATE sys_menu SET icon = 'BarChart3' WHERE id = 6031;   -- 收入月报
UPDATE sys_menu SET icon = 'AlertCircle' WHERE id = 6032; -- 收缴预警

-- ==================== 商场管理 (parent_id = 70) ====================
UPDATE sys_menu SET icon = 'Eye' WHERE id = 71;           -- 商场概览
UPDATE sys_menu SET icon = 'Layers' WHERE id = 72;        -- 楼层管理
UPDATE sys_menu SET icon = 'ShoppingBag' WHERE id = 73;   -- 商铺管理

-- ==================== 租户管理 (parent_id = 80) ====================
UPDATE sys_menu SET icon = 'FileText' WHERE id = 81;      -- 租户合同
UPDATE sys_menu SET icon = 'CreditCard' WHERE id = 82;    -- 租户缴费

-- ==================== 营销管理 (parent_id = 90) ====================
UPDATE sys_menu SET icon = 'Star' WHERE id = 91;          -- 营销活动
UPDATE sys_menu SET icon = 'Ticket' WHERE id = 92;        -- 优惠券管理

-- ==================== 能源管理 (parent_id = 100) ====================
UPDATE sys_menu SET icon = 'Monitor' WHERE id = 101;      -- 设备管理

-- ==================== 资产管理首页 (parent_id = 1100) ====================
UPDATE sys_menu SET icon = 'Home' WHERE id = 1104;        -- 资产管理首页

-- ==================== 招商管理 (parent_id = 1200) ====================
UPDATE sys_menu SET icon = 'LayoutDashboard' WHERE id = 1210; -- 招商工作台
UPDATE sys_menu SET icon = 'PieChart' WHERE id = 1211;        -- 业态规划
UPDATE sys_menu SET icon = 'Star' WHERE id = 1201;            -- 品牌管理
UPDATE sys_menu SET icon = 'Grid3x3' WHERE id = 2130;         -- 品牌落位
UPDATE sys_menu SET icon = 'MessageSquare' WHERE id = 1213;   -- 招商洽谈
UPDATE sys_menu SET icon = 'Target' WHERE id = 1214;          -- 招商意向
UPDATE sys_menu SET icon = 'MapPin' WHERE id = 122001;        -- 正式落位
UPDATE sys_menu SET icon = 'ScrollText' WHERE id = 1203;      -- 招商政策
UPDATE sys_menu SET icon = 'ShoppingBag' WHERE id = 1202;     -- 商户管理
UPDATE sys_menu SET icon = 'Calendar' WHERE id = 1215;        -- 招商计划
UPDATE sys_menu SET icon = 'ClipboardList' WHERE id = 1216;   -- 招商任务

-- ==================== 工作流程 (parent_id = 2000) ====================
UPDATE sys_menu SET icon = 'List' WHERE id = 2001;        -- 待办任务
UPDATE sys_menu SET icon = 'CheckCircle' WHERE id = 2002; -- 已办任务
UPDATE sys_menu SET icon = 'User' WHERE id = 2003;        -- 我发起的
UPDATE sys_menu SET icon = 'Settings' WHERE id = 2004;    -- 流程定义
