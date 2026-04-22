-- =====================================================
-- 菜单 parent_id 修复脚本（完整版）
-- 数据库: mall_manage_system_test
-- 执行前请备份！
-- =====================================================

-- =====================================================
-- 步骤1: 系统管理子菜单 (parent_id=1)
-- =====================================================
UPDATE sys_menu SET parent_id = 1 WHERE id IN (
    2, 3, 4, 5, 6, 7, 8, 1007  -- 用户管理,角色管理,菜单管理,部门管理,权限分配,权限矩阵,系统日志,组织管理
) AND parent_id = 0;

-- =====================================================
-- 步骤2: 系统管理子菜单的按钮
-- =====================================================
-- 用户管理按钮 (parent_id = 2)
UPDATE sys_menu SET parent_id = 2 WHERE id IN (10001, 10002, 10003, 10004, 910010) AND parent_id = 0;

-- 角色管理按钮 (parent_id = 3)
UPDATE sys_menu SET parent_id = 3 WHERE id IN (910019, 910020, 910021, 910022) AND parent_id = 0;

-- 菜单管理按钮 (parent_id = 4)
UPDATE sys_menu SET parent_id = 4 WHERE id IN (910023, 910024, 910025) AND parent_id = 0;

-- 部门管理按钮 (parent_id = 5)
UPDATE sys_menu SET parent_id = 5 WHERE id IN (910026, 910027, 910028) AND parent_id = 0;

-- 系统日志按钮 (parent_id = 8)
UPDATE sys_menu SET parent_id = 8 WHERE id IN (910015, 910016, 910017, 910018) AND parent_id = 0;

-- 组织管理按钮 (parent_id = 1007)
UPDATE sys_menu SET parent_id = 1007 WHERE id IN (910029, 910030, 910031, 910032) AND parent_id = 0;

-- =====================================================
-- 步骤3: 其他系统管理下的功能菜单 (parent_id=1)
-- =====================================================
UPDATE sys_menu SET parent_id = 1 WHERE id IN (
    910001,  -- 编码规则
    1006,    -- 业态分类
    5100,    -- 支付工具
    6000,    -- 定时任务日志
    2070,    -- 费用项目管理
    2080,    -- 付款方式管理
    2090,    -- 合同分段配置
    1500,    -- 打印模板
    5901,    -- 商户账号管理
    2100,    -- 通知模板
    2110     -- 应收应付计划
) AND parent_id = 0;

-- =====================================================
-- 步骤4: 权限相关按钮 (parent_id=6)
-- =====================================================
UPDATE sys_menu SET parent_id = 6 WHERE id IN (
    910011, 910012, 910013, 910014  -- 权限编辑/授予/撤销/查看
) AND parent_id = 0;

-- =====================================================
-- 步骤5: 其他功能菜单的按钮
-- =====================================================
-- 编码规则按钮 (parent_id = 910001)
UPDATE sys_menu SET parent_id = 910001 WHERE id IN (910002, 910003) AND parent_id = 0;

-- 业态分类按钮 (parent_id = 1006)
UPDATE sys_menu SET parent_id = 1006 WHERE id IN (100601, 100602, 100603, 100604) AND parent_id = 0;

-- 打印模板按钮 (parent_id = 1500)
UPDATE sys_menu SET parent_id = 1500 WHERE id IN (15001, 15002, 15003, 15004) AND parent_id = 0;

-- 定时任务日志按钮 (parent_id = 6000)
UPDATE sys_menu SET parent_id = 6000 WHERE id IN (6001, 6002, 6003, 6004) AND parent_id = 0;

-- 费用项目管理按钮 (parent_id = 2070)
UPDATE sys_menu SET parent_id = 2070 WHERE id IN (2071, 2072, 2073, 2074) AND parent_id = 0;

-- 付款方式管理按钮 (parent_id = 2080)
UPDATE sys_menu SET parent_id = 2080 WHERE id IN (2081, 2082, 2083, 2084) AND parent_id = 0;

-- 合同分段配置按钮 (parent_id = 2090)
UPDATE sys_menu SET parent_id = 2090 WHERE id IN (2091, 2092, 2093, 2094) AND parent_id = 0;

-- 应收应付计划按钮 (parent_id = 2110)
UPDATE sys_menu SET parent_id = 2110 WHERE id IN (2111, 2112, 2113, 2114, 2115) AND parent_id = 0;

-- 支付工具管理按钮 (parent_id = 5100)
UPDATE sys_menu SET parent_id = 5100 WHERE id IN (5101, 5102, 5103, 5104) AND parent_id = 0;

-- 商户账号管理按钮 (parent_id = 5901)
UPDATE sys_menu SET parent_id = 5901 WHERE id IN (5902, 5903, 5904, 5905) AND parent_id = 0;

-- 通知模板按钮 (parent_id = 2100)
UPDATE sys_menu SET parent_id = 2100 WHERE id IN (2101, 2102, 2103, 2104, 2105) AND parent_id = 0;

-- 凭证管理子菜单 (parent_id = 130000)
UPDATE sys_menu SET parent_id = 130000 WHERE id IN (
    130001, 130002, 130003, 130004, 130005
) AND parent_id = 0;

-- 凭证定义子功能按钮 (parent_id = 130001)
UPDATE sys_menu SET parent_id = 130001 WHERE id IN (
    130010, 130011, 130012, 130013
) AND parent_id = 0;

-- 凭证生成子功能按钮 (parent_id = 130002)
UPDATE sys_menu SET parent_id = 130002 WHERE id IN (
    130020, 130021, 130022
) AND parent_id = 0;

-- 结转记录子功能按钮 (parent_id = 130003)
UPDATE sys_menu SET parent_id = 130003 WHERE id IN (
    130030, 130031, 130032
) AND parent_id = 0;

-- 科目对应子功能按钮 (parent_id = 130004)
UPDATE sys_menu SET parent_id = 130004 WHERE id IN (
    130040, 130041, 130042, 130043
) AND parent_id = 0;

-- 工作流程子菜单 (parent_id = 2000)
UPDATE sys_menu SET parent_id = 2000 WHERE id IN (2001, 2002, 2003, 2004) AND parent_id = 0;

-- 待办任务子功能按钮 (parent_id = 2001)
UPDATE sys_menu SET parent_id = 2001 WHERE id IN (2010, 2011, 2012, 2013, 2014) AND parent_id = 0;

-- 我发起的子功能按钮 (parent_id = 2003)
UPDATE sys_menu SET parent_id = 2003 WHERE id IN (2030, 2031, 2032, 2033, 2034, 2035) AND parent_id = 0;

-- 流程定义子功能按钮 (parent_id = 2004)
UPDATE sys_menu SET parent_id = 2004 WHERE id IN (2040, 2041, 2042, 2043, 2044) AND parent_id = 0;
