# 资产铺位拆分合并 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在资产总览工作台中实现铺位/公共空间/仓库的拆分与合并功能，支持画布可视化操作、列表操作、单据审批和定时生效。

**Architecture:** 独立单据模型——拆分单和合并单各自独立实体表，通过 asset_lineage 表记录溯源链。前端在资产总览页面集成 Tab 切换（可视化/资产列表/拆分合并单），画布新增右键菜单触发拆分合并。后端复用现有工作流引擎和通知系统。

**Tech Stack:** Spring Boot + MyBatis-Plus (Java 8) / Vue 3 + Element Plus + Fabric.js v7

**Design Spec:** `docs/资产拆分合并/DESIGN_资产拆分合并.md`

**IMPORTANT:** Backend uses Java 8. Do NOT use `List.of()`, `Map.of()`, `var`, text blocks, records, or any Java 9+ features. Use `Arrays.asList()`, `Collections.singletonList()`, `new HashMap<>()`, traditional for loops and switch-case.

---

## File Structure

### Backend — New Files

| File | Responsibility |
|------|---------------|
| `backend/sql/61_asset_split_merge_tables.sql` | DDL: 5 new tables + status extension + menu permissions |
| `entity/AssetSplitOrder.java` | 拆分单实体 |
| `entity/AssetSplitOrderItem.java` | 拆分明细实体 |
| `entity/AssetMergeOrder.java` | 合并单实体 |
| `entity/AssetMergeOrderItem.java` | 合并明细实体 |
| `entity/AssetLineage.java` | 资产溯源实体 |
| `mapper/AssetSplitOrderMapper.java` | 拆分单 Mapper 接口 |
| `mapper/AssetSplitOrderItemMapper.java` | 拆分明细 Mapper 接口 |
| `mapper/AssetMergeOrderMapper.java` | 合并单 Mapper 接口 |
| `mapper/AssetMergeOrderItemMapper.java` | 合并明细 Mapper 接口 |
| `mapper/AssetLineageMapper.java` | 溯源 Mapper 接口 |
| `resources/mapper/AssetSplitOrderMapper.xml` | 拆分单 SQL |
| `resources/mapper/AssetMergeOrderMapper.xml` | 合并单 SQL |
| `resources/mapper/AssetLineageMapper.xml` | 溯源 SQL |
| `dto/AssetSplitOrderDTO.java` | 拆分单创建/更新 DTO |
| `dto/AssetMergeOrderDTO.java` | 合并单创建/更新 DTO |
| `dto/AssetLineageVO.java` | 溯源树 VO |
| `service/IAssetSplitOrderService.java` | 拆分单 Service 接口 |
| `service/impl/AssetSplitOrderServiceImpl.java` | 拆分单 Service 实现 |
| `service/IAssetMergeOrderService.java` | 合并单 Service 接口 |
| `service/impl/AssetMergeOrderServiceImpl.java` | 合并单 Service 实现 |
| `service/impl/AssetChangeExecutor.java` | 拆分/合并生效执行器（事务） |
| `service/IAssetLineageService.java` | 溯源 Service 接口 |
| `service/impl/AssetLineageServiceImpl.java` | 溯源 Service 实现 |
| `controller/AssetSplitOrderController.java` | 拆分单 REST API |
| `controller/AssetMergeOrderController.java` | 合并单 REST API |
| `controller/AssetLineageController.java` | 溯源 REST API |
| `workflow/handler/AssetSplitWorkflowCallback.java` | 拆分单工作流回调 |
| `workflow/handler/AssetMergeWorkflowCallback.java` | 合并单工作流回调 |

### Backend — Modified Files

| File | Change |
|------|--------|
| `scheduler/DashboardScheduler.java` | 新增拆分合并定时生效任务 |
| `config/SecurityConfig.java` | 放行新 API 路径（如果需要） |

### Frontend — New Files

| File | Responsibility |
|------|---------------|
| `api/asset/splitOrder.js` | 拆分单 API |
| `api/asset/mergeOrder.js` | 合并单 API |
| `api/asset/lineage.js` | 溯源 API |
| `views/asset/components/ContextMenu.vue` | 画布右键菜单 |
| `views/asset/components/SplitFormDialog.vue` | 拆分单表单弹窗 |
| `views/asset/components/MergeFormDialog.vue` | 合并单表单弹窗 |
| `views/asset/components/SplitMergeOrderList.vue` | 拆分合并单 Tab 列表 |
| `views/asset/components/SplitMergeOrderDetail.vue` | 单据详情弹窗 |
| `views/asset/components/AssetLineageTree.vue` | 溯源树组件 |

### Frontend — Modified Files

| File | Change |
|------|--------|
| `views/asset/components/AssetVisual.vue` | 右键菜单集成、画线拆分模式、多选合并预览 |
| `views/asset/components/AssetVisualPanel.vue` | Tab 切换（可视化/列表/单据） |
| `locales/zh-CN/asset.js` | 新增 i18n 键 |
| `locales/en-US/asset.js` | 新增 i18n 键 |
| `config/assetTypes.js` | 新增 SPLIT/MERGED 状态颜色 |

---

## Task 1: 数据库表和SQL

**Files:**
- Create: `backend/sql/61_asset_split_merge_tables.sql`

- [ ] **Step 1: 创建SQL迁移文件**

```sql
USE mall_manage_system;

-- ============================================================
-- 1. 拆分单主表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_split_order` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_no` varchar(30) NOT NULL COMMENT '单据编号 CF-yyyyMMdd-XXX',
    `source_asset_type` varchar(20) NOT NULL COMMENT '资产类型 SHOP/SHARED_SPACE/WAREHOUSE',
    `source_asset_id` bigint NOT NULL COMMENT '被拆分的原资产ID',
    `source_snapshot` text COMMENT '原资产快照JSON',
    `split_count` int NOT NULL DEFAULT 2 COMMENT '拆分数量',
    `split_method` varchar(20) NOT NULL DEFAULT 'FORM' COMMENT '拆分方式 VISUAL/FORM',
    `effective_date` date NOT NULL COMMENT '生效日期',
    `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PENDING/APPROVED/EFFECTIVE/CANCELLED',
    `reason` varchar(500) DEFAULT NULL COMMENT '拆分原因',
    `building_id` bigint NOT NULL COMMENT '建筑ID',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `approved_by` varchar(64) DEFAULT NULL COMMENT '审核人',
    `approved_time` datetime DEFAULT NULL COMMENT '审核时间',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `primary_dept_id` bigint DEFAULT NULL COMMENT '组织ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_source_asset` (`source_asset_type`, `source_asset_id`),
    KEY `idx_status` (`status`),
    KEY `idx_floor` (`floor_id`),
    KEY `idx_effective_date` (`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产拆分单';

-- ============================================================
-- 2. 拆分明细表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_split_order_item` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_id` bigint NOT NULL COMMENT '拆分单ID',
    `new_code` varchar(30) NOT NULL COMMENT '新资产编码',
    `new_name` varchar(100) DEFAULT NULL COMMENT '新资产名称',
    `new_area` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '新面积',
    `new_rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '新可租面积',
    `new_position` text COMMENT '新画布位置JSON',
    `created_asset_id` bigint DEFAULT NULL COMMENT '生效后创建的实际资产ID',
    `sort_order` int DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产拆分明细';

-- ============================================================
-- 3. 合并单主表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_merge_order` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_no` varchar(30) NOT NULL COMMENT '单据编号 HB-yyyyMMdd-XXX',
    `source_asset_type` varchar(20) NOT NULL COMMENT '资产类型 SHOP/SHARED_SPACE/WAREHOUSE',
    `source_count` int NOT NULL DEFAULT 2 COMMENT '合并数量',
    `is_adjacent` tinyint NOT NULL DEFAULT 1 COMMENT '是否相邻 1是/0否',
    `target_code` varchar(30) NOT NULL COMMENT '合并后新编码',
    `target_name` varchar(100) DEFAULT NULL COMMENT '合并后新名称',
    `target_area` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '合并后总面积',
    `target_position` text COMMENT '合并后位置JSON',
    `created_asset_id` bigint DEFAULT NULL COMMENT '生效后创建的实际资产ID',
    `effective_date` date NOT NULL COMMENT '生效日期',
    `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PENDING/APPROVED/EFFECTIVE/CANCELLED',
    `reason` varchar(500) DEFAULT NULL COMMENT '合并原因',
    `building_id` bigint NOT NULL COMMENT '建筑ID',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `approved_by` varchar(64) DEFAULT NULL COMMENT '审核人',
    `approved_time` datetime DEFAULT NULL COMMENT '审核时间',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `primary_dept_id` bigint DEFAULT NULL COMMENT '组织ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_status` (`status`),
    KEY `idx_floor` (`floor_id`),
    KEY `idx_effective_date` (`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产合并单';

-- ============================================================
-- 4. 合并明细表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_merge_order_item` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_id` bigint NOT NULL COMMENT '合并单ID',
    `source_asset_id` bigint NOT NULL COMMENT '被合并的资产ID',
    `source_snapshot` text COMMENT '源资产快照JSON',
    `sort_order` int DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_source_asset` (`source_asset_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产合并明细';

-- ============================================================
-- 5. 资产溯源表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_lineage` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `asset_type` varchar(20) NOT NULL COMMENT '资产类型',
    `parent_asset_id` bigint NOT NULL COMMENT '父资产ID',
    `child_asset_id` bigint NOT NULL COMMENT '子资产ID',
    `change_type` varchar(10) NOT NULL COMMENT 'SPLIT/MERGE',
    `order_id` bigint NOT NULL COMMENT '关联单据ID',
    `effective_date` date NOT NULL COMMENT '生效日期',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_parent` (`asset_type`, `parent_asset_id`),
    KEY `idx_child` (`asset_type`, `child_asset_id`),
    KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产溯源';

-- ============================================================
-- 6. 菜单权限（按钮级）
-- ============================================================
SET @asset_parent_id = (SELECT id FROM sys_menu WHERE path = 'asset' AND menu_type = 'M' LIMIT 1);

-- 拆分权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(1460, '资产拆分新增', @asset_parent_id, 20, '', NULL, 'F', 1, 1, 'asset:split:add', '#', 'admin', NOW()),
(1461, '资产拆分编辑', @asset_parent_id, 21, '', NULL, 'F', 1, 1, 'asset:split:edit', '#', 'admin', NOW()),
(1462, '资产拆分删除', @asset_parent_id, 22, '', NULL, 'F', 1, 1, 'asset:split:delete', '#', 'admin', NOW()),
(1463, '资产拆分审核', @asset_parent_id, 23, '', NULL, 'F', 1, 1, 'asset:split:approve', '#', 'admin', NOW()),
(1464, '资产合并新增', @asset_parent_id, 24, '', NULL, 'F', 1, 1, 'asset:merge:add', '#', 'admin', NOW()),
(1465, '资产合并编辑', @asset_parent_id, 25, '', NULL, 'F', 1, 1, 'asset:merge:edit', '#', 'admin', NOW()),
(1466, '资产合并删除', @asset_parent_id, 26, '', NULL, 'F', 1, 1, 'asset:merge:delete', '#', 'admin', NOW()),
(1467, '资产合并审核', @asset_parent_id, 27, '', NULL, 'F', 1, 1, 'asset:merge:approve', '#', 'admin', NOW()),
(1468, '资产溯源查看', @asset_parent_id, 28, '', NULL, 'F', 1, 1, 'asset:lineage:view', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
    menu_name = VALUES(menu_name),
    perms = VALUES(perms),
    visible = 1,
    status = 1,
    update_time = NOW();

-- ============================================================
-- 7. 通知模板
-- ============================================================
INSERT INTO sys_notification_template
    (template_key, type, title_pattern, content_pattern, link_pattern,
     recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
('ASSET_SPLIT_SUBMITTED', 'APPROVAL', '资产拆分单待审核 - {bizNo}', '拆分单 {bizNo} 已提交，请审核', '/asset/overview', 'admin,operation_manager', 0, 'ASSET', 'IN_APP', 1),
('ASSET_SPLIT_APPROVED', 'BUSINESS', '资产拆分单已通过 - {bizNo}', '拆分单 {bizNo} 审核通过，等待生效', '/asset/overview', 'operation_manager', 1, 'ASSET', 'IN_APP', 1),
('ASSET_SPLIT_REJECTED', 'APPROVAL', '资产拆分单已驳回 - {bizNo}', '拆分单 {bizNo} 已被驳回，请修改后重新提交', '/asset/overview', '', 1, 'ASSET', 'IN_APP', 1),
('ASSET_SPLIT_EFFECTIVE', 'SYSTEM', '资产拆分单已生效 - {bizNo}', '拆分单 {bizNo} 已自动生效执行', '/asset/overview', 'operation_manager', 1, 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_SUBMITTED', 'APPROVAL', '资产合并单待审核 - {bizNo}', '合并单 {bizNo} 已提交，请审核', '/asset/overview', 'admin,operation_manager', 0, 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_APPROVED', 'BUSINESS', '资产合并单已通过 - {bizNo}', '合并单 {bizNo} 审核通过，等待生效', '/asset/overview', 'operation_manager', 1, 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_REJECTED', 'APPROVAL', '资产合并单已驳回 - {bizNo}', '合并单 {bizNo} 已被驳回，请修改后重新提交', '/asset/overview', '', 1, 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_EFFECTIVE', 'SYSTEM', '资产合并单已生效 - {bizNo}', '合并单 {bizNo} 已自动生效执行', '/asset/overview', 'operation_manager', 1, 'ASSET', 'IN_APP', 1)
ON DUPLICATE KEY UPDATE
    title_pattern = VALUES(title_pattern),
    content_pattern = VALUES(content_pattern),
    status = 1;

-- ============================================================
-- 8. 给 admin 角色授权新增菜单
-- ============================================================
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r, sys_menu m
WHERE r.role_key = 'admin'
AND m.id IN (1460, 1461, 1462, 1463, 1464, 1465, 1466, 1467, 1468);
```

- [ ] **Step 2: 执行SQL**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mall_manage_system' AND table_name='asset_split_order'"
```
Expected: 0 (table doesn't exist yet)

Then execute the SQL file against the database.

- [ ] **Step 3: 验证表创建**

Run:
```bash
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE asset_split_order"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE asset_merge_order"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="DESCRIBE asset_lineage"
python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) FROM sys_notification_template WHERE template_key LIKE 'ASSET_SPLIT%' OR template_key LIKE 'ASSET_MERGE%'"
```
Expected: Tables exist, 8 notification templates inserted.

- [ ] **Step 4: Commit**

```bash
git add backend/sql/61_asset_split_merge_tables.sql
git commit -m "feat(asset): add split/merge database tables, permissions, and notification templates"
```

---

## Task 2: 后端实体类（Entity）

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/entity/AssetSplitOrder.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/AssetSplitOrderItem.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/AssetMergeOrder.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/AssetMergeOrderItem.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/AssetLineage.java`

- [ ] **Step 1: 创建 AssetSplitOrder 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_split_order")
public class AssetSplitOrder implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_no")
    private String orderNo;

    @TableField("source_asset_type")
    private String sourceAssetType;

    @TableField("source_asset_id")
    private Long sourceAssetId;

    @TableField("source_snapshot")
    private String sourceSnapshot;

    @TableField("split_count")
    private Integer splitCount;

    @TableField("split_method")
    private String splitMethod;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField("status")
    private String status;

    @TableField("reason")
    private String reason;

    @TableField("building_id")
    private Long buildingId;

    @TableField("floor_id")
    private Long floorId;

    @TableField("approved_by")
    private String approvedBy;

    @TableField("approved_time")
    private LocalDateTime approvedTime;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField("primary_dept_id")
    private Long orgId;

    /** 关联明细行（非数据库字段） */
    @TableField(exist = false)
    private java.util.List<AssetSplitOrderItem> items;
}
```

- [ ] **Step 2: 创建 AssetSplitOrderItem 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_split_order_item")
public class AssetSplitOrderItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_id")
    private Long orderId;

    @TableField("new_code")
    private String newCode;

    @TableField("new_name")
    private String newName;

    @TableField("new_area")
    private BigDecimal newArea;

    @TableField("new_rentable_area")
    private BigDecimal newRentableArea;

    @TableField("new_position")
    private String newPosition;

    @TableField("created_asset_id")
    private Long createdAssetId;

    @TableField("sort_order")
    private Integer sortOrder;
}
```

- [ ] **Step 3: 创建 AssetMergeOrder 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_merge_order")
public class AssetMergeOrder implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_no")
    private String orderNo;

    @TableField("source_asset_type")
    private String sourceAssetType;

    @TableField("source_count")
    private Integer sourceCount;

    @TableField("is_adjacent")
    private Integer isAdjacent;

    @TableField("target_code")
    private String targetCode;

    @TableField("target_name")
    private String targetName;

    @TableField("target_area")
    private BigDecimal targetArea;

    @TableField("target_position")
    private String targetPosition;

    @TableField("created_asset_id")
    private Long createdAssetId;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField("status")
    private String status;

    @TableField("reason")
    private String reason;

    @TableField("building_id")
    private Long buildingId;

    @TableField("floor_id")
    private Long floorId;

    @TableField("approved_by")
    private String approvedBy;

    @TableField("approved_time")
    private LocalDateTime approvedTime;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableField("primary_dept_id")
    private Long orgId;

    /** 关联明细行（非数据库字段） */
    @TableField(exist = false)
    private java.util.List<AssetMergeOrderItem> items;
}
```

- [ ] **Step 4: 创建 AssetMergeOrderItem 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_merge_order_item")
public class AssetMergeOrderItem implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("order_id")
    private Long orderId;

    @TableField("source_asset_id")
    private Long sourceAssetId;

    @TableField("source_snapshot")
    private String sourceSnapshot;

    @TableField("sort_order")
    private Integer sortOrder;
}
```

- [ ] **Step 5: 创建 AssetLineage 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_lineage")
public class AssetLineage implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("asset_type")
    private String assetType;

    @TableField("parent_asset_id")
    private Long parentAssetId;

    @TableField("child_asset_id")
    private Long childAssetId;

    @TableField("change_type")
    private String changeType;

    @TableField("order_id")
    private Long orderId;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
```

- [ ] **Step 6: 编译验证**

Run:
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd D:/Rebuild4PR/backend && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 7: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/AssetSplitOrder.java backend/src/main/java/com/mallmanagesystem/entity/AssetSplitOrderItem.java backend/src/main/java/com/mallmanagesystem/entity/AssetMergeOrder.java backend/src/main/java/com/mallmanagesystem/entity/AssetMergeOrderItem.java backend/src/main/java/com/mallmanagesystem/entity/AssetLineage.java
git commit -m "feat(asset): add split/merge entity classes"
```

---

## Task 3: Mapper 接口和 XML

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/AssetSplitOrderMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/AssetSplitOrderItemMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/AssetMergeOrderMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/AssetMergeOrderItemMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/AssetLineageMapper.java`
- Create: `backend/src/main/resources/mapper/AssetSplitOrderMapper.xml`
- Create: `backend/src/main/resources/mapper/AssetMergeOrderMapper.xml`
- Create: `backend/src/main/resources/mapper/AssetLineageMapper.xml`

- [ ] **Step 1: 创建 AssetSplitOrderMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetSplitOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AssetSplitOrderMapper extends BaseMapper<AssetSplitOrder> {

    /** 查询待生效的拆分单（APPROVED + effective_date <= today） */
    List<AssetSplitOrder> selectEffectiveOrders(@Param("today") LocalDate today);

    /** 查询指定资产的未完成拆分单数量（DRAFT/PENDING/APPROVED） */
    int countPendingByAsset(@Param("assetType") String assetType, @Param("assetId") Long assetId);

    /** 生成单据编号：查询当天已有的最大序号 */
    Integer selectMaxSeqByDate(@Param("prefix") String prefix);
}
```

- [ ] **Step 2: 创建 AssetSplitOrderItemMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetSplitOrderItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AssetSplitOrderItemMapper extends BaseMapper<AssetSplitOrderItem> {
}
```

- [ ] **Step 3: 创建 AssetMergeOrderMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetMergeOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface AssetMergeOrderMapper extends BaseMapper<AssetMergeOrder> {

    List<AssetMergeOrder> selectEffectiveOrders(@Param("today") LocalDate today);

    Integer selectMaxSeqByDate(@Param("prefix") String prefix);
}
```

- [ ] **Step 4: 创建 AssetMergeOrderItemMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetMergeOrderItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssetMergeOrderItemMapper extends BaseMapper<AssetMergeOrderItem> {

    /** 检查指定资产是否已在某个未完成的合并单中 */
    int countPendingByAssetId(@Param("assetId") Long assetId);
}
```

- [ ] **Step 5: 创建 AssetLineageMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetLineage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AssetLineageMapper extends BaseMapper<AssetLineage> {

    /** 向上追溯：查询指定资产的所有父级 */
    List<AssetLineage> selectParents(@Param("assetType") String assetType, @Param("childAssetId") Long childAssetId);

    /** 向下追溯：查询指定资产的所有子级 */
    List<AssetLineage> selectChildren(@Param("assetType") String assetType, @Param("parentAssetId") Long parentAssetId);
}
```

- [ ] **Step 6: 创建 AssetSplitOrderMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.AssetSplitOrderMapper">

    <select id="selectEffectiveOrders" resultType="com.mallmanagesystem.entity.AssetSplitOrder">
        SELECT * FROM asset_split_order
        WHERE status = 'APPROVED' AND effective_date &lt;= #{today}
        ORDER BY effective_date ASC, create_time ASC
    </select>

    <select id="countPendingByAsset" resultType="int">
        SELECT COUNT(*) FROM asset_split_order
        WHERE source_asset_type = #{assetType}
          AND source_asset_id = #{assetId}
          AND status IN ('DRAFT', 'PENDING', 'APPROVED')
    </select>

    <select id="selectMaxSeqByDate" resultType="java.lang.Integer">
        SELECT MAX(CAST(SUBSTRING(order_no, LENGTH(#{prefix}) + 1) AS UNSIGNED))
        FROM asset_split_order
        WHERE order_no LIKE CONCAT(#{prefix}, '%')
    </select>

</mapper>
```

- [ ] **Step 7: 创建 AssetMergeOrderMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.AssetMergeOrderMapper">

    <select id="selectEffectiveOrders" resultType="com.mallmanagesystem.entity.AssetMergeOrder">
        SELECT * FROM asset_merge_order
        WHERE status = 'APPROVED' AND effective_date &lt;= #{today}
        ORDER BY effective_date ASC, create_time ASC
    </select>

    <select id="selectMaxSeqByDate" resultType="java.lang.Integer">
        SELECT MAX(CAST(SUBSTRING(order_no, LENGTH(#{prefix}) + 1) AS UNSIGNED))
        FROM asset_merge_order
        WHERE order_no LIKE CONCAT(#{prefix}, '%')
    </select>

</mapper>
```

- [ ] **Step 8: 创建 AssetLineageMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.AssetLineageMapper">

    <select id="selectParents" resultType="com.mallmanagesystem.entity.AssetLineage">
        SELECT * FROM asset_lineage
        WHERE asset_type = #{assetType} AND child_asset_id = #{childAssetId}
        ORDER BY effective_date DESC
    </select>

    <select id="selectChildren" resultType="com.mallmanagesystem.entity.AssetLineage">
        SELECT * FROM asset_lineage
        WHERE asset_type = #{assetType} AND parent_asset_id = #{parentAssetId}
        ORDER BY effective_date DESC
    </select>

</mapper>
```

- [ ] **Step 9: 创建 AssetMergeOrderItemMapper.xml（内嵌SQL）**

AssetMergeOrderItemMapper 的 `countPendingByAssetId` 需要 XML：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.AssetMergeOrderItemMapper">

    <select id="countPendingByAssetId" resultType="int">
        SELECT COUNT(*) FROM asset_merge_order_item mi
        INNER JOIN asset_merge_order mo ON mi.order_id = mo.id
        WHERE mi.source_asset_id = #{assetId}
          AND mo.status IN ('DRAFT', 'PENDING', 'APPROVED')
    </select>

</mapper>
```

- [ ] **Step 10: 编译验证**

Run:
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd D:/Rebuild4PR/backend && mvn compile -q
```
Expected: BUILD SUCCESS

- [ ] **Step 11: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/mapper/Asset*OrderMapper.java backend/src/main/java/com/mallmanagesystem/mapper/Asset*OrderItemMapper.java backend/src/main/java/com/mallmanagesystem/mapper/AssetLineageMapper.java backend/src/main/resources/mapper/AssetSplitOrderMapper.xml backend/src/main/resources/mapper/AssetMergeOrderMapper.xml backend/src/main/resources/mapper/AssetLineageMapper.xml backend/src/main/resources/mapper/AssetMergeOrderItemMapper.xml
git commit -m "feat(asset): add split/merge mapper interfaces and XML"
```

---

## Task 4: DTO 和 VO 类

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/AssetSplitOrderDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/dto/AssetMergeOrderDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/dto/AssetLineageVO.java`

- [ ] **Step 1: 创建 AssetSplitOrderDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class AssetSplitOrderDTO {

    /** 编辑时传入 */
    private Long id;

    @NotBlank(message = "资产类型不能为空")
    private String sourceAssetType;

    @NotNull(message = "原资产ID不能为空")
    private Long sourceAssetId;

    @NotNull(message = "生效日期不能为空")
    private LocalDate effectiveDate;

    private String splitMethod;

    private String reason;

    @NotNull(message = "建筑ID不能为空")
    private Long buildingId;

    @NotNull(message = "楼层ID不能为空")
    private Long floorId;

    @NotNull(message = "拆分明细不能为空")
    @Size(min = 2, message = "至少拆分为2个资产")
    private List<SplitItem> items;

    @Data
    public static class SplitItem {
        @NotBlank(message = "新编码不能为空")
        private String newCode;
        private String newName;
        @NotNull(message = "新面积不能为空")
        private BigDecimal newArea;
        private BigDecimal newRentableArea;
        private String newPosition;
        private Integer sortOrder;
    }
}
```

- [ ] **Step 2: 创建 AssetMergeOrderDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class AssetMergeOrderDTO {

    private Long id;

    @NotBlank(message = "资产类型不能为空")
    private String sourceAssetType;

    @NotNull(message = "源资产ID列表不能为空")
    @Size(min = 2, message = "至少选择2个资产合并")
    private List<Long> sourceAssetIds;

    private Integer isAdjacent;

    @NotBlank(message = "新编码不能为空")
    private String targetCode;

    private String targetName;

    @NotNull(message = "合并后面积不能为空")
    private BigDecimal targetArea;

    private String targetPosition;

    @NotNull(message = "生效日期不能为空")
    private LocalDate effectiveDate;

    private String reason;

    @NotNull(message = "建筑ID不能为空")
    private Long buildingId;

    @NotNull(message = "楼层ID不能为空")
    private Long floorId;
}
```

- [ ] **Step 3: 创建 AssetLineageVO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class AssetLineageVO {

    private Long assetId;
    private String assetType;
    private String assetCode;
    private String assetName;
    private String status;
    private String changeType;
    private LocalDate effectiveDate;
    private Long orderId;
    private String orderNo;

    /** 父级资产（从哪来的） */
    private List<AssetLineageVO> parents = new ArrayList<>();

    /** 子级资产（拆分/合并去了哪） */
    private List<AssetLineageVO> children = new ArrayList<>();
}
```

- [ ] **Step 4: 编译验证并提交**

Run:
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd D:/Rebuild4PR/backend && mvn compile -q
```

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/AssetSplitOrderDTO.java backend/src/main/java/com/mallmanagesystem/dto/AssetMergeOrderDTO.java backend/src/main/java/com/mallmanagesystem/dto/AssetLineageVO.java
git commit -m "feat(asset): add split/merge DTOs and lineage VO"
```

---

## Task 5: 拆分单 Service

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IAssetSplitOrderService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetSplitOrderServiceImpl.java`

- [ ] **Step 1: 创建 IAssetSplitOrderService 接口**

```java
package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.AssetSplitOrderDTO;
import com.mallmanagesystem.entity.AssetSplitOrder;

public interface IAssetSplitOrderService extends IService<AssetSplitOrder> {

    /** 创建拆分单（草稿） */
    AssetSplitOrder createOrder(AssetSplitOrderDTO dto);

    /** 修改拆分单（仅DRAFT） */
    AssetSplitOrder updateOrder(AssetSplitOrderDTO dto);

    /** 提交审核 DRAFT→PENDING */
    void submitOrder(Long id);

    /** 审核通过 PENDING→APPROVED（简单模式） */
    void approveOrder(Long id, String comment);

    /** 审核驳回 PENDING→DRAFT */
    void rejectOrder(Long id, String comment);

    /** 取消 */
    void cancelOrder(Long id);

    /** 删除（仅DRAFT） */
    void deleteOrder(Long id);

    /** 分页查询 */
    PageResult<AssetSplitOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize);

    /** 详情（含明细行） */
    AssetSplitOrder getDetail(Long id);
}
```

- [ ] **Step 2: 创建 AssetSplitOrderServiceImpl**

此类较长，核心要点：
- 生成编号 `CF-yyyyMMdd-XXX`
- 创建时校验：资产存在性、冲突检查、面积校验、编码唯一性
- 提交时校验状态为 DRAFT
- 审核通过时检查 effectiveDate <= today 则直接调用执行器同步执行
- 保存时同步保存明细行
- 使用 `@Transactional(rollbackFor = Exception.class)` 保护写操作
- 使用 `NotificationHelper.notify()` 发送通知

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.dto.AssetSplitOrderDTO;
import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.entity.AssetSplitOrderItem;
import com.mallmanagesystem.mapper.AssetMergeOrderItemMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderItemMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IAssetSplitOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetSplitOrderServiceImpl extends ServiceImpl<AssetSplitOrderMapper, AssetSplitOrder>
        implements IAssetSplitOrderService {

    private final AssetSplitOrderMapper splitOrderMapper;
    private final AssetSplitOrderItemMapper splitOrderItemMapper;
    private final AssetMergeOrderItemMapper mergeOrderItemMapper;
    private final NotificationHelper notificationHelper;
    private final AssetChangeExecutor assetChangeExecutor;

    private static final Set<String> SPLITTABLE_TYPES = new HashSet<>(Arrays.asList("SHOP", "SHARED_SPACE", "WAREHOUSE"));
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetSplitOrder createOrder(AssetSplitOrderDTO dto) {
        // 1. 校验资产类型
        if (!SPLITTABLE_TYPES.contains(dto.getSourceAssetType())) {
            throw new BusinessException("该资产类型不支持拆分");
        }

        // 2. 冲突检查：同一资产不能有未完成的拆分单
        int pendingSplit = splitOrderMapper.countPendingByAsset(dto.getSourceAssetType(), dto.getSourceAssetId());
        if (pendingSplit > 0) {
            throw new BusinessException("该资产已有未完成的拆分单");
        }

        // 3. 冲突检查：不能在合并单中
        int pendingMerge = mergeOrderItemMapper.countPendingByAssetId(dto.getSourceAssetId());
        if (pendingMerge > 0) {
            throw new BusinessException("该资产已在未完成的合并单中");
        }

        // 4. 编码唯一性校验（新子资产编码不能重复）
        // 此处由调用方根据 sourceAssetType 检查各资产表的 code 唯一性
        // 详见 validateNewCodes() 方法

        // 5. 生成单据编号
        String orderNo = generateOrderNo();

        // 6. 创建主表
        AssetSplitOrder order = new AssetSplitOrder();
        order.setOrderNo(orderNo);
        order.setSourceAssetType(dto.getSourceAssetType());
        order.setSourceAssetId(dto.getSourceAssetId());
        order.setSplitCount(dto.getItems().size());
        order.setSplitMethod(dto.getSplitMethod() != null ? dto.getSplitMethod() : "FORM");
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setStatus("DRAFT");
        order.setReason(dto.getReason());
        order.setBuildingId(dto.getBuildingId());
        order.setFloorId(dto.getFloorId());
        // sourceSnapshot 由服务层从数据库查询原资产信息后序列化填入
        this.save(order);

        // 7. 创建明细行
        saveItems(order.getId(), dto.getItems());

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetSplitOrder updateOrder(AssetSplitOrderDTO dto) {
        AssetSplitOrder order = this.getById(dto.getId());
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态的拆分单可以修改");
        }

        order.setSplitCount(dto.getItems().size());
        order.setSplitMethod(dto.getSplitMethod());
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setReason(dto.getReason());
        this.updateById(order);

        // 删除旧明细，重新插入
        LambdaQueryWrapper<AssetSplitOrderItem> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(AssetSplitOrderItem::getOrderId, order.getId());
        splitOrderItemMapper.delete(deleteWrapper);
        saveItems(order.getId(), dto.getItems());

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitOrder(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态可以提交审核");
        }
        order.setStatus("PENDING");
        this.updateById(order);

        // TODO: 如果配置了工作流，此处创建工作流实例
        // 暂时走简单两级模式

        notificationHelper.notify("ASSET_SPLIT_SUBMITTED", order.getId(), order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveOrder(Long id, String comment) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new BusinessException("只有待审核状态可以审核");
        }
        order.setStatus("APPROVED");
        order.setApprovedBy(getCurrentUsername());
        order.setApprovedTime(LocalDateTime.now());
        this.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        // 如果生效日期 <= 今天，立即执行
        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            log.info("拆分单 {} 生效日期已到，立即执行", order.getOrderNo());
            assetChangeExecutor.executeSplitOrder(order.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long id, String comment) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"PENDING".equals(order.getStatus())) {
            throw new BusinessException("只有待审核状态可以驳回");
        }
        order.setStatus("DRAFT");
        this.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if ("EFFECTIVE".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            throw new BusinessException("已生效或已取消的单据不可取消");
        }
        order.setStatus("CANCELLED");
        this.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            throw new BusinessException("拆分单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态可以删除");
        }
        // 删除明细
        LambdaQueryWrapper<AssetSplitOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetSplitOrderItem::getOrderId, id);
        splitOrderItemMapper.delete(wrapper);
        // 删除主表
        this.removeById(id);
    }

    @Override
    public PageResult<AssetSplitOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize) {
        LambdaQueryWrapper<AssetSplitOrder> wrapper = new LambdaQueryWrapper<>();
        if (floorId != null) {
            wrapper.eq(AssetSplitOrder::getFloorId, floorId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(AssetSplitOrder::getStatus, status);
        }
        wrapper.orderByDesc(AssetSplitOrder::getCreateTime);
        IPage<AssetSplitOrder> page = this.page(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page);
    }

    @Override
    public AssetSplitOrder getDetail(Long id) {
        AssetSplitOrder order = this.getById(id);
        if (order == null) {
            return null;
        }
        LambdaQueryWrapper<AssetSplitOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetSplitOrderItem::getOrderId, id);
        wrapper.orderByAsc(AssetSplitOrderItem::getSortOrder);
        order.setItems(splitOrderItemMapper.selectList(wrapper));
        return order;
    }

    // -------- 私有方法 --------

    private String generateOrderNo() {
        String prefix = "CF-" + LocalDate.now().format(DATE_FMT) + "-";
        Integer maxSeq = splitOrderMapper.selectMaxSeqByDate(prefix);
        int nextSeq = (maxSeq == null ? 0 : maxSeq) + 1;
        return prefix + String.format("%03d", nextSeq);
    }

    private void saveItems(Long orderId, List<AssetSplitOrderDTO.SplitItem> dtoItems) {
        int sortOrder = 0;
        for (AssetSplitOrderDTO.SplitItem item : dtoItems) {
            AssetSplitOrderItem entity = new AssetSplitOrderItem();
            entity.setOrderId(orderId);
            entity.setNewCode(item.getNewCode());
            entity.setNewName(item.getNewName());
            entity.setNewArea(item.getNewArea());
            entity.setNewRentableArea(item.getNewRentableArea());
            entity.setNewPosition(item.getNewPosition());
            entity.setSortOrder(sortOrder++);
            splitOrderItemMapper.insert(entity);
        }
    }

    private String getCurrentUsername() {
        try {
            org.springframework.security.core.Authentication auth =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            return auth != null ? auth.getName() : "system";
        } catch (Exception e) {
            return "system";
        }
    }
}
```

- [ ] **Step 3: 编译验证**

注意：此步骤依赖 Task 6 的 `AssetChangeExecutor`。如果尚未创建，可以先创建一个空壳接口让编译通过，或者在 Task 6 完成后一起编译。

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IAssetSplitOrderService.java backend/src/main/java/com/mallmanagesystem/service/impl/AssetSplitOrderServiceImpl.java
git commit -m "feat(asset): implement split order service with CRUD and approval"
```

---

## Task 6: 合并单 Service + 变更执行器

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IAssetMergeOrderService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetMergeOrderServiceImpl.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetChangeExecutor.java`

- [ ] **Step 1: 创建 IAssetMergeOrderService 接口**

结构与 IAssetSplitOrderService 对称：

```java
package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.AssetMergeOrderDTO;
import com.mallmanagesystem.entity.AssetMergeOrder;

public interface IAssetMergeOrderService extends IService<AssetMergeOrder> {
    AssetMergeOrder createOrder(AssetMergeOrderDTO dto);
    AssetMergeOrder updateOrder(AssetMergeOrderDTO dto);
    void submitOrder(Long id);
    void approveOrder(Long id, String comment);
    void rejectOrder(Long id, String comment);
    void cancelOrder(Long id);
    void deleteOrder(Long id);
    PageResult<AssetMergeOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize);
    AssetMergeOrder getDetail(Long id);
}
```

- [ ] **Step 2: 创建 AssetMergeOrderServiceImpl**

结构与 AssetSplitOrderServiceImpl 对称，核心差异：
- 编号前缀 `HB-`
- 冲突检查：所有源资产都不能在其他未完成单据中
- 明细行每个源资产一行，保存 source_snapshot
- 校验所有源资产类型一致

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.dto.AssetMergeOrderDTO;
import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.entity.AssetMergeOrderItem;
import com.mallmanagesystem.mapper.AssetMergeOrderItemMapper;
import com.mallmanagesystem.mapper.AssetMergeOrderMapper;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IAssetMergeOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetMergeOrderServiceImpl extends ServiceImpl<AssetMergeOrderMapper, AssetMergeOrder>
        implements IAssetMergeOrderService {

    private final AssetMergeOrderMapper mergeOrderMapper;
    private final AssetMergeOrderItemMapper mergeOrderItemMapper;
    private final AssetSplitOrderMapper splitOrderMapper;
    private final NotificationHelper notificationHelper;
    private final AssetChangeExecutor assetChangeExecutor;

    private static final Set<String> MERGEABLE_TYPES = new HashSet<>(Arrays.asList("SHOP", "SHARED_SPACE", "WAREHOUSE"));
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetMergeOrder createOrder(AssetMergeOrderDTO dto) {
        if (!MERGEABLE_TYPES.contains(dto.getSourceAssetType())) {
            throw new BusinessException("该资产类型不支持合并");
        }

        // 冲突检查：每个源资产都不能在未完成的合并单/拆分单中
        for (Long assetId : dto.getSourceAssetIds()) {
            int pendingMerge = mergeOrderItemMapper.countPendingByAssetId(assetId);
            if (pendingMerge > 0) {
                throw new BusinessException("资产ID=" + assetId + " 已在未完成的合并单中");
            }
            int pendingSplit = splitOrderMapper.countPendingByAsset(dto.getSourceAssetType(), assetId);
            if (pendingSplit > 0) {
                throw new BusinessException("资产ID=" + assetId + " 已在未完成的拆分单中");
            }
        }

        String orderNo = generateOrderNo();

        AssetMergeOrder order = new AssetMergeOrder();
        order.setOrderNo(orderNo);
        order.setSourceAssetType(dto.getSourceAssetType());
        order.setSourceCount(dto.getSourceAssetIds().size());
        order.setIsAdjacent(dto.getIsAdjacent() != null ? dto.getIsAdjacent() : 1);
        order.setTargetCode(dto.getTargetCode());
        order.setTargetName(dto.getTargetName());
        order.setTargetArea(dto.getTargetArea());
        order.setTargetPosition(dto.getTargetPosition());
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setStatus("DRAFT");
        order.setReason(dto.getReason());
        order.setBuildingId(dto.getBuildingId());
        order.setFloorId(dto.getFloorId());
        this.save(order);

        // 保存明细行
        int sortOrder = 0;
        for (Long assetId : dto.getSourceAssetIds()) {
            AssetMergeOrderItem item = new AssetMergeOrderItem();
            item.setOrderId(order.getId());
            item.setSourceAssetId(assetId);
            // sourceSnapshot 由服务层查询后填入
            item.setSortOrder(sortOrder++);
            mergeOrderItemMapper.insert(item);
        }

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AssetMergeOrder updateOrder(AssetMergeOrderDTO dto) {
        AssetMergeOrder order = this.getById(dto.getId());
        if (order == null) {
            throw new BusinessException("合并单不存在");
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("只有草稿状态的合并单可以修改");
        }

        order.setTargetCode(dto.getTargetCode());
        order.setTargetName(dto.getTargetName());
        order.setTargetArea(dto.getTargetArea());
        order.setTargetPosition(dto.getTargetPosition());
        order.setEffectiveDate(dto.getEffectiveDate());
        order.setIsAdjacent(dto.getIsAdjacent());
        order.setReason(dto.getReason());
        order.setSourceCount(dto.getSourceAssetIds().size());
        this.updateById(order);

        // 删除旧明细，重新插入
        LambdaQueryWrapper<AssetMergeOrderItem> deleteWrapper = new LambdaQueryWrapper<>();
        deleteWrapper.eq(AssetMergeOrderItem::getOrderId, order.getId());
        mergeOrderItemMapper.delete(deleteWrapper);

        int sortOrder = 0;
        for (Long assetId : dto.getSourceAssetIds()) {
            AssetMergeOrderItem item = new AssetMergeOrderItem();
            item.setOrderId(order.getId());
            item.setSourceAssetId(assetId);
            item.setSortOrder(sortOrder++);
            mergeOrderItemMapper.insert(item);
        }

        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitOrder(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) { throw new BusinessException("合并单不存在"); }
        if (!"DRAFT".equals(order.getStatus())) { throw new BusinessException("只有草稿状态可以提交审核"); }
        order.setStatus("PENDING");
        this.updateById(order);
        notificationHelper.notify("ASSET_MERGE_SUBMITTED", order.getId(), order.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveOrder(Long id, String comment) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) { throw new BusinessException("合并单不存在"); }
        if (!"PENDING".equals(order.getStatus())) { throw new BusinessException("只有待审核状态可以审核"); }
        order.setStatus("APPROVED");
        order.setApprovedBy(getCurrentUsername());
        order.setApprovedTime(LocalDateTime.now());
        this.updateById(order);
        notificationHelper.notify("ASSET_MERGE_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            log.info("合并单 {} 生效日期已到，立即执行", order.getOrderNo());
            assetChangeExecutor.executeMergeOrder(order.getId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long id, String comment) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) { throw new BusinessException("合并单不存在"); }
        if (!"PENDING".equals(order.getStatus())) { throw new BusinessException("只有待审核状态可以驳回"); }
        order.setStatus("DRAFT");
        this.updateById(order);
        notificationHelper.notify("ASSET_MERGE_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) { throw new BusinessException("合并单不存在"); }
        if ("EFFECTIVE".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            throw new BusinessException("已生效或已取消的单据不可取消");
        }
        order.setStatus("CANCELLED");
        this.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOrder(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) { throw new BusinessException("合并单不存在"); }
        if (!"DRAFT".equals(order.getStatus())) { throw new BusinessException("只有草稿状态可以删除"); }
        LambdaQueryWrapper<AssetMergeOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetMergeOrderItem::getOrderId, id);
        mergeOrderItemMapper.delete(wrapper);
        this.removeById(id);
    }

    @Override
    public PageResult<AssetMergeOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize) {
        LambdaQueryWrapper<AssetMergeOrder> wrapper = new LambdaQueryWrapper<>();
        if (floorId != null) { wrapper.eq(AssetMergeOrder::getFloorId, floorId); }
        if (status != null && !status.isEmpty()) { wrapper.eq(AssetMergeOrder::getStatus, status); }
        wrapper.orderByDesc(AssetMergeOrder::getCreateTime);
        IPage<AssetMergeOrder> page = this.page(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page);
    }

    @Override
    public AssetMergeOrder getDetail(Long id) {
        AssetMergeOrder order = this.getById(id);
        if (order == null) { return null; }
        LambdaQueryWrapper<AssetMergeOrderItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetMergeOrderItem::getOrderId, id);
        wrapper.orderByAsc(AssetMergeOrderItem::getSortOrder);
        order.setItems(mergeOrderItemMapper.selectList(wrapper));
        return order;
    }

    private String generateOrderNo() {
        String prefix = "HB-" + LocalDate.now().format(DATE_FMT) + "-";
        Integer maxSeq = mergeOrderMapper.selectMaxSeqByDate(prefix);
        int nextSeq = (maxSeq == null ? 0 : maxSeq) + 1;
        return prefix + String.format("%03d", nextSeq);
    }

    private String getCurrentUsername() {
        try {
            org.springframework.security.core.Authentication auth =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            return auth != null ? auth.getName() : "system";
        } catch (Exception e) {
            return "system";
        }
    }
}
```

- [ ] **Step 3: 创建 AssetChangeExecutor（拆分/合并生效执行器）**

此类负责在事务中执行拆分/合并的实际操作：创建新资产、归档旧资产、写溯源记录。

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.exception.BusinessException;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.notification.NotificationHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AssetChangeExecutor {

    private final AssetSplitOrderMapper splitOrderMapper;
    private final AssetSplitOrderItemMapper splitOrderItemMapper;
    private final AssetMergeOrderMapper mergeOrderMapper;
    private final AssetMergeOrderItemMapper mergeOrderItemMapper;
    private final AssetLineageMapper lineageMapper;
    private final AssetShopMapper assetShopMapper;
    // 注入 SharedSpace 和 Warehouse 的 mapper（按实际项目中的命名）
    // private final AssetSharedSpaceMapper sharedSpaceMapper;
    // private final AssetWarehouseMapper warehouseMapper;

    private final NotificationHelper notificationHelper;

    /**
     * 执行拆分单生效
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeSplitOrder(Long orderId) {
        AssetSplitOrder order = splitOrderMapper.selectById(orderId);
        if (order == null || !"APPROVED".equals(order.getStatus())) {
            log.warn("拆分单不存在或状态非APPROVED: orderId={}", orderId);
            return;
        }

        log.info("开始执行拆分单: orderNo={}, sourceAssetType={}, sourceAssetId={}",
                order.getOrderNo(), order.getSourceAssetType(), order.getSourceAssetId());

        // 1. 获取明细行
        LambdaQueryWrapper<AssetSplitOrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(AssetSplitOrderItem::getOrderId, orderId);
        itemWrapper.orderByAsc(AssetSplitOrderItem::getSortOrder);
        List<AssetSplitOrderItem> items = splitOrderItemMapper.selectList(itemWrapper);

        if (items.isEmpty()) {
            throw new BusinessException("拆分明细为空");
        }

        // 2. 归档原资产（status → SPLIT）
        archiveAsset(order.getSourceAssetType(), order.getSourceAssetId(), "SPLIT");

        // 3. 创建新资产 + 写溯源记录
        for (AssetSplitOrderItem item : items) {
            Long newAssetId = createAssetFromSplitItem(order, item);

            // 回填 created_asset_id
            item.setCreatedAssetId(newAssetId);
            splitOrderItemMapper.updateById(item);

            // 写溯源记录
            AssetLineage lineage = new AssetLineage();
            lineage.setAssetType(order.getSourceAssetType());
            lineage.setParentAssetId(order.getSourceAssetId());
            lineage.setChildAssetId(newAssetId);
            lineage.setChangeType("SPLIT");
            lineage.setOrderId(orderId);
            lineage.setEffectiveDate(order.getEffectiveDate());
            lineageMapper.insert(lineage);
        }

        // 4. 更新单据状态
        order.setStatus("EFFECTIVE");
        splitOrderMapper.updateById(order);

        // 5. 发送通知
        notificationHelper.notify("ASSET_SPLIT_EFFECTIVE", order.getId(), order.getOrderNo(), order.getCreateBy());

        log.info("拆分单执行完成: orderNo={}, 新建 {} 个资产", order.getOrderNo(), items.size());
    }

    /**
     * 执行合并单生效
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeMergeOrder(Long orderId) {
        AssetMergeOrder order = mergeOrderMapper.selectById(orderId);
        if (order == null || !"APPROVED".equals(order.getStatus())) {
            log.warn("合并单不存在或状态非APPROVED: orderId={}", orderId);
            return;
        }

        log.info("开始执行合并单: orderNo={}, sourceAssetType={}", order.getOrderNo(), order.getSourceAssetType());

        // 1. 获取明细行
        LambdaQueryWrapper<AssetMergeOrderItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(AssetMergeOrderItem::getOrderId, orderId);
        List<AssetMergeOrderItem> items = mergeOrderItemMapper.selectList(itemWrapper);

        // 2. 归档所有源资产
        for (AssetMergeOrderItem item : items) {
            archiveAsset(order.getSourceAssetType(), item.getSourceAssetId(), "MERGED");
        }

        // 3. 创建合并后的新资产
        Long newAssetId = createAssetFromMergeOrder(order);

        // 4. 回填 created_asset_id
        order.setCreatedAssetId(newAssetId);

        // 5. 写溯源记录（多个parent → 1个child）
        for (AssetMergeOrderItem item : items) {
            AssetLineage lineage = new AssetLineage();
            lineage.setAssetType(order.getSourceAssetType());
            lineage.setParentAssetId(item.getSourceAssetId());
            lineage.setChildAssetId(newAssetId);
            lineage.setChangeType("MERGE");
            lineage.setOrderId(orderId);
            lineage.setEffectiveDate(order.getEffectiveDate());
            lineageMapper.insert(lineage);
        }

        // 6. 更新单据状态
        order.setStatus("EFFECTIVE");
        mergeOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_MERGE_EFFECTIVE", order.getId(), order.getOrderNo(), order.getCreateBy());

        log.info("合并单执行完成: orderNo={}, 新资产ID={}", order.getOrderNo(), newAssetId);
    }

    // -------- 私有方法 --------

    /**
     * 归档资产：将 status 更新为 SPLIT 或 MERGED
     */
    private void archiveAsset(String assetType, Long assetId, String newStatus) {
        switch (assetType) {
            case "SHOP":
                assetShopMapper.updateShopStatus(assetId, newStatus);
                break;
            case "SHARED_SPACE":
                // sharedSpaceMapper.updateStatus(assetId, newStatus);
                log.info("归档公共空间: id={}, status={}", assetId, newStatus);
                break;
            case "WAREHOUSE":
                // warehouseMapper.updateStatus(assetId, newStatus);
                log.info("归档仓库: id={}, status={}", assetId, newStatus);
                break;
            default:
                throw new BusinessException("不支持的资产类型: " + assetType);
        }
    }

    /**
     * 根据拆分明细创建新资产
     * @return 新资产ID
     */
    private Long createAssetFromSplitItem(AssetSplitOrder order, AssetSplitOrderItem item) {
        switch (order.getSourceAssetType()) {
            case "SHOP": {
                // 从原资产复制基础属性，覆盖编码/名称/面积/位置
                AssetShop source = assetShopMapper.selectById(order.getSourceAssetId());
                AssetShop newShop = new AssetShop();
                newShop.setShopCode(item.getNewCode());
                newShop.setShopName(item.getNewName());
                newShop.setBuildingId(order.getBuildingId());
                newShop.setFloorId(order.getFloorId());
                newShop.setArea(item.getNewArea());
                newShop.setRentableArea(item.getNewRentableArea() != null ? item.getNewRentableArea() : item.getNewArea());
                newShop.setPosition(item.getNewPosition());
                newShop.setStatus("AVAILABLE");
                newShop.setDeleted(0);
                // 继承原资产的部分属性
                if (source != null) {
                    newShop.setShopType(source.getShopType());
                    newShop.setBusinessTypeId(source.getBusinessTypeId());
                    newShop.setDeptId(source.getDeptId());
                    newShop.setOrgId(source.getOrgId());
                }
                assetShopMapper.insert(newShop);
                return newShop.getId();
            }
            case "SHARED_SPACE":
            case "WAREHOUSE":
                // 类似 SHOP 的创建逻辑，根据具体实体类实现
                // 实现时参照 SHOP 的模式
                log.info("创建新 {} 资产: code={}", order.getSourceAssetType(), item.getNewCode());
                return 0L; // 占位，实际实现时替换
            default:
                throw new BusinessException("不支持的资产类型: " + order.getSourceAssetType());
        }
    }

    /**
     * 根据合并单创建新资产
     * @return 新资产ID
     */
    private Long createAssetFromMergeOrder(AssetMergeOrder order) {
        switch (order.getSourceAssetType()) {
            case "SHOP": {
                AssetShop newShop = new AssetShop();
                newShop.setShopCode(order.getTargetCode());
                newShop.setShopName(order.getTargetName());
                newShop.setBuildingId(order.getBuildingId());
                newShop.setFloorId(order.getFloorId());
                newShop.setArea(order.getTargetArea());
                newShop.setRentableArea(order.getTargetArea());
                newShop.setPosition(order.getTargetPosition());
                newShop.setStatus("AVAILABLE");
                newShop.setDeleted(0);
                newShop.setOrgId(order.getOrgId());
                assetShopMapper.insert(newShop);
                return newShop.getId();
            }
            case "SHARED_SPACE":
            case "WAREHOUSE":
                log.info("创建合并后的 {} 资产: code={}", order.getSourceAssetType(), order.getTargetCode());
                return 0L;
            default:
                throw new BusinessException("不支持的资产类型: " + order.getSourceAssetType());
        }
    }
}
```

> **Note to implementer:** `SHARED_SPACE` 和 `WAREHOUSE` 的创建逻辑需要注入对应的 Mapper（`AssetSharedSpaceMapper`、`AssetWarehouseMapper`），并参照 SHOP 的模式实现。具体字段映射参考各自的实体类。

- [ ] **Step 4: 编译验证并提交**

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd D:/Rebuild4PR/backend && mvn compile -q
```

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IAssetMergeOrderService.java backend/src/main/java/com/mallmanagesystem/service/impl/AssetMergeOrderServiceImpl.java backend/src/main/java/com/mallmanagesystem/service/impl/AssetChangeExecutor.java
git commit -m "feat(asset): implement merge order service and change executor"
```

---

## Task 7: 溯源 Service

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IAssetLineageService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetLineageServiceImpl.java`

- [ ] **Step 1: 创建 IAssetLineageService**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.AssetLineageVO;

public interface IAssetLineageService {
    /** 查询资产溯源树（向上+向下） */
    AssetLineageVO getLineageTree(String assetType, Long assetId);
}
```

- [ ] **Step 2: 创建 AssetLineageServiceImpl**

递归构建溯源树：从指定资产出发，向上查父级、向下查子级。限制递归深度（10层）防止循环。

```java
package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.dto.AssetLineageVO;
import com.mallmanagesystem.entity.AssetLineage;
import com.mallmanagesystem.mapper.AssetLineageMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.service.IAssetLineageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetLineageServiceImpl implements IAssetLineageService {

    private final AssetLineageMapper lineageMapper;
    private final AssetShopMapper assetShopMapper;

    private static final int MAX_DEPTH = 10;

    @Override
    public AssetLineageVO getLineageTree(String assetType, Long assetId) {
        AssetLineageVO root = buildNode(assetType, assetId);
        if (root == null) {
            return null;
        }

        Set<Long> visited = new HashSet<>();
        visited.add(assetId);

        // 向上追溯
        buildParents(root, assetType, assetId, visited, 0);
        // 向下追溯
        buildChildren(root, assetType, assetId, visited, 0);

        return root;
    }

    private void buildParents(AssetLineageVO node, String assetType, Long assetId, Set<Long> visited, int depth) {
        if (depth >= MAX_DEPTH) { return; }
        List<AssetLineage> parentLinks = lineageMapper.selectParents(assetType, assetId);
        for (AssetLineage link : parentLinks) {
            if (visited.contains(link.getParentAssetId())) { continue; }
            visited.add(link.getParentAssetId());

            AssetLineageVO parentNode = buildNode(assetType, link.getParentAssetId());
            if (parentNode != null) {
                parentNode.setChangeType(link.getChangeType());
                parentNode.setEffectiveDate(link.getEffectiveDate());
                parentNode.setOrderId(link.getOrderId());
                node.getParents().add(parentNode);
                buildParents(parentNode, assetType, link.getParentAssetId(), visited, depth + 1);
            }
        }
    }

    private void buildChildren(AssetLineageVO node, String assetType, Long assetId, Set<Long> visited, int depth) {
        if (depth >= MAX_DEPTH) { return; }
        List<AssetLineage> childLinks = lineageMapper.selectChildren(assetType, assetId);
        for (AssetLineage link : childLinks) {
            if (visited.contains(link.getChildAssetId())) { continue; }
            visited.add(link.getChildAssetId());

            AssetLineageVO childNode = buildNode(assetType, link.getChildAssetId());
            if (childNode != null) {
                childNode.setChangeType(link.getChangeType());
                childNode.setEffectiveDate(link.getEffectiveDate());
                childNode.setOrderId(link.getOrderId());
                node.getChildren().add(childNode);
                buildChildren(childNode, assetType, link.getChildAssetId(), visited, depth + 1);
            }
        }
    }

    private AssetLineageVO buildNode(String assetType, Long assetId) {
        AssetLineageVO vo = new AssetLineageVO();
        vo.setAssetId(assetId);
        vo.setAssetType(assetType);

        switch (assetType) {
            case "SHOP": {
                AssetShop shop = assetShopMapper.selectById(assetId);
                if (shop != null) {
                    vo.setAssetCode(shop.getShopCode());
                    vo.setAssetName(shop.getShopName());
                    vo.setStatus(shop.getStatus());
                }
                break;
            }
            case "SHARED_SPACE":
            case "WAREHOUSE":
                // 类似查询，按具体 mapper 实现
                break;
            default:
                break;
        }
        return vo;
    }
}
```

- [ ] **Step 3: 编译验证并提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IAssetLineageService.java backend/src/main/java/com/mallmanagesystem/service/impl/AssetLineageServiceImpl.java
git commit -m "feat(asset): implement asset lineage service with tree traversal"
```

---

## Task 8: 后端 Controller

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/AssetSplitOrderController.java`
- Create: `backend/src/main/java/com/mallmanagesystem/controller/AssetMergeOrderController.java`
- Create: `backend/src/main/java/com/mallmanagesystem/controller/AssetLineageController.java`

- [ ] **Step 1: 创建 AssetSplitOrderController**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetSplitOrderDTO;
import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.service.IAssetSplitOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/asset/split-order")
@RequiredArgsConstructor
@Validated
public class AssetSplitOrderController {

    private final IAssetSplitOrderService splitOrderService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:split:add')")
    @Log(module = "资产拆分", function = "创建拆分单", description = "创建资产拆分单",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<AssetSplitOrder> create(@Validated @RequestBody AssetSplitOrderDTO dto) {
        return Result.success(splitOrderService.createOrder(dto));
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:split:edit')")
    @Log(module = "资产拆分", function = "修改拆分单", description = "修改资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<AssetSplitOrder> update(@Validated @RequestBody AssetSplitOrderDTO dto) {
        return Result.success(splitOrderService.updateOrder(dto));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('asset:split:edit')")
    @Log(module = "资产拆分", function = "提交审核", description = "提交拆分单审核",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        splitOrderService.submitOrder(id);
        return Result.success();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('asset:split:approve')")
    @Log(module = "资产拆分", function = "审核通过", description = "审核通过资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long id, @RequestParam(required = false) String comment) {
        splitOrderService.approveOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('asset:split:approve')")
    @Log(module = "资产拆分", function = "审核驳回", description = "驳回资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long id, @RequestParam(required = false) String comment) {
        splitOrderService.rejectOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('asset:split:edit')")
    @Log(module = "资产拆分", function = "取消拆分单", description = "取消资产拆分单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        splitOrderService.cancelOrder(id);
        return Result.success();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:split:add')")
    public Result<PageResult<AssetSplitOrder>> page(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(splitOrderService.pageOrders(floorId, status, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:split:add')")
    public Result<AssetSplitOrder> detail(@PathVariable Long id) {
        return Result.success(splitOrderService.getDetail(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:split:delete')")
    @Log(module = "资产拆分", function = "删除拆分单", description = "删除资产拆分单",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        splitOrderService.deleteOrder(id);
        return Result.success();
    }
}
```

- [ ] **Step 2: 创建 AssetMergeOrderController**

结构与 AssetSplitOrderController 对称：

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetMergeOrderDTO;
import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.service.IAssetMergeOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/asset/merge-order")
@RequiredArgsConstructor
@Validated
public class AssetMergeOrderController {

    private final IAssetMergeOrderService mergeOrderService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('asset:merge:add')")
    @Log(module = "资产合并", function = "创建合并单", description = "创建资产合并单",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<AssetMergeOrder> create(@Validated @RequestBody AssetMergeOrderDTO dto) {
        return Result.success(mergeOrderService.createOrder(dto));
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('asset:merge:edit')")
    @Log(module = "资产合并", function = "修改合并单", description = "修改资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<AssetMergeOrder> update(@Validated @RequestBody AssetMergeOrderDTO dto) {
        return Result.success(mergeOrderService.updateOrder(dto));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('asset:merge:edit')")
    @Log(module = "资产合并", function = "提交审核", description = "提交合并单审核",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submit(@PathVariable Long id) {
        mergeOrderService.submitOrder(id);
        return Result.success();
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('asset:merge:approve')")
    @Log(module = "资产合并", function = "审核通过", description = "审核通过资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long id, @RequestParam(required = false) String comment) {
        mergeOrderService.approveOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('asset:merge:approve')")
    @Log(module = "资产合并", function = "审核驳回", description = "驳回资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> reject(@PathVariable Long id, @RequestParam(required = false) String comment) {
        mergeOrderService.rejectOrder(id, comment);
        return Result.success();
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('asset:merge:edit')")
    @Log(module = "资产合并", function = "取消合并单", description = "取消资产合并单",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> cancel(@PathVariable Long id) {
        mergeOrderService.cancelOrder(id);
        return Result.success();
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('asset:merge:add')")
    public Result<PageResult<AssetMergeOrder>> page(
            @RequestParam(required = false) Long floorId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(mergeOrderService.pageOrders(floorId, status, pageNum, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:merge:add')")
    public Result<AssetMergeOrder> detail(@PathVariable Long id) {
        return Result.success(mergeOrderService.getDetail(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:merge:delete')")
    @Log(module = "资产合并", function = "删除合并单", description = "删除资产合并单",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        mergeOrderService.deleteOrder(id);
        return Result.success();
    }
}
```

- [ ] **Step 3: 创建 AssetLineageController**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetLineageVO;
import com.mallmanagesystem.service.IAssetLineageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/asset/lineage")
@RequiredArgsConstructor
public class AssetLineageController {

    private final IAssetLineageService lineageService;

    @GetMapping("/{assetType}/{assetId}/tree")
    @PreAuthorize("hasAuthority('asset:lineage:view')")
    public Result<AssetLineageVO> getTree(@PathVariable String assetType, @PathVariable Long assetId) {
        return Result.success(lineageService.getLineageTree(assetType, assetId));
    }
}
```

- [ ] **Step 4: 编译验证并提交**

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd D:/Rebuild4PR/backend && mvn compile -q
```

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/AssetSplitOrderController.java backend/src/main/java/com/mallmanagesystem/controller/AssetMergeOrderController.java backend/src/main/java/com/mallmanagesystem/controller/AssetLineageController.java
git commit -m "feat(asset): add split/merge/lineage REST controllers"
```

---

## Task 9: 工作流回调 + 定时任务

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/workflow/handler/AssetSplitWorkflowCallback.java`
- Create: `backend/src/main/java/com/mallmanagesystem/workflow/handler/AssetMergeWorkflowCallback.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/scheduler/DashboardScheduler.java`

- [ ] **Step 1: 创建 AssetSplitWorkflowCallback**

```java
package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.AssetSplitOrder;
import com.mallmanagesystem.mapper.AssetSplitOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.impl.AssetChangeExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
public class AssetSplitWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private AssetSplitOrderMapper splitOrderMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Resource
    private AssetChangeExecutor assetChangeExecutor;

    @Override
    public String getBusinessType() {
        return "ASSET_SPLIT";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("资产拆分审批流程启动: businessId={}, processInstanceId={}", businessId, processInstanceId);
        AssetSplitOrder order = splitOrderMapper.selectById(businessId);
        if (order != null) {
            order.setStatus("PENDING");
            splitOrderMapper.updateById(order);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产拆分审批通过: businessId={}", businessId);
        AssetSplitOrder order = splitOrderMapper.selectById(businessId);
        if (order == null) { return; }

        order.setStatus("APPROVED");
        order.setApprovedTime(LocalDateTime.now());
        splitOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        // 立即生效检查
        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            assetChangeExecutor.executeSplitOrder(order.getId());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产拆分审批驳回: businessId={}", businessId);
        AssetSplitOrder order = splitOrderMapper.selectById(businessId);
        if (order == null) { return; }

        order.setStatus("DRAFT");
        splitOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_SPLIT_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }
}
```

- [ ] **Step 2: 创建 AssetMergeWorkflowCallback**

结构与 AssetSplitWorkflowCallback 对称，`getBusinessType()` 返回 `"ASSET_MERGE"`，操作对象为 `AssetMergeOrder`。

```java
package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.AssetMergeOrder;
import com.mallmanagesystem.mapper.AssetMergeOrderMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.impl.AssetChangeExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
public class AssetMergeWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private AssetMergeOrderMapper mergeOrderMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Resource
    private AssetChangeExecutor assetChangeExecutor;

    @Override
    public String getBusinessType() {
        return "ASSET_MERGE";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("资产合并审批流程启动: businessId={}", businessId);
        AssetMergeOrder order = mergeOrderMapper.selectById(businessId);
        if (order != null) {
            order.setStatus("PENDING");
            mergeOrderMapper.updateById(order);
        }
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产合并审批通过: businessId={}", businessId);
        AssetMergeOrder order = mergeOrderMapper.selectById(businessId);
        if (order == null) { return; }

        order.setStatus("APPROVED");
        order.setApprovedTime(LocalDateTime.now());
        mergeOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_MERGE_APPROVED", order.getId(), order.getOrderNo(), order.getCreateBy());

        if (!order.getEffectiveDate().isAfter(LocalDate.now())) {
            assetChangeExecutor.executeMergeOrder(order.getId());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("资产合并审批驳回: businessId={}", businessId);
        AssetMergeOrder order = mergeOrderMapper.selectById(businessId);
        if (order == null) { return; }

        order.setStatus("DRAFT");
        mergeOrderMapper.updateById(order);

        notificationHelper.notify("ASSET_MERGE_REJECTED", order.getId(), order.getOrderNo(), order.getCreateBy());
    }
}
```

- [ ] **Step 3: 修改 DashboardScheduler 添加定时生效任务**

在 `DashboardScheduler.java` 的 `dailyRefresh()` 方法中新增：

```java
// 注入
private final AssetChangeExecutor assetChangeExecutor;
private final AssetSplitOrderMapper splitOrderMapper;
private final AssetMergeOrderMapper mergeOrderMapper;

// 在 dailyRefresh() 方法中追加：
taskLogger.executeAndLog("资产拆分合并定时生效", "DAILY", CRON_DAILY, () -> {
    LocalDate today = LocalDate.now();

    // 执行到期的拆分单
    List<AssetSplitOrder> splitOrders = splitOrderMapper.selectEffectiveOrders(today);
    for (AssetSplitOrder order : splitOrders) {
        try {
            assetChangeExecutor.executeSplitOrder(order.getId());
            log.info("定时执行拆分单成功: {}", order.getOrderNo());
        } catch (Exception e) {
            log.error("定时执行拆分单失败: {}, error={}", order.getOrderNo(), e.getMessage(), e);
        }
    }

    // 执行到期的合并单
    List<AssetMergeOrder> mergeOrders = mergeOrderMapper.selectEffectiveOrders(today);
    for (AssetMergeOrder order : mergeOrders) {
        try {
            assetChangeExecutor.executeMergeOrder(order.getId());
            log.info("定时执行合并单成功: {}", order.getOrderNo());
        } catch (Exception e) {
            log.error("定时执行合并单失败: {}, error={}", order.getOrderNo(), e.getMessage(), e);
        }
    }
});
```

- [ ] **Step 4: 编译验证并提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/workflow/handler/AssetSplitWorkflowCallback.java backend/src/main/java/com/mallmanagesystem/workflow/handler/AssetMergeWorkflowCallback.java backend/src/main/java/com/mallmanagesystem/scheduler/DashboardScheduler.java
git commit -m "feat(asset): add workflow callbacks and scheduled execution for split/merge"
```

---

## Task 10: 前端 API 层 + i18n + 状态配置

**Files:**
- Create: `frontend/src/api/asset/splitOrder.js`
- Create: `frontend/src/api/asset/mergeOrder.js`
- Create: `frontend/src/api/asset/lineage.js`
- Modify: `frontend/src/locales/zh-CN/asset.js`
- Modify: `frontend/src/locales/en-US/asset.js`
- Modify: `frontend/src/config/assetTypes.js`

- [ ] **Step 1: 创建 splitOrder.js API**

```javascript
import request from '@/utils/request'

export function createSplitOrder(data) {
  return request({ url: '/asset/split-order/create', method: 'post', data })
}

export function updateSplitOrder(data) {
  return request({ url: '/asset/split-order/update', method: 'put', data })
}

export function submitSplitOrder(id) {
  return request({ url: `/asset/split-order/${id}/submit`, method: 'post' })
}

export function approveSplitOrder(id, comment) {
  return request({ url: `/asset/split-order/${id}/approve`, method: 'post', params: { comment } })
}

export function rejectSplitOrder(id, comment) {
  return request({ url: `/asset/split-order/${id}/reject`, method: 'post', params: { comment } })
}

export function cancelSplitOrder(id) {
  return request({ url: `/asset/split-order/${id}/cancel`, method: 'post' })
}

export function getSplitOrderPage(params) {
  return request({ url: '/asset/split-order/page', method: 'get', params })
}

export function getSplitOrderDetail(id) {
  return request({ url: `/asset/split-order/${id}`, method: 'get' })
}

export function deleteSplitOrder(id) {
  return request({ url: `/asset/split-order/${id}`, method: 'delete' })
}
```

- [ ] **Step 2: 创建 mergeOrder.js API**

```javascript
import request from '@/utils/request'

export function createMergeOrder(data) {
  return request({ url: '/asset/merge-order/create', method: 'post', data })
}

export function updateMergeOrder(data) {
  return request({ url: '/asset/merge-order/update', method: 'put', data })
}

export function submitMergeOrder(id) {
  return request({ url: `/asset/merge-order/${id}/submit`, method: 'post' })
}

export function approveMergeOrder(id, comment) {
  return request({ url: `/asset/merge-order/${id}/approve`, method: 'post', params: { comment } })
}

export function rejectMergeOrder(id, comment) {
  return request({ url: `/asset/merge-order/${id}/reject`, method: 'post', params: { comment } })
}

export function cancelMergeOrder(id) {
  return request({ url: `/asset/merge-order/${id}/cancel`, method: 'post' })
}

export function getMergeOrderPage(params) {
  return request({ url: '/asset/merge-order/page', method: 'get', params })
}

export function getMergeOrderDetail(id) {
  return request({ url: `/asset/merge-order/${id}`, method: 'get' })
}

export function deleteMergeOrder(id) {
  return request({ url: `/asset/merge-order/${id}`, method: 'delete' })
}
```

- [ ] **Step 3: 创建 lineage.js API**

```javascript
import request from '@/utils/request'

export function getAssetLineageTree(assetType, assetId) {
  return request({ url: `/asset/lineage/${assetType}/${assetId}/tree`, method: 'get' })
}
```

- [ ] **Step 4: 更新 i18n zh-CN/asset.js**

在 `asset` 对象中追加 `splitMerge` 子对象（不修改现有键）：

```javascript
splitMerge: {
  split: '拆分',
  merge: '合并',
  splitOrder: '拆分单',
  mergeOrder: '合并单',
  orderNo: '单据编号',
  sourceAsset: '原资产',
  targetAsset: '目标资产',
  effectiveDate: '生效日期',
  splitMethod: '拆分方式',
  visualSplit: '画线拆分',
  formSplit: '表单拆分',
  reason: '原因',
  status: '状态',
  statusDraft: '草稿',
  statusPending: '待审核',
  statusApproved: '已审核',
  statusEffective: '已生效',
  statusCancelled: '已取消',
  submit: '提交审核',
  approve: '审核通过',
  reject: '驳回',
  cancel: '取消',
  newSplitOrder: '新建拆分单',
  newMergeOrder: '新建合并单',
  splitMergeTab: '拆分合并单',
  newCode: '新编码',
  newName: '新名称',
  newArea: '新面积',
  adjacent: '相邻合并',
  nonAdjacent: '非相邻合并',
  nonAdjacentTip: '所选资产不相邻，合并后将保持各自位置，共用同一编号',
  lineage: '资产溯源',
  lineageTree: '溯源树',
  splitFrom: '拆分自',
  mergedFrom: '合并自',
  splitTo: '拆分为',
  mergedTo: '合并为',
  confirmSplit: '确认拆分',
  cancelSplit: '取消拆分',
  drawSplitLine: '在资产内部画分割线',
  shiftTip: '按住Shift吸附为水平/垂直线',
  areaSum: '面积合计',
  conflictTip: '该资产已有未完成的拆分/合并单',
},
```

- [ ] **Step 5: 更新 i18n en-US/asset.js**

对应英文翻译（同结构）。

- [ ] **Step 6: 更新 assetTypes.js 状态颜色**

在 `ASSET_STATUS` 中追加：

```javascript
SPLIT: { color: '#E91E63', label: 'asset.splitMerge.statusSplit', labelZh: '已拆分' },
MERGED: { color: '#9C27B0', label: 'asset.splitMerge.statusMerged', labelZh: '已合并' },
```

- [ ] **Step 7: Commit**

```bash
git add frontend/src/api/asset/splitOrder.js frontend/src/api/asset/mergeOrder.js frontend/src/api/asset/lineage.js frontend/src/locales/zh-CN/asset.js frontend/src/locales/en-US/asset.js frontend/src/config/assetTypes.js
git commit -m "feat(asset): add frontend API layer, i18n, and status config for split/merge"
```

---

## Task 11: 前端 — 右键菜单组件 + AssetVisual 集成

**Files:**
- Create: `frontend/src/views/asset/components/ContextMenu.vue`
- Modify: `frontend/src/views/asset/components/AssetVisual.vue`

- [ ] **Step 1: 创建 ContextMenu.vue**

轻量级右键菜单组件，接收 `items` 数组和 `position`，渲染菜单项列表。

```vue
<template>
  <teleport to="body">
    <div
      v-if="visible"
      class="context-menu"
      :style="{ left: position.x + 'px', top: position.y + 'px' }"
      @contextmenu.prevent
    >
      <div
        v-for="item in items"
        :key="item.key"
        class="context-menu-item"
        :class="{ disabled: item.disabled, danger: item.danger }"
        @click="handleClick(item)"
      >
        <component v-if="item.icon" :is="item.icon" class="context-menu-icon" />
        <span>{{ item.label }}</span>
      </div>
    </div>
  </teleport>
</template>

<script setup>
import { onMounted, onBeforeUnmount } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  position: { type: Object, default: () => ({ x: 0, y: 0 }) },
  items: { type: Array, default: () => [] }
})

const emit = defineEmits(['select', 'close'])

function handleClick(item) {
  if (item.disabled) return
  emit('select', item.key)
  emit('close')
}

function handleClickOutside() {
  emit('close')
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  document.addEventListener('contextmenu', handleClickOutside)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', handleClickOutside)
  document.removeEventListener('contextmenu', handleClickOutside)
})
</script>

<style scoped>
.context-menu {
  position: fixed;
  z-index: 9999;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  min-width: 150px;
  padding: 4px 0;
}
.context-menu-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  font-size: 13px;
  cursor: pointer;
  color: #303133;
}
.context-menu-item:hover { background: #f5f7fa; }
.context-menu-item.disabled { color: #c0c4cc; cursor: not-allowed; }
.context-menu-item.disabled:hover { background: transparent; }
.context-menu-item.danger { color: #f56c6c; }
</style>
```

- [ ] **Step 2: 在 AssetVisual.vue 中集成右键菜单**

在 canvas 初始化时添加 `mouse:down` 右键监听，根据选中对象的数量和类型构建菜单项：

关键修改点：
1. 导入 ContextMenu 组件
2. 添加 `contextMenu` reactive 状态（visible, position, items）
3. 在 canvas `mouse:down` 事件中检测 `event.button === 2`
4. 根据选中资产构建菜单 items
5. emit `asset-split` 和 `asset-merge` 事件给父组件
6. 阻止 canvas 容器的默认右键菜单（`@contextmenu.prevent`）

> **Note to implementer:** AssetVisual.vue 是一个 2200+ 行的大文件。修改时只需在指定位置插入代码，不要重写整个文件。具体插入点：
> - template: 在 canvas 容器 div 后添加 `<ContextMenu>` 组件
> - script: 在 `onMounted` 的 canvas 事件监听区域添加右键处理
> - 新增 `contextMenuVisible`, `contextMenuPosition`, `contextMenuItems` ref
> - 新增 `handleContextMenu()`, `handleContextMenuSelect()` 方法

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/asset/components/ContextMenu.vue frontend/src/views/asset/components/AssetVisual.vue
git commit -m "feat(asset): add context menu with split/merge entries to canvas"
```

---

## Task 12: 前端 — 拆分表单弹窗

**Files:**
- Create: `frontend/src/views/asset/components/SplitFormDialog.vue`

- [ ] **Step 1: 创建 SplitFormDialog.vue**

弹窗结构：
- 顶部：显示原资产信息（编码、名称、面积）
- 中部：动态表单列表，每行一个子资产（编码、名称、面积、可租面积）
- 底部：生效日期选择、拆分原因
- 面积合计校验提示

关键功能：
- `open(assetData, splitPositions?)` 方法：assetData 为原资产信息，splitPositions 为画线拆分的位置数据（可选）
- 如果有 splitPositions，自动填充面积（按比例分配）和位置
- 编码自动生成建议（原编码 + "-1", "-2" 等）
- 面积合计不超过原资产面积的实时校验
- 提交调用 `createSplitOrder()` API

> **Note to implementer:** 参照 `AdvertisingForm.vue` 的 dialog 模式（el-dialog + el-form + rules + submit），区别是表单内容是动态行列表（用 `v-for` 渲染多行子资产输入）。Dialog 内的 el-select/el-date-picker 必须加 `:teleported="false"`。

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/asset/components/SplitFormDialog.vue
git commit -m "feat(asset): add split form dialog component"
```

---

## Task 13: 前端 — 合并表单弹窗

**Files:**
- Create: `frontend/src/views/asset/components/MergeFormDialog.vue`

- [ ] **Step 1: 创建 MergeFormDialog.vue**

弹窗结构：
- 顶部：显示所有被合并的源资产列表（表格形式：编码、名称、面积、状态）
- 中部：合并后新资产信息表单（编码、名称、总面积自动计算）
- 相邻/非相邻提示
- 底部：生效日期选择、合并原因

关键功能：
- `open(assetList, isAdjacent, targetPosition?)` 方法
- 面积自动求和
- 编码唯一性校验（可选异步校验）
- 非相邻时显示提示文字
- 提交调用 `createMergeOrder()` API

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/asset/components/MergeFormDialog.vue
git commit -m "feat(asset): add merge form dialog component"
```

---

## Task 14: 前端 — 拆分合并单 Tab 列表

**Files:**
- Create: `frontend/src/views/asset/components/SplitMergeOrderList.vue`
- Create: `frontend/src/views/asset/components/SplitMergeOrderDetail.vue`

- [ ] **Step 1: 创建 SplitMergeOrderList.vue**

Tab 页内容组件，包含：
- 顶部工具栏：类型切换（拆分单/合并单）、状态筛选、新建按钮
- 表格列表：单据编号、资产类型、状态、生效日期、创建人、创建时间
- 操作列：查看详情、编辑（DRAFT）、提交（DRAFT）、审核（PENDING）、取消
- 分页

Props: `floorId` — 按楼层筛选

- [ ] **Step 2: 创建 SplitMergeOrderDetail.vue**

详情弹窗，包含：
- 单据基本信息
- 拆分单：原资产 → 新子资产列表对比
- 合并单：源资产列表 → 合并后新资产对比
- 状态流转时间线
- 溯源链路展示

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/asset/components/SplitMergeOrderList.vue frontend/src/views/asset/components/SplitMergeOrderDetail.vue
git commit -m "feat(asset): add split/merge order list and detail components"
```

---

## Task 15: 前端 — AssetVisualPanel Tab 集成

**Files:**
- Modify: `frontend/src/views/asset/components/AssetVisualPanel.vue`

- [ ] **Step 1: 在 AssetVisualPanel 中添加 Tab 切换**

修改 AssetVisualPanel.vue，在主内容区域添加 `el-tabs` 包裹：
- Tab 1: "可视化" — 现有的 AssetVisual 组件
- Tab 2: "资产列表" — 现有的资产列表（如有）或新增简单表格
- Tab 3: "拆分合并单" — 新的 SplitMergeOrderList 组件

关键修改：
1. 导入 SplitMergeOrderList、SplitFormDialog、MergeFormDialog
2. 包裹 el-tabs
3. 监听 AssetVisual 的 `asset-split` 和 `asset-merge` 事件
4. 打开对应的表单弹窗

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/asset/components/AssetVisualPanel.vue
git commit -m "feat(asset): integrate split/merge tabs into asset visual panel"
```

---

## Task 16: 前端 — 画线拆分交互

**Files:**
- Modify: `frontend/src/views/asset/components/AssetVisual.vue`

- [ ] **Step 1: 实现画线拆分模式**

在 AssetVisual.vue 中添加拆分模式逻辑：

1. `splitMode` ref：是否处于画线拆分模式
2. `splitTarget` ref：被拆分的目标资产
3. `splitLines` ref：已画的分割线数组
4. 进入拆分模式：锁定画布、高亮目标资产、禁用其他交互
5. 画线：`mouse:down` 在目标资产内开始，`mouse:move` 动态绘制线条，`mouse:up` 完成一条线
6. Shift 吸附：检测 Shift 键状态，约束为水平/垂直
7. 分割线可拖动：使用 Fabric.js Line 对象，设置 `selectable: true`
8. 预览：根据分割线位置用虚线矩形预览子资产
9. 面积按比例自动计算
10. 浮动提示栏：确认/取消按钮
11. 确认后 emit `split-confirmed` 事件，携带分割线位置数据

> **Note to implementer:** 这是前端最复杂的部分。建议先实现水平/垂直分割（最常用），自由角度分割作为后续增强。

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/asset/components/AssetVisual.vue
git commit -m "feat(asset): implement split line drawing mode on canvas"
```

---

## Task 17: 前端 — 合并预览 + 相邻检测

**Files:**
- Modify: `frontend/src/views/asset/components/AssetVisual.vue`

- [ ] **Step 1: 实现相邻检测算法**

```javascript
/**
 * 检测两个资产是否相邻
 * @param {Object} a - { x, y, width, height }
 * @param {Object} b - { x, y, width, height }
 * @param {number} threshold - 相邻阈值（默认10px）
 * @returns {boolean}
 */
function isAdjacent(a, b, threshold = 10) {
  const overlapY = a.y < b.y + b.height && a.y + a.height > b.y
  const overlapX = a.x < b.x + b.width && a.x + a.width > b.x

  // 左右相邻
  if (overlapY && Math.abs(a.x + a.width - b.x) <= threshold) return true
  if (overlapY && Math.abs(b.x + b.width - a.x) <= threshold) return true
  // 上下相邻
  if (overlapX && Math.abs(a.y + a.height - b.y) <= threshold) return true
  if (overlapX && Math.abs(b.y + b.height - a.y) <= threshold) return true

  return false
}
```

- [ ] **Step 2: 实现合并预览**

多选后右键合并时：
1. 调用 `isAdjacent()` 判断所有选中资产是否两两相邻
2. 相邻：绘制外接矩形预览（虚线）
3. 非相邻：显示虚线连接线 + 提示文字
4. emit `merge-confirmed` 事件，携带选中资产列表和 isAdjacent 标记

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/asset/components/AssetVisual.vue
git commit -m "feat(asset): implement adjacency detection and merge preview on canvas"
```

---

## Task 18: 前端 — 溯源树组件

**Files:**
- Create: `frontend/src/views/asset/components/AssetLineageTree.vue`

- [ ] **Step 1: 创建 AssetLineageTree.vue**

用 el-tree 或自定义树形结构展示资产溯源链。接收 `assetType` 和 `assetId` props，调用 `getAssetLineageTree()` API 获取数据。

节点显示：资产编码 + 名称 + 状态标签 + 变更类型（拆分/合并）+ 生效日期。

- [ ] **Step 2: Commit**

```bash
git add frontend/src/views/asset/components/AssetLineageTree.vue
git commit -m "feat(asset): add asset lineage tree visualization component"
```

---

## Task 19: 集成测试 — 后端 API curl 测试

**Files:** None (test only)

- [ ] **Step 1: 启动后端服务**

```bash
cd D:/Rebuild4PR/backend && powershell -Command "Get-Process java | Stop-Process -Force" 2>/dev/null; rm -rf target && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q && nohup mvn spring-boot:run -q > logs/startup.log 2>&1 &
```

Wait 15 seconds, then verify:
```bash
curl -s http://localhost:9092/api/actuator/health | head -1
```

- [ ] **Step 2: 获取 JWT token**

```bash
curl -s -X POST http://localhost:9092/api/auth/login -H "Content-Type: application/json" -d '{"username":"admin","password":"admin123"}' | python -m json.tool
```

Save the token for subsequent requests.

- [ ] **Step 3: 测试创建拆分单**

```bash
curl -s -X POST http://localhost:9092/api/asset/split-order/create \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <TOKEN>" \
  -d '{
    "sourceAssetType": "SHOP",
    "sourceAssetId": <EXISTING_SHOP_ID>,
    "effectiveDate": "2026-04-10",
    "splitMethod": "FORM",
    "buildingId": <BUILDING_ID>,
    "floorId": <FLOOR_ID>,
    "items": [
      {"newCode": "TEST-001-A", "newName": "测试铺位A", "newArea": 50.00},
      {"newCode": "TEST-001-B", "newName": "测试铺位B", "newArea": 50.00}
    ]
  }'
```

Expected: 200 with order data including generated `orderNo`.

- [ ] **Step 4: 测试提交审核 + 审核通过**

```bash
curl -s -X POST http://localhost:9092/api/asset/split-order/<ORDER_ID>/submit -H "Authorization: Bearer <TOKEN>"
curl -s -X POST http://localhost:9092/api/asset/split-order/<ORDER_ID>/approve -H "Authorization: Bearer <TOKEN>"
```

- [ ] **Step 5: 测试合并单创建**

```bash
curl -s -X POST http://localhost:9092/api/asset/merge-order/create \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <TOKEN>" \
  -d '{
    "sourceAssetType": "SHOP",
    "sourceAssetIds": [<ID1>, <ID2>],
    "isAdjacent": 1,
    "targetCode": "MERGED-001",
    "targetName": "合并铺位",
    "targetArea": 200.00,
    "effectiveDate": "2026-04-10",
    "buildingId": <BUILDING_ID>,
    "floorId": <FLOOR_ID>
  }'
```

- [ ] **Step 6: 测试溯源查询**

```bash
curl -s http://localhost:9092/api/asset/lineage/SHOP/<NEW_ASSET_ID>/tree -H "Authorization: Bearer <TOKEN>"
```

Expected: 返回包含 parents/children 的溯源树。

---

## Task 20: 前端构建验证

**Files:** None (build only)

- [ ] **Step 1: 前端构建**

```bash
cd D:/Rebuild4PR/frontend && npx vite build --mode development
```

Expected: Build succeeds with no errors.

- [ ] **Step 2: 启动 dev server 验证页面**

```bash
cd D:/Rebuild4PR/frontend && npx vite --port 5001 &
```

Open http://localhost:5001/asset/overview and verify:
1. Tab 切换正常（可视化/资产列表/拆分合并单）
2. 右键菜单显示正确
3. 拆分/合并表单弹窗正常打开
4. 单据列表加载正常

---

## Dependencies

```
Task 1 (SQL) → Task 2 (Entity) → Task 3 (Mapper) → Task 4 (DTO)
                                                        ↓
Task 5 (Split Service) ← Task 6 (Merge Service + Executor) → Task 7 (Lineage Service)
         ↓                              ↓                              ↓
         └──────────── Task 8 (Controllers) ────────────────────────────┘
                              ↓
                    Task 9 (Workflow + Scheduler)
                              ↓
                    Task 19 (Backend API Test)

Task 10 (Frontend API + i18n) → Task 11 (Context Menu) → Task 12 (Split Dialog)
                                                        → Task 13 (Merge Dialog)
                                                        → Task 14 (Order List)
                                        ↓
                              Task 15 (Panel Tab Integration)
                                        ↓
                              Task 16 (Split Line Drawing)
                              Task 17 (Merge Preview)
                              Task 18 (Lineage Tree)
                                        ↓
                              Task 20 (Frontend Build)
```
