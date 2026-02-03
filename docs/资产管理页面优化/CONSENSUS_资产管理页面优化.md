# CONSENSUS - 资产管理页面优化

## 1. 最终需求描述

### 1.1 布局重构
将现有三栏固定宽度布局改为两栏自适应布局：

**当前布局**：
```
[建筑物面板 280px] | [楼层面板 300-500px] | [资产画布 flex:2]
```

**目标布局**：
```
[建筑物面板 280px] | [资产管理面板 flex:1]
                          ├─ 楼层Tab选择器（紧凑）
                          ├─ 视图切换（可视化/列表）
                          └─ 内容区（画布或表格）
```

### 1.2 楼层选择器重构
- 将楼层面板从独立栏改为Tab选择器
- Tab显示格式："1F 一层" 或简洁的 "1F"
- 支持新增楼层按钮

### 1.3 画布功能增强
- 滚轮缩放（Ctrl+滚轮或直接滚轮）
- 拖拽平移（Alt+拖拽 或 中键拖拽）
- 扩大可视区域

### 1.4 双视图支持
- **可视化视图**：现有Fabric.js画布
- **列表视图**：新增资产表格
  - 列：资产类型、编码、名称、面积、状态、操作
  - 支持排序和筛选
  - 支持编辑和删除

### 1.5 列表添加功能
- 列表视图顶部工具栏添加"新增"下拉按钮
- 点击选择资产类型后直接打开表单
- 表单中position字段可选（不是必填）

## 2. 技术实现方案

### 2.1 组件结构变更

```
views/asset/
├── index.vue                    # 主页面（修改布局）
└── components/
    ├── BuildingPanel.vue        # 保持不变
    ├── FloorPanel.vue           # 废弃，由FloorTabSelector替代
    ├── FloorTabSelector.vue     # 新增：楼层Tab选择器
    ├── AssetManagePanel.vue     # 新增：资产管理面板（替代AssetVisualPanel）
    ├── AssetVisual.vue          # 修改：增强画布功能
    ├── AssetTable.vue           # 新增：资产列表表格
    ├── AssetVisualPanel.vue     # 保留但简化
    └── *Form.vue                # 表单组件保持不变
```

### 2.2 新增组件设计

#### FloorTabSelector.vue
```vue
<template>
  <div class="floor-tab-selector">
    <el-tabs v-model="activeFloorId" type="card" @tab-change="handleTabChange">
      <el-tab-pane
        v-for="floor in floors"
        :key="floor.id"
        :label="floor.floorNumber + 'F'"
        :name="floor.id"
      />
    </el-tabs>
    <el-button link icon="Plus" @click="$emit('add-floor')">新增楼层</el-button>
  </div>
</template>
```

#### AssetManagePanel.vue
```vue
<template>
  <div class="asset-manage-panel">
    <!-- 楼层选择器 -->
    <FloorTabSelector ... />

    <!-- 工具栏 -->
    <div class="toolbar">
      <el-button-group>
        <el-button @click="viewMode = 'visual'">可视化</el-button>
        <el-button @click="viewMode = 'list'">列表</el-button>
      </el-button-group>
      <el-dropdown v-if="viewMode === 'list'" @command="handleAddAsset">
        <el-button type="primary">新增资产</el-button>
        <template #dropdown>
          <el-dropdown-item command="SHOP">铺位</el-dropdown-item>
          <el-dropdown-item command="ADVERTISING">广告位</el-dropdown-item>
          <el-dropdown-item command="SHARED_SPACE">共享空间</el-dropdown-item>
          <el-dropdown-item command="WAREHOUSE">仓库</el-dropdown-item>
        </template>
      </el-dropdown>
    </div>

    <!-- 内容区 -->
    <AssetVisual v-if="viewMode === 'visual'" ... />
    <AssetTable v-else ... />
  </div>
</template>
```

#### AssetTable.vue
```vue
<template>
  <el-table :data="assets">
    <el-table-column prop="assetType" label="类型" />
    <el-table-column prop="code" label="编码" />
    <el-table-column prop="name" label="名称" />
    <el-table-column prop="area" label="面积" />
    <el-table-column prop="status" label="状态" />
    <el-table-column label="操作">
      <template #default="{ row }">
        <el-button link @click="$emit('edit', row)">编辑</el-button>
        <el-button link type="danger" @click="$emit('delete', row)">删除</el-button>
      </template>
    </el-table-column>
  </el-table>
</template>
```

### 2.3 AssetVisual.vue 增强

新增画布交互功能：
```javascript
function setupCanvasEvents() {
  // 滚轮缩放
  canvas.on('mouse:wheel', (opt) => {
    const delta = opt.e.deltaY
    let zoom = canvas.getZoom()
    zoom *= 0.999 ** delta
    zoom = Math.max(0.5, Math.min(3, zoom))
    canvas.zoomToPoint({ x: opt.e.offsetX, y: opt.e.offsetY }, zoom)
    zoomLevel.value = zoom
    opt.e.preventDefault()
    opt.e.stopPropagation()
  })

  // Alt + 拖拽平移
  canvas.on('mouse:down', (opt) => {
    if (opt.e.altKey && !drawMode.value) {
      isPanning.value = true
      lastPosX.value = opt.e.clientX
      lastPosY.value = opt.e.clientY
    }
  })

  canvas.on('mouse:move', (opt) => {
    if (isPanning.value) {
      canvas.relativePan({
        x: opt.e.clientX - lastPosX.value,
        y: opt.e.clientY - lastPosY.value
      })
      lastPosX.value = opt.e.clientX
      lastPosY.value = opt.e.clientY
    }
  })

  canvas.on('mouse:up', () => {
    isPanning.value = false
  })
}
```

### 2.4 布局样式修改

`index.vue` 样式调整：
```scss
.asset-content {
  display: flex;
  flex: 1;

  .building-panel {
    width: 280px;
    flex-shrink: 0;
  }

  .asset-manage-panel-wrapper {
    flex: 1;  // 占据剩余所有空间
    min-width: 0;
  }
}
```

## 3. 验收标准

### 功能验收
| 功能点 | 验收标准 | 优先级 |
|--------|----------|--------|
| 布局重构 | 移除楼层独立栏，画布空间明显增大 | P0 |
| 楼层Tab | Tab形式选择楼层，支持新增 | P0 |
| 滚轮缩放 | Ctrl+滚轮或直接滚轮可缩放画布 | P0 |
| 拖拽平移 | Alt+拖拽可平移画布视图 | P0 |
| 视图切换 | 可视化/列表视图可切换 | P0 |
| 列表视图 | 表格展示所有资产信息 | P0 |
| 列表编辑 | 点击编辑按钮打开表单 | P0 |
| 列表删除 | 点击删除按钮确认后删除 | P0 |
| 列表添加 | 选择类型后打开表单新增 | P1 |
| 绘制修复 | 绘制功能正常工作 | P1 |

### 质量验收
- 代码符合Vue 3 Composition API规范
- 无TypeScript/ESLint错误
- 响应式布局适配1280px以上屏幕

## 4. 不确定性解决

所有关键不确定性已通过行业最佳实践解决：
- 楼层选择器形式 → Tab标签页
- 画布拖放交互 → Alt+拖拽 + 滚轮缩放
- 视图切换位置 → 工具栏按钮组
- 列表添加入口 → 下拉按钮

## 5. 技术风险

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| Fabric.js平移可能与对象拖拽冲突 | 中 | 使用Alt键区分模式 |
| 后端API不支持无位置创建 | 低 | 前端给默认位置值 |
| Tab过多影响展示 | 低 | 超过8个Tab显示滚动 |
