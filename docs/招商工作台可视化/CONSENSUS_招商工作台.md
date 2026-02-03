# 共识文档 - 招商工作台可视化

## 📋 明确的需求描述

创建招商工作台页面，通过图层切换系统和生命周期时间轴实现招商全流程可视化，为招商人员提供高效的资产管理和商户跟踪工具。

### 核心功能（优先级排序）
1. ⭐⭐⭐ **4图层切换系统** - 动态展示不同维度数据（基础/规划/进度/经营）
2. ⭐⭐⭐ **7阶段生命周期可视化** - 时间轴展示商户全生命周期
3. ⭐⭐ **资产可视化展示** - 复用AssetVisual组件，Canvas画布展示
4. ⭐⭐ **招商信息面板** - 资产详情、政策、意向列表
5. ⭐ **快捷操作功能** - 快速创建意向
6. ⭐ **细粒度权限控制** - 区分图层查看、快捷操作权限（用户要求）

## 🎯 验收标准

### 功能完整性
- [x] 用户可选择楼层加载资产数据
- [x] 用户可切换4个图层（基础信息、招商规划、招商进度、经营状况）
- [x] 资产颜色随图层动态变化
  - 图层1（基础）：已租-绿、空置-蓝、预留-紫、维修-红
  - 图层2（规划）：零售-蓝、餐饮-橙、娱乐-紫、服务-绿、未规划-灰
  - 图层3（进度）：已签约-绿、意向-橙、洽谈-黄、待招商-蓝
  - 图层4（经营）：预留，全部显示灰色
- [x] 图例面板随图层动态更新
- [x] 点击资产显示招商信息面板
- [x] 右侧面板显示7阶段生命周期时间轴（资产维护、业态规划、招商执行、签约入驻、账单缴费、营运管理、到期处理）
- [x] 生命周期阶段状态正确显示（✓已完成 ▶进行中 ○待开始）
- [x] 快速创建意向功能（从生命周期时间轴或面板触发）
- [x] 细粒度权限控制（图层查看、快捷操作分别控制）

### 性能指标
- [x] 页面初始加载 < 2秒
- [x] 图层切换响应 < 0.5秒（无动画，立即切换）
- [x] 楼层切换响应 < 1秒
- [x] 支持100+资产无明显卡顿（60fps）

### 用户体验
- [x] 颜色区分清晰，易于识别
- [x] 交互流畅自然
- [x] 错误提示友好
- [x] 加载状态提示（骨架屏）

## 🔧 技术实现方案

### 1. 技术栈（已确认）
**前端：**
- Vue 3 + Composition API
- Element Plus 2.3.9
- Fabric.js 7.1.0（资产可视化）
- ~~ECharts 5.4.3~~（阶段2再使用）
- Pinia（状态管理）
- Axios

**后端：**
- Spring Boot 2.x
- MyBatis-Plus
- MySQL 8.0
- 无Redis缓存（实时查询）

### 2. 图层切换核心算法

**SQL动态颜色计算：**
```sql
SELECT
  a.id,
  a.shop_name as name,
  a.area,
  a.position as position_data,

  -- 图层颜色（根据layerType参数动态计算）
  CASE #{layerType}
    WHEN 'BASIC' THEN
      CASE a.status
        WHEN 'RENTED' THEN '#67C23A'
        WHEN 'RESERVED' THEN '#9B59B6'
        WHEN 'MAINTENANCE' THEN '#F56C6C'
        ELSE '#409EFF'
      END
    WHEN 'PLANNING' THEN
      CASE bt.dict_value
        WHEN 'RETAIL' THEN '#409EFF'
        WHEN 'FOOD' THEN '#E6A23C'
        WHEN 'ENTERTAINMENT' THEN '#9B59B6'
        WHEN 'SERVICE' THEN '#67C23A'
        ELSE '#DCDFE6'
      END
    WHEN 'PROGRESS' THEN
      CASE
        WHEN i.intention_status='CONVERTED' THEN '#67C23A'
        WHEN i.intention_status='ACTIVE' THEN '#E6A23C'
        WHEN (SELECT COUNT(*) FROM merchant_negotiation n
              WHERE n.asset_id = a.id AND n.deleted = 0) > 0 THEN '#F9C74F'
        ELSE '#409EFF'
      END
    ELSE '#DCDFE6'  -- 经营状况预留
  END as layer_color

FROM asset_shop a
LEFT JOIN sys_dict_data bt ON a.business_type_id = bt.dict_code AND bt.dict_type = 'business_type'
LEFT JOIN merchant_intention i ON a.id = i.asset_id AND i.deleted = 0
  AND i.intention_status IN ('ACTIVE', 'CONVERTED')
WHERE a.floor_id = #{floorId} AND a.deleted = 0
ORDER BY a.id
```

### 3. 生命周期阶段判断

**Java逻辑：**
```java
public String calculateCurrentLifecycleStage(AssetDetailDTO asset) {
    // 阶段4: 签约入驻（已转合同）
    if ("CONVERTED".equals(asset.getIntentionStatus())) {
        return "CONTRACT_SIGNED";
    }

    // 阶段3: 招商执行（有意向或洽谈记录）
    if ("ACTIVE".equals(asset.getIntentionStatus()) || asset.getNegotiationCount() > 0) {
        return "MERCHANT_EXECUTION";
    }

    // 阶段2: 业态规划（有业态且有政策）
    if (asset.getBusinessTypeId() != null && asset.getPolicyId() != null) {
        return "BUSINESS_PLANNING";
    }

    // 阶段1: 资产维护（有基本信息）
    if (asset.getStatus() != null && asset.getArea() != null) {
        return "ASSET_SETUP";
    }

    return "NOT_STARTED";
}
```

### 4. 细粒度权限控制方案

**权限定义（新增）：**
```sql
-- 权限编码定义
merchant:workbench:view          -- 查看工作台
merchant:workbench:layer:basic   -- 查看基础信息图层
merchant:workbench:layer:planning -- 查看招商规划图层
merchant:workbench:layer:progress -- 查看招商进度图层
merchant:workbench:layer:operation -- 查看经营状况图层
merchant:workbench:quick:intention -- 快速创建意向权限
```

**前端权限控制：**
```javascript
// 使用指令控制按钮显示
<el-tab-pane v-hasPermi="['merchant:workbench:layer:basic']" label="基础信息">
</el-tab-pane>

<el-button
  v-hasPermi="['merchant:workbench:quick:intention']"
  @click="quickCreateIntention"
>
  快速创建意向
</el-button>
```

**后端权限验证：**
```java
@PreAuthorize("hasAuthority('merchant:workbench:view')")
@GetMapping("/floor/{floorId}")
public Result<MerchantWorkbenchFloorVO> getFloorData(...) { ... }

@PreAuthorize("hasAuthority('merchant:workbench:quick:intention')")
@PostMapping("/intention/quick")
public Result<Void> quickCreateIntention(...) { ... }
```

### 5. 无缓存实时查询

**查询优化策略：**
- 添加必要索引（见索引优化方案）
- 控制LEFT JOIN数量（最多3个）
- 分步查询大量数据场景（>200资产）
- 前端防抖（切换图层时300ms防抖）

## 📊 技术约束

### 必须遵守
1. ✅ 使用现有技术栈，不引入新框架
2. ✅ 完整复用AssetVisual.vue组件
3. ✅ SQL单次查询 < 500ms
4. ✅ 前端兼容Chrome/Edge最新版
5. ✅ 支持1440px+桌面端（不考虑移动端）
6. ✅ 遵循现有代码规范（ESLint/Checkstyle）
7. ✅ 图层切换无动画（立即切换）
8. ✅ 阶段1不使用Redis缓存

### 禁止行为
1. ❌ 修改AssetVisual.vue核心逻辑
2. ❌ 引入ECharts（阶段2再用）
3. ❌ 使用复杂动画（避免性能问题）
4. ❌ 新增数据库表（使用现有表）
5. ❌ 跨域访问外部API

## 🗂️ 集成方案

### 路由集成
```javascript
// frontend/src/router/index.js
{
  path: '/merchant',
  component: Layout,
  meta: { title: '招商管理', icon: 'Shop' },
  children: [
    // ...existing routes
    {
      path: 'workbench',
      name: 'MerchantWorkbench',
      component: () => import('@/views/merchant/workbench/index.vue'),
      meta: {
        title: '招商工作台',
        icon: 'Monitor',
        requiresAuth: true,
        permissions: ['merchant:workbench:view']
      }
    }
  ]
}
```

### 菜单配置SQL
```sql
-- 找到招商管理父菜单ID
SELECT id FROM sys_menu WHERE menu_name = '招商管理';
-- 假设返回 parent_id = 1080

-- 插入招商工作台菜单
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component,
  is_frame, is_cache, menu_type, visible, status, perms, icon,
  create_time, update_time
) VALUES (
  2050, '招商工作台', 1080, 1, 'workbench', 'merchant/workbench/index',
  1, 0, 'C', '0', '0', 'merchant:workbench:view', 'monitor',
  NOW(), NOW()
);

-- 插入细粒度权限（按钮级）
INSERT INTO sys_menu VALUES (2051, '图层-基础信息', 2050, 1, '#', '', 1, 0, 'F', '0', '0', 'merchant:workbench:layer:basic', '#', NOW(), NOW());
INSERT INTO sys_menu VALUES (2052, '图层-招商规划', 2050, 2, '#', '', 1, 0, 'F', '0', '0', 'merchant:workbench:layer:planning', '#', NOW(), NOW());
INSERT INTO sys_menu VALUES (2053, '图层-招商进度', 2050, 3, '#', '', 1, 0, 'F', '0', '0', 'merchant:workbench:layer:progress', '#', NOW(), NOW());
INSERT INTO sys_menu VALUES (2054, '图层-经营状况', 2050, 4, '#', '', 1, 0, 'F', '0', '0', 'merchant:workbench:layer:operation', '#', NOW(), NOW());
INSERT INTO sys_menu VALUES (2055, '快速创建意向', 2050, 5, '#', '', 1, 0, 'F', '0', '0', 'merchant:workbench:quick:intention', '#', NOW(), NOW());
```

### API接口规范
```
GET  /api/merchant/workbench/floor/{floorId}?layerType=PROGRESS
     - 获取楼层资产数据（带图层颜色）
     - 权限: merchant:workbench:view + merchant:workbench:layer:{layerType}

GET  /api/merchant/workbench/asset/{assetId}
     - 获取资产详细信息
     - 权限: merchant:workbench:view

GET  /api/merchant/workbench/lifecycle/{assetId}
     - 获取资产生命周期数据
     - 权限: merchant:workbench:view

POST /api/merchant/workbench/intention/quick
     - 快速创建意向
     - 权限: merchant:workbench:quick:intention
     - 请求体: { assetId, merchantId, proposedRent, intentionDate }
```

## 📁 关键文件清单（阶段1）

### 后端新增文件（14个）
```
backend/src/main/java/com/mallmanagesystem/
├── controller/
│   └── MerchantWorkbenchController.java          -- 工作台控制器
├── service/
│   ├── IMerchantWorkbenchService.java            -- 工作台服务接口
│   └── impl/
│       └── MerchantWorkbenchServiceImpl.java     -- 工作台服务实现
├── mapper/
│   └── MerchantWorkbenchMapper.java              -- Mapper接口
├── vo/
│   ├── MerchantWorkbenchFloorVO.java             -- 楼层数据VO
│   ├── AssetLayerVO.java                         -- 图层资产VO（含layer_color）
│   ├── AssetLifecycleVO.java                     -- 生命周期VO
│   ├── LifecycleStageVO.java                     -- 生命周期阶段VO
│   └── AssetMerchantDetailVO.java                -- 资产详情VO
├── dto/
│   └── QuickIntentionDTO.java                    -- 快速创建意向DTO
└── enums/
    ├── LayerTypeEnum.java                        -- 图层类型枚举
    └── LifecycleStageEnum.java                   -- 生命周期阶段枚举

backend/src/main/resources/
└── mapper/
    └── MerchantWorkbenchMapper.xml               -- 核心SQL（动态图层查询）
```

### 前端新增文件（10个）
```
frontend/src/
├── views/merchant/workbench/
│   ├── index.vue                                 -- 主页面（三栏布局）
│   └── components/
│       ├── LayerToolbar.vue                      -- 图层切换工具栏
│       ├── LegendPanel.vue                       -- 动态图例面板
│       ├── MerchantPanel.vue                     -- 招商信息面板
│       ├── LifecycleTimeline.vue                 -- 生命周期时间轴
│       └── QuickIntentionForm.vue                -- 快速创建意向表单
├── api/merchant/
│   └── workbench.js                              -- API接口封装
├── config/
│   └── merchantWorkbench.js                      -- 配置常量（图层、颜色、生命周期）
└── stores/modules/
    └── merchantWorkbench.js                      -- Pinia状态管理
```

### 数据库SQL（2个）
```
database/sql/
├── 50_merchant_workbench_menu.sql                -- 菜单和权限配置
└── 51_merchant_workbench_indexes.sql             -- 索引优化
```

### 需修改文件（1个）
```
frontend/src/router/index.js                      -- 添加工作台路由
```

### 复用文件（1个）
```
frontend/src/views/asset/components/AssetVisual.vue  -- 完整复用
```

## 🗄️ 数据库变更

### 无需新增表
使用现有表即可：
- `asset_shop` - 资产信息
- `merchant_intention` - 意向关联
- `merchant_policy` - 招商政策
- `merchant_negotiation` - 洽谈记录
- `merchant_info` - 商户信息
- `merchant_brand` - 品牌信息
- `sys_dict_data` - 业态字典

### 索引优化（必须）
```sql
-- 意向表索引（图层3招商进度查询优化）
ALTER TABLE merchant_intention
ADD INDEX idx_asset_status_del (asset_id, intention_status, deleted);

-- 洽谈记录索引（图层3洽谈计数优化）
ALTER TABLE merchant_negotiation
ADD INDEX idx_asset_del (asset_id, deleted);

-- 商户信息索引（关联查询优化）
ALTER TABLE merchant_info
ADD INDEX idx_brand (brand_id);

-- 招商政策索引（业态查询优化）
ALTER TABLE merchant_policy
ADD INDEX idx_business_type_status (business_type_id, status, deleted);
```

## 📅 实施阶段（阶段1详细任务）

### 前端任务分解（10天）
| 任务 | 天数 | 优先级 | 依赖 |
|------|------|--------|------|
| 1. 配置常量定义 | 0.5 | P0 | 无 |
| 2. Pinia状态管理 | 0.5 | P0 | 任务1 |
| 3. API接口封装 | 1 | P0 | 任务1 |
| 4. 主页面布局 | 1 | P0 | 无 |
| 5. 图层切换工具栏 | 2 | P0 | 任务1,2 |
| 6. 动态图例面板 | 1.5 | P0 | 任务1,5 |
| 7. 集成AssetVisual | 1 | P0 | 任务3,5 |
| 8. 生命周期时间轴 | 2 | P0 | 任务1,3 |
| 9. 招商信息面板 | 2 | P1 | 任务3,8 |
| 10. 快速创建意向表单 | 1.5 | P1 | 任务3 |
| 11. 路由和权限配置 | 1 | P1 | 任务4 |

### 后端任务分解（8天）
| 任务 | 天数 | 优先级 | 依赖 |
|------|------|--------|------|
| 1. 枚举类定义 | 0.5 | P0 | 无 |
| 2. VO/DTO定义 | 1 | P0 | 任务1 |
| 3. Mapper接口和XML | 3 | P0 | 任务2 |
| 4. Service层实现 | 2 | P0 | 任务3 |
| 5. Controller层实现 | 1 | P0 | 任务4 |
| 6. 单元测试 | 1 | P1 | 任务3,4 |
| 7. 索引优化SQL | 0.5 | P1 | 任务3 |
| 8. 菜单权限SQL | 0.5 | P1 | 无 |

### 并行开发建议
- **第1-2天**: 前端任务1-4 并行 后端任务1-2
- **第3-5天**: 前端任务5-7 并行 后端任务3-4（核心开发期）
- **第6-8天**: 前端任务8-9 并行 后端任务5-6
- **第9-10天**: 前端任务10-11 并行 后端任务7-8

## ✅ 共识确认

### 已确认的关键决策
1. ✅ **细粒度权限控制** - 区分图层查看和快捷操作权限（增加2-3天开发）
2. ✅ **无缓存策略** - 阶段1实时查询，确保数据实时性
3. ✅ **无过渡动画** - 图层切换立即响应，性能优先
4. ✅ **阶段2实现统计图表** - 优先完成核心功能

### 已解决的技术方案
1. ✅ 图层颜色通过后端动态SQL计算返回
2. ✅ 生命周期阶段基于数据状态自动判断
3. ✅ 复用AssetVisual.vue，传入增强数据
4. ✅ 快速创建意向从生命周期时间轴触发

### 风险与应对
| 风险 | 概率 | 影响 | 应对措施 |
|------|------|------|---------|
| SQL查询性能慢 | 中 | 高 | 索引优化+分步查询 |
| Canvas渲染卡顿 | 低 | 中 | 分批渲染+Fabric缓存 |
| 权限控制复杂度 | 中 | 中 | 使用现有权限框架 |
| 开发时间延长 | 中 | 中 | 细粒度权限增加2-3天 |

**预计交付时间：阶段1共18天（前端10天+后端8天，考虑并行约12-14工作日）**

---

## 🎯 准备进入下一阶段

**所有不确定性已解决，共识已达成，准备进入Architect（架构设计）阶段。**
