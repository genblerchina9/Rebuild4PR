# 原子任务拆分 - 招商工作台可视化

## 📋 任务依赖关系图

```mermaid
graph TD
    %% 基础配置任务
    T1[T1: 枚举类定义] --> T2[T2: VO/DTO定义]
    T1 --> T3[T3: 前端配置常量]

    %% 后端核心开发
    T2 --> T4[T4: Mapper XML核心SQL]
    T4 --> T5[T5: Service层实现]
    T5 --> T6[T6: Controller层实现]

    %% 前端核心开发
    T3 --> T7[T7: Pinia状态管理]
    T3 --> T8[T8: API接口封装]
    T7 --> T9[T9: 图层工具栏组件]
    T8 --> T9
    T9 --> T10[T10: 动态图例组件]
    T8 --> T11[T11: 集成AssetVisual]

    %% 生命周期相关
    T5 --> T12[T12: 生命周期时间轴组件]
    T8 --> T12
    T12 --> T13[T13: 招商信息面板]

    %% 快捷操作
    T6 --> T14[T14: 快速创建意向表单]
    T8 --> T14

    %% 主页面集成
    T10 --> T15[T15: 主页面布局集成]
    T11 --> T15
    T13 --> T15
    T15 --> T16[T16: 路由和权限配置]

    %% 数据库和测试
    T4 --> T17[T17: 数据库索引优化]
    T4 --> T18[T18: 菜单权限SQL]
    T6 --> T19[T19: 后端单元测试]

    %% 最终验收
    T16 --> T20[T20: 集成测试和验收]
    T19 --> T20

    style T1 fill:#E6A23C
    style T4 fill:#F56C6C
    style T5 fill:#F56C6C
    style T9 fill:#409EFF
    style T12 fill:#409EFF
    style T15 fill:#409EFF
    style T20 fill:#67C23A
```

---

## 🎯 原子任务清单（按优先级排序）

### 📦 阶段1: 基础框架搭建（第1-2天）

#### T1: 后端枚举类定义 ⭐ P0
**输入契约：**
- 无前置依赖

**输出契约：**
- `LayerTypeEnum.java` - 图层类型枚举（BASIC/PLANNING/PROGRESS/OPERATION）
- `LifecycleStageEnum.java` - 生命周期阶段枚举（7个阶段）

**实现约束：**
- 使用Lombok的@Getter注解
- 每个枚举包含code、description、order字段
- 添加静态方法getByCode()

**验收标准：**
- [ ] 编译通过
- [ ] 包含所有4个图层类型
- [ ] 包含所有7个生命周期阶段
- [ ] 枚举值与前端配置文件一致

**文件路径：**
```
backend/src/main/java/com/mallmanagesystem/enums/
├── LayerTypeEnum.java
└── LifecycleStageEnum.java
```

---

#### T2: 后端VO/DTO定义 ⭐ P0
**输入契约：**
- 依赖T1（枚举类）

**输出契约：**
- `MerchantWorkbenchFloorVO.java` - 楼层数据VO
- `AssetLayerVO.java` - 图层资产VO（含layer_color字段）
- `AssetMerchantDetailVO.java` - 资产详情VO
- `AssetLifecycleVO.java` - 生命周期VO
- `LifecycleStageVO.java` - 生命周期阶段VO
- `QuickIntentionDTO.java` - 快速创建意向DTO

**实现约束：**
- 使用@Data、@Builder注解
- DTO使用@NotNull等校验注解
- 字段命名遵循驼峰规范
- 添加JavaDoc注释

**验收标准：**
- [ ] 所有VO/DTO编译通过
- [ ] AssetLayerVO包含layerColor字段
- [ ] QuickIntentionDTO包含校验注解
- [ ] 字段类型与数据库一致

**文件路径：**
```
backend/src/main/java/com/mallmanagesystem/
├── vo/
│   ├── MerchantWorkbenchFloorVO.java
│   ├── AssetLayerVO.java
│   ├── AssetMerchantDetailVO.java
│   ├── AssetLifecycleVO.java
│   └── LifecycleStageVO.java
└── dto/
    └── QuickIntentionDTO.java
```

---

#### T3: 前端配置常量定义 ⭐ P0
**输入契约：**
- 无前置依赖

**输出契约：**
- `merchantWorkbench.js` - 配置文件，包含：
  - LAYER_TYPES（图层类型枚举）
  - LAYER_CONFIG（图层配置数组，含颜色映射）
  - LIFECYCLE_STAGES（生命周期阶段配置）

**实现约束：**
- 使用ES6 export语法
- 颜色值与后端SQL保持一致
- 添加详细注释

**验收标准：**
- [ ] 导出3个常量对象
- [ ] 颜色值与设计文档一致
- [ ] 包含4个图层配置
- [ ] 包含7个生命周期阶段

**文件路径：**
```
frontend/src/config/merchantWorkbench.js
```

**示例代码片段：**
```javascript
export const LAYER_CONFIG = [
  {
    type: 'PROGRESS',
    label: '招商进度',
    permission: 'merchant:workbench:layer:progress',
    colors: {
      CONVERTED: { color: '#67C23A', label: '已签约' },
      ACTIVE: { color: '#E6A23C', label: '意向中' },
      NEGOTIATING: { color: '#F9C74F', label: '洽谈中' },
      VACANT: { color: '#409EFF', label: '待招商' }
    }
  }
  // ...其他图层
]
```

---

### 🔧 阶段2: 后端核心开发（第3-5天）

#### T4: Mapper XML核心SQL ⭐⭐⭐ P0（最关键）
**输入契约：**
- 依赖T2（VO定义）
- 数据库表已存在（asset_shop, merchant_intention等）

**输出契约：**
- `MerchantWorkbenchMapper.java` - Mapper接口
- `MerchantWorkbenchMapper.xml` - 核心SQL：
  - `selectFloorAssetsWithLayer` - 动态图层查询（CASE WHEN）
  - `selectAssetDetailById` - 资产详情查询
  - `selectLifecycleDataById` - 生命周期数据查询

**实现约束：**
- 使用MyBatis动态SQL（`<choose>` `<when>`）
- LEFT JOIN不超过4个
- 添加索引提示（USE INDEX）
- SQL格式化工整，添加注释

**验收标准：**
- [ ] selectFloorAssetsWithLayer正确返回layerColor字段
- [ ] 图层1-3颜色计算逻辑正确
- [ ] 查询性能 < 500ms（100资产）
- [ ] 无SQL注入风险

**文件路径：**
```
backend/src/main/java/com/mallmanagesystem/mapper/MerchantWorkbenchMapper.java
backend/src/main/resources/mapper/MerchantWorkbenchMapper.xml
```

**关键SQL片段：**
```xml
<select id="selectFloorAssetsWithLayer">
  SELECT
    a.id,
    a.shop_name as name,
    a.position as position_data,

    <!-- 图层颜色动态计算 -->
    <choose>
      <when test="layerType == 'PROGRESS'">
        CASE
          WHEN i.intention_status = 'CONVERTED' THEN '#67C23A'
          WHEN i.intention_status = 'ACTIVE' THEN '#E6A23C'
          WHEN n.negotiation_count > 0 THEN '#F9C74F'
          ELSE '#409EFF'
        END
      </when>
      <!-- 其他图层... -->
    </choose>
    as layerColor

  FROM asset_shop a
  LEFT JOIN merchant_intention i ...
  WHERE a.floor_id = #{floorId}
</select>
```

---

#### T5: Service层实现 ⭐⭐ P0
**输入契约：**
- 依赖T4（Mapper接口和SQL）

**输出契约：**
- `IMerchantWorkbenchService.java` - 服务接口
- `MerchantWorkbenchServiceImpl.java` - 服务实现：
  - `getFloorDataByLayer()` - 获取楼层数据
  - `getAssetDetail()` - 获取资产详情
  - `getLifecycleData()` - 获取生命周期数据
  - `calculateCurrentStage()` - 计算当前阶段（私有方法）
  - `quickCreateIntention()` - 快速创建意向

**实现约束：**
- 使用@Service注解
- calculateCurrentStage()实现阶段判断逻辑
- quickCreateIntention()添加@Transactional
- 添加日志记录（@Slf4j）

**验收标准：**
- [ ] 所有public方法实现完整
- [ ] 生命周期阶段判断逻辑正确
- [ ] 统计数据计算准确
- [ ] 事务注解正确

**文件路径：**
```
backend/src/main/java/com/mallmanagesystem/service/
├── IMerchantWorkbenchService.java
└── impl/
    └── MerchantWorkbenchServiceImpl.java
```

**关键方法示例：**
```java
private String calculateCurrentStage(AssetMerchantDetailVO detail) {
    if ("CONVERTED".equals(detail.getIntentionStatus())) {
        return "CONTRACT_SIGNED";
    }
    if ("ACTIVE".equals(detail.getIntentionStatus()) ||
        detail.getNegotiationCount() > 0) {
        return "MERCHANT_EXECUTION";
    }
    // ...
}
```

---

#### T6: Controller层实现 ⭐ P0
**输入契约：**
- 依赖T5（Service层）

**输出契约：**
- `MerchantWorkbenchController.java` - 控制器，包含：
  - `GET /floor/{floorId}` - 获取楼层数据
  - `GET /asset/{assetId}` - 获取资产详情
  - `GET /lifecycle/{assetId}` - 获取生命周期
  - `POST /intention/quick` - 快速创建意向

**实现约束：**
- 使用@RestController和@RequestMapping
- 添加@PreAuthorize权限验证
- 图层查看需动态验证权限
- 统一返回Result<T>

**验收标准：**
- [ ] 所有接口可正常访问
- [ ] 权限验证生效
- [ ] 参数校验正确
- [ ] 错误处理完善

**文件路径：**
```
backend/src/main/java/com/mallmanagesystem/controller/MerchantWorkbenchController.java
```

**权限验证示例：**
```java
@GetMapping("/floor/{floorId}")
public Result<MerchantWorkbenchFloorVO> getFloorData(
    @PathVariable Long floorId,
    @RequestParam String layerType
) {
    // 动态权限验证
    String permission = "merchant:workbench:layer:" + layerType.toLowerCase();
    if (!SecurityUtils.hasAuthority(permission)) {
        return Result.error("无权查看该图层");
    }
    // ...
}
```

---

### 🎨 阶段3: 前端核心组件（第3-6天）

#### T7: Pinia状态管理 ⭐ P0
**输入契约：**
- 依赖T3（配置常量）

**输出契约：**
- `stores/modules/merchantWorkbench.js` - Pinia store，包含：
  - state: currentFloorId, currentLayerType, selectedAssetId等
  - actions: switchLayer(), loadFloorAssets(), selectAsset()

**实现约束：**
- 使用Composition API风格
- actions异步方法使用async/await
- 添加loading状态管理
- 添加错误处理

**验收标准：**
- [ ] store可正常导入使用
- [ ] switchLayer()触发数据加载
- [ ] 状态变化触发组件响应式更新
- [ ] 无内存泄漏

**文件路径：**
```
frontend/src/stores/modules/merchantWorkbench.js
```

---

#### T8: API接口封装 ⭐ P0
**输入契约：**
- 依赖T3（配置常量）
- 后端API已部署

**输出契约：**
- `api/merchant/workbench.js` - API接口函数：
  - `getFloorDataByLayer()`
  - `getAssetDetail()`
  - `getLifecycleData()`
  - `quickCreateIntention()`

**实现约束：**
- 使用项目现有的request工具
- 统一错误处理
- 添加JSDoc注释

**验收标准：**
- [ ] 所有接口函数导出
- [ ] 请求参数格式正确
- [ ] 错误处理完善
- [ ] 可正常调用后端API

**文件路径：**
```
frontend/src/api/merchant/workbench.js
```

---

#### T9: 图层工具栏组件 ⭐⭐ P0
**输入契约：**
- 依赖T3（配置常量）
- 依赖T7（Pinia store）
- 依赖T8（API接口）

**输出契约：**
- `components/LayerToolbar.vue` - 工具栏组件，功能：
  - 楼层选择下拉框
  - 图层Tab切换（4个图层）
  - 全屏按钮
  - 权限控制（v-hasPermi）

**实现约束：**
- 使用Element Plus的Tabs组件
- 图层切换调用store.switchLayer()
- 动态显示有权限的图层
- 添加切换防抖（300ms）

**验收标准：**
- [ ] 楼层选择正常工作
- [ ] 图层切换触发数据加载
- [ ] 无权限图层不显示
- [ ] 防抖生效

**文件路径：**
```
frontend/src/views/merchant/workbench/components/LayerToolbar.vue
```

**组件结构：**
```vue
<template>
  <div class="layer-toolbar">
    <el-select v-model="currentFloor">...</el-select>
    <el-tabs v-model="currentLayer" @tab-change="handleLayerChange">
      <el-tab-pane
        v-for="layer in visibleLayers"
        :key="layer.type"
        :label="layer.label"
        :name="layer.type"
        v-hasPermi="[layer.permission]"
      />
    </el-tabs>
  </div>
</template>
```

---

#### T10: 动态图例组件 ⭐ P0
**输入契约：**
- 依赖T3（配置常量）
- 依赖T9（当前图层状态）

**输出契约：**
- `components/LegendPanel.vue` - 图例面板，功能：
  - 根据currentLayerType动态显示图例
  - 显示统计数量（如"已签约: 12"）
  - 颜色块 + 文字标签

**实现约束：**
- 使用computed动态计算图例列表
- 从LAYER_CONFIG读取颜色配置
- 响应式更新

**验收标准：**
- [ ] 图层切换时图例立即更新
- [ ] 颜色与Canvas一致
- [ ] 统计数量准确
- [ ] 布局美观

**文件路径：**
```
frontend/src/views/merchant/workbench/components/LegendPanel.vue
```

---

#### T11: 集成AssetVisual组件 ⭐⭐ P0
**输入契约：**
- 依赖T8（API接口）
- 依赖T7（Pinia store）
- AssetVisual.vue已存在

**输出契约：**
- 在主页面中集成AssetVisual组件
- 传入增强的assets数据（包含layerColor）
- 监听asset-select事件

**实现约束：**
- 不修改AssetVisual.vue源码
- assets数据从store获取
- 点击资产调用store.selectAsset()

**验收标准：**
- [ ] AssetVisual正确渲染资产
- [ ] 资产颜色与图层一致
- [ ] 点击资产触发右侧面板显示
- [ ] Canvas操作流畅

**集成代码示例：**
```vue
<AssetVisual
  :assets="enhancedAssets"
  @asset-select="handleAssetSelect"
/>

<script setup>
const enhancedAssets = computed(() =>
  store.floorAssets.map(asset => ({
    ...asset,
    fill: asset.layerColor  // 映射颜色字段
  }))
)

const handleAssetSelect = (assetId) => {
  store.selectAsset(assetId)
}
</script>
```

---

#### T12: 生命周期时间轴组件 ⭐⭐ P0
**输入契约：**
- 依赖T3（LIFECYCLE_STAGES配置）
- 依赖T8（API接口）

**输出契约：**
- `components/LifecycleTimeline.vue` - 时间轴组件，功能：
  - 显示7个阶段
  - 状态图标（✓已完成 ▶进行中 ○待开始）
  - 点击进行中阶段显示快捷操作
  - 显示完成时间

**实现约束：**
- 使用Element Plus的Timeline组件
- 图标使用Element Plus Icon
- 状态颜色区分（绿/蓝/灰）
- 添加展开/收起功能

**验收标准：**
- [ ] 阶段状态正确显示
- [ ] 点击交互正常
- [ ] 样式美观清晰
- [ ] 动画流畅

**文件路径：**
```
frontend/src/views/merchant/workbench/components/LifecycleTimeline.vue
```

**组件结构：**
```vue
<el-timeline>
  <el-timeline-item
    v-for="stage in stages"
    :key="stage.id"
    :icon="getStageIcon(stage.status)"
    :color="getStageColor(stage.status)"
  >
    <div class="stage-content">
      <div class="stage-name">{{ stage.name }}</div>
      <div v-if="stage.status === 'IN_PROGRESS'" class="stage-actions">
        <el-button
          v-for="action in stage.actions"
          :key="action.label"
          v-hasPermi="[action.permission]"
          @click="handleAction(action)"
        >
          {{ action.label }}
        </el-button>
      </div>
    </div>
  </el-timeline-item>
</el-timeline>
```

---

#### T13: 招商信息面板 ⭐ P1
**输入契约：**
- 依赖T8（API接口）
- 依赖T12（生命周期组件）

**输出契约：**
- `components/MerchantPanel.vue` - 信息面板，包含：
  - 资产基本信息展示
  - 招商政策显示
  - 意向列表（简化版）
  - 集成LifecycleTimeline组件

**实现约束：**
- 使用Element Plus的Card、Descriptions
- 数据从props.assetDetail获取
- 空状态占位

**验收标准：**
- [ ] 信息展示完整准确
- [ ] 集成生命周期组件
- [ ] 空状态处理良好
- [ ] 布局响应式

**文件路径：**
```
frontend/src/views/merchant/workbench/components/MerchantPanel.vue
```

---

#### T14: 快速创建意向表单 ⭐ P1
**输入契约：**
- 依赖T8（API接口）
- 依赖T6（后端接口已实现）

**输出契约：**
- `components/QuickIntentionForm.vue` - 表单对话框，功能：
  - 商户选择（el-select）
  - 拟议租金输入
  - 意向日期选择
  - 表单校验
  - 提交成功后刷新

**实现约束：**
- 使用Element Plus的Dialog、Form
- 添加必填校验
- 提交成功后emit('success')
- 错误提示

**验收标准：**
- [ ] 表单校验生效
- [ ] 提交成功后关闭弹窗
- [ ] 触发数据刷新
- [ ] 错误处理完善

**文件路径：**
```
frontend/src/views/merchant/workbench/components/QuickIntentionForm.vue
```

---

#### T15: 主页面布局集成 ⭐⭐ P0
**输入契约：**
- 依赖T9-T14（所有子组件）
- 依赖T7（Pinia store）

**输出契约：**
- `workbench/index.vue` - 主页面，包含：
  - 三栏布局（左-图例，中-Canvas，右-面板）
  - 集成所有子组件
  - 统一数据流管理

**实现约束：**
- 使用Flex布局
- 左侧图例宽度200px，右侧面板400px
- 中间Canvas自适应
- 添加loading状态

**验收标准：**
- [ ] 三栏布局正确
- [ ] 所有组件正常显示
- [ ] 组件间通信正常
- [ ] 响应式布局良好

**文件路径：**
```
frontend/src/views/merchant/workbench/index.vue
```

**布局结构：**
```vue
<div class="workbench-container">
  <LayerToolbar />
  <div class="workbench-main">
    <LegendPanel class="left-panel" />
    <div class="canvas-area">
      <AssetVisual />
    </div>
    <MerchantPanel class="right-panel" />
  </div>
</div>
```

---

#### T16: 路由和权限配置 ⭐ P1
**输入契约：**
- 依赖T15（主页面完成）

**输出契约：**
- 修改`router/index.js`，添加工作台路由
- 配置meta信息（title, icon, permissions）

**实现约束：**
- 路径为/merchant/workbench
- 父路由为/merchant
- 添加requiresAuth: true

**验收标准：**
- [ ] 路由可正常访问
- [ ] 权限验证生效
- [ ] 菜单正常显示

**文件路径：**
```
frontend/src/router/index.js
```

---

### 🗄️ 阶段4: 数据库和测试（第6-8天）

#### T17: 数据库索引优化 ⭐ P1
**输入契约：**
- 依赖T4（SQL已实现）

**输出契约：**
- `51_merchant_workbench_indexes.sql` - 索引优化SQL

**实现约束：**
- 添加4个关键索引
- 包含索引说明注释
- 验证索引是否已存在

**验收标准：**
- [ ] SQL可正常执行
- [ ] 查询性能提升明显
- [ ] 无重复索引

**文件路径：**
```
database/sql/51_merchant_workbench_indexes.sql
```

**SQL内容：**
```sql
-- 意向表索引
ALTER TABLE merchant_intention
ADD INDEX idx_asset_status_del (asset_id, intention_status, deleted)
COMMENT '工作台图层查询优化';

-- 洽谈表索引
ALTER TABLE merchant_negotiation
ADD INDEX idx_asset_del (asset_id, deleted)
COMMENT '洽谈计数优化';

-- ...其他索引
```

---

#### T18: 菜单权限SQL ⭐ P1
**输入契约：**
- 无前置依赖

**输出契约：**
- `50_merchant_workbench_menu.sql` - 菜单和权限配置SQL

**实现约束：**
- 找到招商管理父菜单ID
- 插入工作台菜单（menu_type='C'）
- 插入5个权限按钮（menu_type='F'）
- 添加排序字段

**验收标准：**
- [ ] SQL可正常执行
- [ ] 菜单在系统中显示
- [ ] 权限编码正确
- [ ] 排序合理

**文件路径：**
```
database/sql/50_merchant_workbench_menu.sql
```

**SQL示例：**
```sql
-- 查询父菜单ID
SELECT @parent_id := id FROM sys_menu WHERE menu_name = '招商管理';

-- 插入工作台菜单
INSERT INTO sys_menu (menu_id, menu_name, parent_id, ...)
VALUES (2050, '招商工作台', @parent_id, ...);

-- 插入细粒度权限
INSERT INTO sys_menu VALUES
(2051, '图层-基础信息', 2050, 1, '#', '', 1, 0, 'F', '0', '0',
 'merchant:workbench:layer:basic', '#', NOW(), NOW());
-- ...
```

---

#### T19: 后端单元测试 ⭐ P1
**输入契约：**
- 依赖T4-T6（后端代码完成）

**输出契约：**
- `MerchantWorkbenchServiceTest.java` - Service层测试
- `MerchantWorkbenchControllerTest.java` - Controller层测试

**实现约束：**
- 使用JUnit 5 + Mockito
- 测试核心方法（图层查询、生命周期计算）
- Mock依赖
- 断言准确

**验收标准：**
- [ ] 测试覆盖率 > 80%
- [ ] 所有测试通过
- [ ] 边界条件测试完整

**文件路径：**
```
backend/src/test/java/com/mallmanagesystem/service/MerchantWorkbenchServiceTest.java
backend/src/test/java/com/mallmanagesystem/controller/MerchantWorkbenchControllerTest.java
```

---

#### T20: 集成测试和验收 ⭐⭐ P0
**输入契约：**
- 依赖所有前置任务

**输出契约：**
- 功能测试报告
- 性能测试报告
- Bug修复

**实现约束：**
- 按CONSENSUS验收标准逐项测试
- 记录测试结果
- 修复发现的问题

**验收标准：**
- [ ] 所有功能验收标准通过
- [ ] 性能指标达标
- [ ] 无阻塞性Bug

---

## 📊 任务优先级和并行执行建议

### 第1-2天（基础框架）
**并行执行：**
- 后端：T1 + T2（枚举和VO定义）
- 前端：T3（配置常量）

### 第3-5天（核心开发）
**并行执行：**
- 后端：T4 → T5 → T6（串行）
- 前端：T7 + T8（状态管理和API）并行
- 前端：T9（图层工具栏，等待T7/T8）

### 第6-8天（组件完善）
**并行执行：**
- 前端：T10 + T11（图例和Canvas集成）并行
- 前端：T12 → T13（生命周期组件和面板，串行）
- 前端：T14（快速表单，独立）
- 数据库：T17 + T18（索引和菜单SQL）并行

### 第9-10天（集成测试）
**串行执行：**
- T15（主页面集成）
- T16（路由配置）
- T19（单元测试）
- T20（集成测试）

---

## ✅ 总结

### 任务统计
- **总任务数**: 20个原子任务
- **P0优先级**: 15个（必须完成）
- **P1优先级**: 5个（重要但可延后）

### 复杂度评估
- **高复杂度**: T4（核心SQL）、T5（Service层）、T9（图层工具栏）、T12（生命周期组件）
- **中复杂度**: T6、T10、T11、T13、T15
- **低复杂度**: T1、T2、T3、T7、T8、T14、T16、T17、T18

### 预计工作量
- **后端**: 8天（T1-T6 + T19）
- **前端**: 10天（T3 + T7-T16）
- **数据库**: 1天（T17-T18）
- **测试**: 1天（T20）
- **总计**: 约12-14工作日（考虑并行）

### 关键路径
```
T3 → T7 → T9 → T10 → T15 → T16 → T20
T1 → T2 → T4 → T5 → T6 → T19 → T20
```

---

**准备进入Approve（审批阶段），请审核任务拆分是否合理。**
