# UI设计规范 - 快速参考

> 小函购物中心运营管理系统 - 商务精致风设计规范速查手册

**配色**：深海军蓝 `#1A365D` + 铜金色 `#C49A6C` | **版本**：v1.1.0 | **日期**：2026-02-09

**最近更新**：
- v1.1.0: 修复Link按钮样式，完善图标系统，移除Element Plus Icons依赖

---

## 一分钟速查

### 核心配色
```scss
--primary: #1A365D        // 主按钮、链接
--primary-dark: #0F2440   // 侧边栏背景
--accent: #C49A6C         // 菜单激活态（铜金）
--success: #2D8A56        // 成功、营业中
--warning: #D4840A        // 警告、即将到期
--danger: #C53030         // 错误、已退出
```

### 核心参数
```scss
// 圆角
--radius-sm: 4px          // 按钮、输入框
--radius-lg: 8px          // 卡片、对话框

// 阴影
--shadow-sm: 0 1px 3px rgba(0,0,0,0.08)
--shadow-base: 0 2px 8px rgba(0,0,0,0.08)

// 布局
--sidebar-width: 220px
--header-height: 56px
```

### 常用字号
```scss
18px/600  // 页面标题
15px/600  // 卡片标题
14px/400  // 正文
13px/400  // 辅助文字、表格
12px/500  // 标签、表头
28px/700  // 统计数字（DIN字体）
```

---

## 常用组件规范

### 按钮

#### 常规按钮
| 类型 | 代码 | 场景 |
|------|------|------|
| 主按钮 | `<el-button type="primary">确定</el-button>` | 主要操作 |
| 次按钮 | `<el-button>取消</el-button>` | 次要操作 |
| 大按钮 | `<el-button type="primary" size="large">登录</el-button>` | 登录页 |
| 危险按钮 | `<el-button type="danger">删除</el-button>` | 危险操作 |

#### Link 按钮（表格操作列专用）
```vue
<!-- 表格操作列标准用法 -->
<el-table-column label="操作" width="200" fixed="right">
  <template #default="{ row }">
    <el-button link type="primary" @click="handleEdit(row)">
      <Icon name="Edit" :size="14" />
      编辑
    </el-button>
    <el-button link type="danger" @click="handleDelete(row)">
      <Icon name="Trash2" :size="14" />
      删除
    </el-button>
  </template>
</el-table-column>
```

**Link 按钮颜色规范**：
- `link type="primary"` - 编辑、详情等主要操作
- `link type="danger"` - 删除、禁用等危险操作
- `link type="success"` - 启用、通过等成功操作
- `link type="warning"` - 重置、撤回等警告操作
- `link type="info"` - 查看、日志等信息操作
- `link`（无type）- 次要操作

**要点**：图标和文字必须都在按钮内，图标尺寸 14px

### 输入框
```vue
<el-input v-model="value" placeholder="请输入" />
<el-input v-model="value" size="large" placeholder="登录页大输入框" />
```

### 表格
```vue
<el-table :data="tableData" border>
  <el-table-column prop="name" label="名称" />
  <el-table-column label="状态">
    <template #default="{ row }">
      <el-tag :type="row.status === 1 ? 'success' : 'danger'">
        {{ row.status === 1 ? '营业中' : '已退出' }}
      </el-tag>
    </template>
  </el-table-column>
</el-table>
```

### 标签
```vue
<el-tag type="success">营业中</el-tag>
<el-tag type="warning">即将到期</el-tag>
<el-tag type="danger">已退出</el-tag>
<el-tag type="info">筹备中</el-tag>
```

### 对话框
```vue
<el-dialog v-model="visible" title="标题" width="520px">
  <p>内容</p>
  <template #footer>
    <el-button @click="visible = false">取消</el-button>
    <el-button type="primary">确定</el-button>
  </template>
</el-dialog>
```

---

## 常用工具类

### 布局
```vue
<div class="flex justify-between items-center gap-4">
<div class="flex flex-col gap-2">
```

### 间距
```vue
<div class="p-4">        <!-- padding: 16px -->
<div class="px-4">       <!-- padding-x: 16px -->
<div class="m-2">        <!-- margin: 8px -->
<div class="mt-4">       <!-- margin-top: 16px -->
```

### 文字
```vue
<span class="text-xl">           <!-- 18px 标题 -->
<span class="text-lg">           <!-- 15px 卡片标题 -->
<span class="text-base">         <!-- 14px 正文 -->
<span class="text-sm">           <!-- 13px 辅助 -->
<span class="text-xs">           <!-- 12px 小字 -->
<span class="font-semibold">     <!-- 600字重 -->
<span class="text-primary">      <!-- 主色 -->
<span class="text-secondary">    <!-- 次要文字 -->
```

### 背景/圆角/阴影
```vue
<div class="bg-card rounded-lg shadow-sm">
<div class="bg-white rounded-base">
```

---

## 图标使用

### 图标组件

```vue
<!-- 基础用法 -->
<Icon name="User" :size="18" />
<Icon name="Settings" color="#C49A6C" />
<Icon name="Search" :stroke-width="2.5" />

<!-- 带文字的按钮 -->
<el-button type="primary" @click="handleAdd">
  <Icon name="Plus" :size="16" />
  新增
</el-button>
```

### 图标系统

**统一使用**：Lucide Icons（已全面替代 Element Plus Icons）

**常用图标名称**：
```vue
<!-- 基础 -->
User, Users, Settings, Home, Menu, Search, Bell

<!-- 操作 -->
Plus, Edit, Trash2, Eye, EyeOff, Check, X, RefreshCw

<!-- 导航 -->
ChevronDown, ChevronRight, ChevronLeft, ChevronUp
ArrowLeft, ArrowRight, ArrowUp, ArrowDown

<!-- 业务 -->
Building, Building2, ShoppingBag, FileText, DollarSign,
CreditCard, Calendar, Clock, Tag, Ticket

<!-- 数据 -->
LayoutDashboard, BarChart, TrendingUp, List, Grid3x3

<!-- 其他 -->
Lock, Key, Shield, AlertTriangle, HelpCircle, Info
```

### Element Plus 图标映射（后端数据）

如果后端返回 Element Plus 图标名称，系统会自动映射到 Lucide：

| Element Plus | Lucide |
|--------------|--------|
| `OfficeBuilding` | `Building` |
| `Document` | `FileText` |
| `Money` | `DollarSign` |
| `UserFilled` | `User` |
| `Setting` | `Settings` |
| `VideoPlay` | `Play` |
| `DataBoard` | `LayoutDashboard` |
| `TrendCharts` | `TrendingUp` |
| `Histogram` | `BarChart` |

**图标查询**：[Lucide Icons 官方文档](https://lucide.dev/icons/)

---

## DIN数字字体

```vue
<!-- 统计数字（大号粗体） -->
<div class="font-din-stat">¥1,285,600</div>

<!-- 普通数字 -->
<div class="font-din-number">123.45</div>

<!-- 轻量数字 -->
<div class="font-din-light">98.5%</div>
```

---

## 开发检查清单

新页面开发时确保：

**组件使用**
- [ ] 使用 Element Plus 组件
- [ ] 按钮使用正确的 size（large/base/small）
- [ ] 表格操作列使用 link 按钮
- [ ] 图标使用 Icon 组件（Lucide）

**样式规范**
- [ ] 使用 CSS 变量（不用硬编码颜色）
- [ ] 使用工具类简化样式代码
- [ ] 遵循圆角、阴影、间距规范

**交互状态**
- [ ] 响应式设计正确
- [ ] loading/error/empty 状态完整
- [ ] hover/active/disabled 样式正确

**代码质量**
- [ ] 无 console.log 调试代码
- [ ] 无未使用的变量/导入
- [ ] 符合项目代码规范

---

## 常见问题

### Q: 如何自定义组件颜色？
A: 使用 CSS 变量，如 `color: var(--primary);`

### Q: 如何改变圆角大小？
A: 使用 CSS 变量或工具类 `rounded-sm`/`rounded-base`/`rounded-lg`

### Q: 如何使用图标？
A: `<Icon name="图标名" />`，图标名参考 [Lucide Icons](https://lucide.dev/icons/)

### Q: DIN字体怎么用？
A: 添加 `.font-din-stat` 或 `.font-din-number` 类

---

## 完整文档

📄 **完整设计规范**：`docs/UI_DESIGN_STANDARD.md`

🎨 **设计预览**：`frontend/preview/scheme-a-business.html`

---

## 版本历史

| 版本 | 日期 | 更新内容 |
|------|------|----------|
| v1.1.0 | 2026-02-09 | 修复Link按钮样式，完善图标系统，移除Element Plus Icons依赖 |
| v1.0.0 | 2026-02-09 | 初始版本，建立商务精致风设计规范 |

---

**维护**：前端开发团队 | **更新**：2026-02-09
