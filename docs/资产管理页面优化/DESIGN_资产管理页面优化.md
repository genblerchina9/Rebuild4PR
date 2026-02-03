# DESIGN - 资产管理页面优化

## 1. 整体架构图

### 1.1 页面布局架构

```mermaid
graph TB
    subgraph PageLayout["资产管理页面 (index.vue)"]
        Header["页面头部<br/>新增建筑物 | 刷新"]

        subgraph Content["主内容区 (flex布局)"]
            BP["建筑物面板<br/>BuildingPanel<br/>280px固定"]
            AMP["资产管理面板<br/>AssetManagePanel<br/>flex:1"]
        end
    end

    Header --> Content
    BP --> AMP
```

### 1.2 组件层次结构

```mermaid
graph TD
    A[index.vue] --> B[BuildingPanel.vue]
    A --> C[AssetManagePanel.vue]

    C --> D[FloorTabSelector.vue]
    C --> E[ViewSwitcher]
    C --> F{viewMode}

    F -->|visual| G[AssetVisual.vue]
    F -->|list| H[AssetTable.vue]

    C --> I[ShopForm.vue]
    C --> J[AdvertisingForm.vue]
    C --> K[SharedSpaceForm.vue]
    C --> L[WarehouseForm.vue]

    subgraph "复用现有组件"
        B
        G
        I
        J
        K
        L
    end

    subgraph "新增组件"
        D
        H
    end

    subgraph "重构组件"
        C
    end
```

## 2. 分层设计

### 2.1 视图层 (View Layer)

| 组件 | 职责 | 状态 |
|------|------|------|
| `index.vue` | 页面容器，管理建筑物和楼层选择状态 | 修改 |
| `BuildingPanel.vue` | 建筑物列表展示和选择 | 保持 |
| `AssetManagePanel.vue` | 资产管理主面板，视图切换逻辑 | 新增(替代AssetVisualPanel) |

### 2.2 功能组件层 (Feature Components)

| 组件 | 职责 | 状态 |
|------|------|------|
| `FloorTabSelector.vue` | Tab形式的楼层选择器 | 新增 |
| `AssetVisual.vue` | Fabric.js画布渲染，增强拖放功能 | 修改 |
| `AssetTable.vue` | 资产列表表格展示 | 新增 |

### 2.3 表单组件层 (Form Components)

保持现有表单组件不变：
- `ShopForm.vue`
- `AdvertisingForm.vue`
- `SharedSpaceForm.vue`
- `WarehouseForm.vue`
- `BuildingForm.vue`
- `FloorForm.vue`

## 3. 核心组件设计

### 3.1 FloorTabSelector.vue

**Props:**
```typescript
interface Props {
  buildingId: number | null
  modelValue: number | null  // 当前选中的楼层ID (v-model)
}
```

**Emits:**
```typescript
interface Emits {
  'update:modelValue': (floorId: number) => void
  'add-floor': () => void
  'edit-floor': (floor: Floor) => void
  'delete-floor': (floor: Floor) => void
}
```

**Template结构:**
```
┌──────────────────────────────────────────────────────────────┐
│ [1F] [2F] [3F] [4F] [5F] [+新增楼层]                          │
└──────────────────────────────────────────────────────────────┘
```

### 3.2 AssetManagePanel.vue

**Props:**
```typescript
interface Props {
  buildingId: number | null
}
```

**内部状态:**
```typescript
const selectedFloorId = ref<number | null>(null)
const viewMode = ref<'visual' | 'list'>('visual')
const assets = ref<Asset[]>([])
const loading = ref(false)
```

**Template结构:**
```
┌──────────────────────────────────────────────────────────────┐
│ 楼层: [1F] [2F] [3F] [+]              [可视化] [列表] [新增▼] │
├──────────────────────────────────────────────────────────────┤
│ 统计栏: 总资产:20  铺位:12  广告位:5  共享空间:2  仓库:1      │
├──────────────────────────────────────────────────────────────┤
│                                                              │
│                    内容区                                     │
│            (AssetVisual 或 AssetTable)                       │
│                                                              │
└──────────────────────────────────────────────────────────────┘
```

### 3.3 AssetTable.vue

**Props:**
```typescript
interface Props {
  assets: Asset[]
  loading: boolean
}
```

**Emits:**
```typescript
interface Emits {
  'edit': (asset: Asset) => void
  'delete': (asset: Asset) => void
}
```

**表格列定义:**
| 列名 | 字段 | 宽度 | 说明 |
|------|------|------|------|
| 类型 | assetType | 100px | 带颜色标签 |
| 编码 | code | 120px | |
| 名称 | name | 150px | |
| 面积 | area | 100px | 带单位㎡ |
| 可租面积 | rentableArea | 100px | |
| 状态 | status | 100px | 带颜色标签 |
| 操作 | - | 150px | 编辑、删除按钮 |

### 3.4 AssetVisual.vue 增强

**新增状态:**
```typescript
const isPanning = ref(false)
const lastPanPosition = ref({ x: 0, y: 0 })
```

**新增事件处理:**
- `mouse:wheel` - 滚轮缩放
- `mouse:down` + `altKey` - 开始平移
- `mouse:move` + `isPanning` - 执行平移
- `mouse:up` - 结束平移

## 4. 数据流向图

```mermaid
sequenceDiagram
    participant User
    participant Index as index.vue
    participant AMP as AssetManagePanel
    participant FTS as FloorTabSelector
    participant AV as AssetVisual
    participant AT as AssetTable
    participant API as Backend API

    User->>Index: 选择建筑物
    Index->>AMP: buildingId
    AMP->>FTS: buildingId
    FTS->>API: getBuildingFloors(buildingId)
    API-->>FTS: floors[]
    FTS->>FTS: 自动选择第一个楼层
    FTS->>AMP: update:modelValue(floorId)

    AMP->>API: getFloorAssets(floorId)
    API-->>AMP: assets[]

    alt viewMode === 'visual'
        AMP->>AV: assets
        AV->>AV: renderAssets()
    else viewMode === 'list'
        AMP->>AT: assets
        AT->>AT: 渲染表格
    end

    User->>AT: 点击编辑
    AT->>AMP: emit('edit', asset)
    AMP->>AMP: 打开对应表单
```

## 5. 接口契约定义

### 5.1 FloorTabSelector 接口

```typescript
// 输入
interface FloorTabSelectorProps {
  buildingId: number | null
  modelValue: number | null
}

// 输出事件
interface FloorTabSelectorEmits {
  (e: 'update:modelValue', floorId: number): void
  (e: 'add-floor'): void
  (e: 'edit-floor', floor: Floor): void
  (e: 'delete-floor', floor: Floor): void
}

// 暴露方法
interface FloorTabSelectorExpose {
  refresh(): void
}
```

### 5.2 AssetTable 接口

```typescript
// 输入
interface AssetTableProps {
  assets: Asset[]
  loading?: boolean
}

// 输出事件
interface AssetTableEmits {
  (e: 'edit', asset: Asset): void
  (e: 'delete', asset: Asset): void
  (e: 'row-click', asset: Asset): void
}

// Asset 数据结构（复用现有）
interface Asset {
  id: number
  assetType: 'SHOP' | 'ADVERTISING' | 'SHARED_SPACE' | 'WAREHOUSE'
  code: string
  name: string
  area: number
  rentableArea?: number
  status: 'AVAILABLE' | 'RENTED' | 'MAINTENANCE' | 'RESERVED'
  position?: { x: number, y: number, width: number, height: number }
}
```

### 5.3 AssetManagePanel 接口

```typescript
// 输入
interface AssetManagePanelProps {
  buildingId: number | null
}

// 输出事件
interface AssetManagePanelEmits {
  (e: 'floor-add'): void
  (e: 'floor-edit', floor: Floor): void
  (e: 'floor-delete', floor: Floor): void
}

// 暴露方法
interface AssetManagePanelExpose {
  refresh(): void
}
```

## 6. 异常处理策略

| 场景 | 处理方式 |
|------|----------|
| 楼层加载失败 | 显示错误提示，Tab区域显示空状态 |
| 资产加载失败 | 显示错误提示，内容区显示"加载失败，点击重试" |
| 资产删除失败 | 弹窗提示错误信息 |
| 画布渲染失败 | 降级显示列表视图 |
| 缩放超出范围 | 限制在0.5-3倍之间 |

## 7. 样式架构

### 7.1 布局变量
```scss
// 定义布局常量
$building-panel-width: 280px;
$floor-tab-height: 48px;
$toolbar-height: 48px;
$statistics-bar-height: 56px;
```

### 7.2 组件样式隔离
所有组件使用 `scoped` 样式，通过 BEM 命名规范避免冲突：
- `.floor-tab-selector`
- `.floor-tab-selector__tab`
- `.floor-tab-selector__add-btn`
- `.asset-table`
- `.asset-table__type-tag`
- `.asset-manage-panel`
- `.asset-manage-panel__toolbar`
