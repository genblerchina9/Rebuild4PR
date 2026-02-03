# 对齐文档 - 招商工作台可视化

## 📋 任务概述

创建一个招商工作台页面，通过图层切换和生命周期管理实现招商全流程可视化。

## 🎯 核心需求理解

### 原始需求
根据实现计划，需要构建一个包含以下核心功能的招商工作台：
1. **4图层切换系统** - 基础信息/招商规划/招商进度/经营状况
2. **7阶段生命周期可视化** - 资产维护→业态规划→招商执行→签约入驻→账单→营运→到期
3. **资产可视化展示** - 复用现有AssetVisual.vue组件
4. **招商信息面板** - 显示资产详情、政策、意向列表
5. **快捷操作** - 快速创建意向、洽谈记录
6. **数据统计** - 签约率、出租率、业态分布等图表

### 任务边界确认

**包含范围：**
- ✅ 前端页面完整开发（Vue3 + Element Plus + Fabric.js + ECharts）
- ✅ 后端API接口开发（Spring Boot + MyBatis）
- ✅ 核心动态SQL实现（图层查询、生命周期计算）
- ✅ 数据库索引优化建议
- ✅ 菜单配置SQL
- ✅ 路由配置

**不包含范围：**
- ❌ 经营状况图层的具体实现（预留接口，显示灰色）
- ❌ 账单缴费、营运管理、到期处理的完整业务逻辑（生命周期展示）
- ❌ POS系统对接
- ❌ 移动端适配（仅保证1440px+桌面端）
- ❌ 权限控制细化（使用现有权限系统）

## 📚 项目上下文分析

### 1. 现有技术栈
**前端：**
- Vue 3 (Composition API)
- Element Plus 2.3.9
- Fabric.js 7.1.0（已在AssetVisual.vue中使用）
- ECharts（需要安装）
- Pinia（状态管理）
- Axios

**后端：**
- Spring Boot 2.x
- MyBatis-Plus
- MySQL 8.0
- Redis（已配置，可用于缓存）

### 2. 现有数据模型理解

**核心表关联关系：**
```
asset_shop (资产铺位表)
  ├─ business_type_id → sys_dict_data (业态字典)
  ├─ status (资产状态: AVAILABLE/RENTED/RESERVED/MAINTENANCE)
  └─ position_data (Canvas坐标数据，JSON格式)

merchant_intention (意向管理表)
  ├─ asset_id → asset_shop.id
  ├─ merchant_id → merchant_info.id
  └─ intention_status (ACTIVE/EXPIRED/CANCELLED/CONVERTED)

merchant_policy (招商政策表)
  └─ business_type_id → sys_dict_data (按业态定制政策)

merchant_negotiation (洽谈记录表)
  └─ merchant_id → merchant_info.id

merchant_info (商户信息表)
  └─ brand_id → merchant_brand.id
```

**关键字段：**
- `asset_shop.status`: 资产状态（用于图层1基础信息）
- `asset_shop.business_type_id`: 业态类型（用于图层2招商规划）
- `merchant_intention.intention_status`: 意向状态（用于图层3招商进度）
- `merchant_intention.asset_id`: 意向与资产的关联

### 3. 现有代码模式分析

**AssetVisual.vue组件分析：**
- 已实现完整的Canvas编辑功能（绘制、拖拽、缩放）
- 使用Fabric.js 7.1.0管理图形对象
- 支持楼层切换和资产数据动态加载
- 具备asset-select事件触发机制
- **可复用方式**：传入增强的资产数据（包含layer_color字段），监听事件即可

**路由模式：**
- 使用动态路由（asyncRoutes）
- Layout组件作为父容器
- 菜单配置在数据库中（sys_menu表）

**API模式：**
- RESTful风格
- 统一返回格式（Result<T>）
- Mapper.xml实现复杂SQL

### 4. 业务域理解

**招商业务流程：**
```
1. 资产维护阶段
   - 录入资产基本信息
   - 确定业态分类

2. 业态规划阶段
   - 制定招商政策
   - 设定租金标准

3. 招商执行阶段
   - 创建招商计划
   - 分配招商任务
   - 洽谈商户
   - 达成意向

4. 签约入驻阶段
   - 意向转合同
   - 签署正式协议

5. 账单缴费阶段
   - 生成租金账单
   - 跟踪缴费情况

6. 营运管理阶段
   - 进场装修
   - 开业运营

7. 到期处理阶段
   - 合约续签
   - 商户退场
```

## 🔍 疑问澄清

### 已解决问题（基于现有项目内容）

**Q1: 图层切换时资产颜色如何确定？**
- A: 通过后端动态SQL，根据layerType参数生成不同的颜色逻辑
- 颜色值在SQL中计算后返回到前端（layer_color字段）

**Q2: 生命周期阶段如何判断当前状态？**
- A: 基于数据库现有字段自动计算：
  - 阶段1（资产维护）: asset.status IS NOT NULL
  - 阶段2（业态规划）: asset.business_type_id IS NOT NULL
  - 阶段3（招商执行）: merchant_intention.intention_status = 'ACTIVE'
  - 阶段4（签约入驻）: merchant_intention.intention_status = 'CONVERTED'
  - 阶段5-7: 暂时显示为待开始

**Q3: 如何复用AssetVisual.vue组件？**
- A: AssetVisual.vue接收assets属性，每个asset包含：
  - id, name, area, position_data（原有字段）
  - **layer_color**（新增字段，用于图层着色）
  - 前端无需修改AssetVisual.vue核心逻辑，只需传入增强数据

**Q4: 快速创建意向的触发点在哪里？**
- A: 两个入口：
  1. 生命周期时间轴的"进行中"阶段点击
  2. 右侧招商面板的快捷操作按钮

**Q5: 统计数据如何计算？**
- A: 后端SQL聚合查询：
  - 签约率 = (已签约资产数 / 总资产数) * 100
  - 出租率 = (已出租资产数 / 总资产数) * 100
  - 业态分布 = GROUP BY business_type_id

### 待人工确认问题

**Q6: 是否需要权限控制？**
- 选项A: 使用现有权限系统，添加菜单权限即可（推荐）
- 选项B: 新增细粒度权限（图层查看、快捷操作等）

**Q7: 数据缓存策略？**
- 选项A: 不使用缓存，每次实时查询（适用于数据频繁变更）
- 选项B: Redis缓存楼层数据5分钟（提升性能，阶段3优化）

**Q8: 图层切换动画效果？**
- 选项A: 无动画，立即切换（性能优先）
- 选项B: 添加颜色渐变过渡（体验优先，300ms过渡）

**Q9: 移动端支持？**
- 选项A: 仅支持1440px+桌面端（按计划执行）
- 选项B: 增加响应式适配（需额外2-3天）

## ✅ 技术实现方案

### 1. 图层切换系统

**前端实现：**
```javascript
// merchantWorkbench.js 配置文件
export const LAYER_TYPES = {
  BASIC: 'BASIC',           // 基础信息
  PLANNING: 'PLANNING',     // 招商规划
  PROGRESS: 'PROGRESS',     // 招商进度
  OPERATION: 'OPERATION'    // 经营状况（预留）
}

export const COLOR_SCHEMES = {
  BASIC: {
    RENTED: '#67C23A',       // 已出租-绿色
    AVAILABLE: '#409EFF',    // 空置-蓝色
    RESERVED: '#9B59B6',     // 预留-紫色
    MAINTENANCE: '#F56C6C'   // 维修-红色
  },
  PLANNING: {
    RETAIL: '#409EFF',       // 零售-蓝色
    FOOD: '#E6A23C',         // 餐饮-橙色
    ENTERTAINMENT: '#9B59B6', // 娱乐-紫色
    SERVICE: '#67C23A',      // 服务-绿色
    NONE: '#DCDFE6'          // 未规划-灰色
  },
  PROGRESS: {
    CONVERTED: '#67C23A',    // 已签约-绿色
    ACTIVE: '#E6A23C',       // 意向中-橙色
    NEGOTIATING: '#F9C74F',  // 洽谈中-黄色
    VACANT: '#409EFF'        // 待招商-蓝色
  }
}
```

**后端动态SQL：**
```xml
<select id="selectFloorAssetsWithLayer">
  SELECT
    a.id,
    a.shop_name as name,
    a.area,
    a.position as position_data,
    a.status,
    a.business_type_id,

    <!-- 图层颜色动态计算 -->
    <choose>
      <when test="layerType == 'BASIC'">
        CASE a.status
          WHEN 'RENTED' THEN '#67C23A'
          WHEN 'RESERVED' THEN '#9B59B6'
          WHEN 'MAINTENANCE' THEN '#F56C6C'
          ELSE '#409EFF'
        END
      </when>
      <when test="layerType == 'PLANNING'">
        CASE bt.dict_value
          WHEN 'RETAIL' THEN '#409EFF'
          WHEN 'FOOD' THEN '#E6A23C'
          WHEN 'ENTERTAINMENT' THEN '#9B59B6'
          WHEN 'SERVICE' THEN '#67C23A'
          ELSE '#DCDFE6'
        END
      </when>
      <when test="layerType == 'PROGRESS'">
        CASE
          WHEN i.intention_status='CONVERTED' THEN '#67C23A'
          WHEN i.intention_status='ACTIVE' THEN '#E6A23C'
          WHEN n.negotiation_count > 0 THEN '#F9C74F'
          ELSE '#409EFF'
        END
      </when>
      <otherwise>
        '#DCDFE6'
      </otherwise>
    </choose>
    as layer_color

  FROM asset_shop a
  LEFT JOIN sys_dict_data bt ON a.business_type_id = bt.dict_code
  LEFT JOIN merchant_intention i ON a.id = i.asset_id AND i.deleted = 0
  LEFT JOIN (
    SELECT asset_id, COUNT(*) as negotiation_count
    FROM merchant_negotiation
    WHERE deleted = 0
    GROUP BY asset_id
  ) n ON a.id = n.asset_id
  WHERE a.floor_id = #{floorId} AND a.deleted = 0
</select>
```

### 2. 生命周期时间轴

**阶段判断逻辑：**
```java
public String calculateLifecycleStage(AssetMerchantDetailVO detail) {
    // 阶段7: 到期处理（预留）
    // 阶段6: 营运管理（预留）
    // 阶段5: 账单缴费（预留）

    // 阶段4: 签约入驻
    if ("CONVERTED".equals(detail.getIntentionStatus())) {
        return "CONTRACT_SIGNED";
    }

    // 阶段3: 招商执行
    if ("ACTIVE".equals(detail.getIntentionStatus()) || detail.getNegotiationCount() > 0) {
        return "MERCHANT_EXECUTION";
    }

    // 阶段2: 业态规划
    if (detail.getBusinessTypeId() != null && detail.getPolicyExists()) {
        return "BUSINESS_PLANNING";
    }

    // 阶段1: 资产维护
    if (detail.getStatus() != null) {
        return "ASSET_SETUP";
    }

    return "NOT_STARTED";
}
```

### 3. 组件复用策略

**AssetVisual.vue复用：**
- 保持原组件不变
- 传入增强数据：`{ ...asset, layer_color: '#67C23A' }`
- 内部根据layer_color着色

**新建工作台组件：**
- `workbench/index.vue` - 主页面（三栏布局）
- `workbench/components/LayerToolbar.vue` - 图层切换工具栏
- `workbench/components/LegendPanel.vue` - 动态图例面板
- `workbench/components/LifecycleTimeline.vue` - 生命周期时间轴
- `workbench/components/MerchantPanel.vue` - 招商信息面板

## 📊 验收标准

### 功能验收
- [ ] 可正常切换4个图层，资产颜色立即更新
- [ ] 图层1按资产状态着色（已租-绿、空置-蓝、预留-紫、维修-红）
- [ ] 图层2按业态着色（零售-蓝、餐饮-橙、娱乐-紫、服务-绿）
- [ ] 图层3按招商进度着色（已签约-绿、意向-橙、洽谈-黄、待招商-蓝）
- [ ] 生命周期时间轴正确显示7个阶段及状态（✓▶○）
- [ ] 点击资产显示招商信息面板
- [ ] 快速创建意向功能正常

### 性能验收
- [ ] 页面初始加载 < 2秒
- [ ] 图层切换响应 < 0.5秒
- [ ] 支持100+资产无明显卡顿

### 代码质量验收
- [ ] 遵循现有代码规范和风格
- [ ] 组件职责单一清晰
- [ ] SQL性能优化（索引）
- [ ] 无安全漏洞（SQL注入等）

## 📅 实施阶段划分

### 阶段1: 图层切换核心功能（优先）
- 前端：10天
- 后端：8天
- 核心交付物：4图层切换 + 生命周期时间轴

### 阶段2: 数据统计与快捷操作
- 前端：5天
- 后端：3天
- 核心交付物：统计图表 + 快速创建意向

### 阶段3: 性能优化与体验提升
- 优化：5天
- 核心交付物：SQL优化 + Canvas渲染优化 + 用户体验提升

## 🔧 技术约束

1. **必须使用现有技术栈**，不引入新框架
2. **必须复用AssetVisual.vue**，避免重复开发
3. **SQL性能要求**：单次查询 < 500ms
4. **前端兼容性**：Chrome/Edge最新版
5. **响应式要求**：1440px+ 桌面端
6. **代码规范**：遵循项目现有ESLint/Checkstyle配置

## 📝 集成方案

### 前端路由集成
```javascript
// router/index.js
{
  path: '/merchant/workbench',
  component: Layout,
  children: [
    {
      path: '',
      name: 'MerchantWorkbench',
      component: () => import('@/views/merchant/workbench/index.vue'),
      meta: { title: '招商工作台', icon: 'Monitor' }
    }
  ]
}
```

### 菜单配置SQL
```sql
INSERT INTO sys_menu (menu_name, parent_id, path, component, menu_type, icon, sort_order)
VALUES ('招商工作台', [merchant_parent_id], 'workbench', 'merchant/workbench/index', 'C', 'Monitor', 1);
```

### API接口规范
- `GET /api/merchant/workbench/floor/{floorId}?layerType=PROGRESS`
- `GET /api/merchant/workbench/asset/{assetId}`
- `GET /api/merchant/workbench/lifecycle/{assetId}`
- `POST /api/merchant/workbench/intention/quick`

## ✅ 最终共识

所有不确定性已通过项目分析解决，待人工确认的问题（Q6-Q9）建议采用以下默认方案：
- **Q6权限**: 使用现有权限系统（选项A）
- **Q7缓存**: 阶段1不使用缓存，阶段3优化时再引入（选项A）
- **Q8动画**: 立即切换，无过渡动画（选项A，性能优先）
- **Q9移动端**: 仅支持1440px+桌面端（选项A，按计划执行）

**如需调整以上默认方案，请告知，否则将按此执行。**
