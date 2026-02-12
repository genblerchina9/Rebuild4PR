# UI设计规范 - 小函购物中心运营管理系统

> **官方设计规范标准** - 本文档定义了小函系统的官方UI设计规范，所有新功能开发和现有功能优化都必须严格遵照此规范执行。

**设计风格**：商务精致风（Business Premium）
**配色方案**：深海军蓝 + 铜金色
**更新版本**：v1.1.0
**生效日期**：2026-02-09
**适用范围**：全项目所有前端页面和组件

**版本历史**：
- v1.3.1 (2026-02-11): 操作列link按钮移除图标，纯文字显示确保单行排列
- v1.3.0 (2026-02-11): 表头字号从12px调整为13px提升可读性；操作列精简为一行常用按钮+MoreVertical下拉菜单
- v1.2.0 (2026-02-10): 新增 Plain 按钮和 Text 按钮规范，修复按钮变体样式对比度问题，新增按钮变体选择指南
- v1.1.0 (2026-02-09): 修复Link按钮样式，完善图标系统规范
- v1.0.0 (2026-02-09): 初始版本，建立商务精致风设计规范

---

## 目录

1. [设计原则](#1-设计原则)
2. [配色体系](#2-配色体系)
3. [字体系统](#3-字体系统)
4. [设计参数](#4-设计参数)
5. [布局规范](#5-布局规范)
6. [组件规范](#6-组件规范)
7. [图标规范](#7-图标规范)
8. [实施指南](#8-实施指南)
9. [代码规范](#9-代码规范)

---

## 1. 设计原则

### 1.1 风格定位

**关键词**：深沉稳重、高端商务、精致克制

以深海军蓝为主色调，铜金色作为点缀，传递专业可信赖的企业级气质。小圆角与精致阴影营造克制有序的视觉感受，适合对品质感有较高要求的运营管理场景。

### 1.2 设计原则

| 原则 | 说明 |
|------|------|
| **一致性** | 所有页面和组件必须使用统一的颜色、字体、间距、圆角和阴影 |
| **克制性** | 装饰元素从简，突出内容本身，避免过度设计 |
| **专业性** | 传递稳重可靠的企业形象，配色和交互体现专业品质 |
| **易用性** | 符合用户认知习惯，交互清晰直观 |

### 1.3 强制要求

- ⚠️ **禁止**使用设计方案以外的颜色值
- ⚠️ **禁止**自定义组件样式，必须使用Element Plus覆盖样式
- ⚠️ **禁止**使用设计规范以外的字体大小和字重
- ⚠️ **禁止**随意调整圆角、阴影、间距等设计参数

---

## 2. 配色体系

### 2.1 主色 - 深海军蓝系列

| Token | 色值 | 用途 | 使用场景 |
|-------|------|------|----------|
| `--primary-dark` | `#0F2440` | 侧边栏背景、深色区域 | 登录页左侧背景、侧边栏 |
| `--primary` | `#1A365D` | 主按钮、主要交互元素 | 主要操作按钮、链接 |
| `--primary-light` | `#2A4A7F` | 按钮悬停、次要强调 | 按钮hover态 |
| `--primary-lighter` | `#3D5F99` | 轻量背景、选中态底色 | 表格行hover |
| `--primary-lightest` | `rgba(26,54,93,0.08)` | 极淡主色背景 | 标签背景、高亮背景 |

### 2.2 强调色 - 铜金色系列

| Token | 色值 | 用途 | 使用场景 |
|-------|------|------|----------|
| `--accent-dark` | `#A67D4F` | 深色金色文字 | 特殊标题文字 |
| `--accent` | `#C49A6C` | 侧边栏激活态、品牌点缀 | 菜单激活态、品牌图标 |
| `--accent-light` | `#D4B48E` | 轻量金色背景 | 图标背景 |
| `--accent-lighter` | `#E8D5BC` | 极淡金色底色 | 装饰背景 |

### 2.3 功能色

| Token | 色值 | 用途 | 使用场景 |
|-------|------|------|----------|
| `--success` | `#2D8A56` | 成功、营业中 | 成功提示、营业状态 |
| `--warning` | `#D4840A` | 警告、即将到期 | 警告提示、到期提醒 |
| `--danger` | `#C53030` | 错误、已退出、删除 | 错误提示、删除操作 |
| `--info` | `#64748B` | 信息、筹备中 | 信息提示、筹备状态 |

**对应的半透明背景色**：
```scss
--success-alpha: rgba(45, 138, 86, 0.08);
--warning-alpha: rgba(212, 132, 10, 0.08);
--danger-alpha: rgba(197, 48, 48, 0.08);
--info-alpha: rgba(100, 116, 139, 0.08);
```

### 2.4 文字色

| Token | 色值 | 用途 | 使用场景 |
|-------|------|------|----------|
| `--text-primary` | `#1A202C` | 标题、关键文字 | 页面标题、卡片标题 |
| `--text-regular` | `#4A5568` | 正文内容 | 表格内容、表单文字 |
| `--text-secondary` | `#718096` | 辅助说明 | 辅助说明、次要信息 |
| `--text-placeholder` | `#A0AEC0` | 占位符、禁用文字 | 输入框占位符 |
| `--text-inverse` | `#E2E8F0` | 深色背景上的文字 | 侧边栏文字 |

### 2.5 背景色

| Token | 色值 | 用途 | 使用场景 |
|-------|------|------|----------|
| `--bg-page` | `#F7F8FA` | 页面底色 | 全局背景 |
| `--bg-card` | `#FFFFFF` | 卡片、表格背景 | 卡片、对话框、表格 |
| `--bg-sidebar` | `#0F2440` | 侧边栏背景 | 左侧导航栏 |
| `--bg-header` | `#FFFFFF` | 顶部导航栏 | 顶部导航 |
| `--bg-input` | `#F7F8FA` | 输入框默认背景 | 表单输入框 |

### 2.6 边框色

| Token | 色值 | 用途 | 使用场景 |
|-------|------|------|----------|
| `--border-base` | `#E2E8F0` | 默认边框 | 输入框、卡片边框 |
| `--border-light` | `#EDF2F7` | 轻量分隔线 | 表格行分隔线 |
| `--border-lighter` | `#F7F8FA` | 极轻边框 | 极淡分隔线 |

---

## 3. 字体系统

### 3.1 字体栈

```scss
// 中文正文/标题
--font-family-base: 'Noto Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif;

// 数字/数据
--font-family-number: 'DIN Alternate', 'DIN', 'Helvetica Neue', 'Arial', sans-serif;
```

**引入方式**（已在 `index.html` 中配置）：
```html
<link href="https://fonts.googleapis.com/css2?family=DIN+Alternate:wght@400;500;600;700&family=Noto+Sans+SC:wght@400;500;600;700&display=swap" rel="stylesheet">
```

### 3.2 字号规范

| 级别 | 大小 | 字重 | 用途 | 工具类 |
|------|------|------|------|--------|
| 页面标题 | 18px | 600 | 页面顶部标题 | `.text-xl` |
| 卡片标题 | 15px | 600 | 卡片区域标题 | `.text-lg` |
| 正文 | 14px | 400 | 默认正文 | `.text-base` |
| 辅助文字 | 13px | 400 | 表格内容、菜单项 | `.text-sm` |
| 标签/小字 | 12px | 500 | 标签、时间 | `.text-xs` |
| 统计数字 | 28px | 700 | Dashboard统计数值 | `.text-stat` |

### 3.3 DIN数字字体样式类

| 类名 | 用途 | 示例 |
|------|------|------|
| `.font-din` | DIN字体基础类 | 普通数字 |
| `.font-din-stat` | 大号粗体统计数字 | ¥1,285,600 |
| `.font-din-number` | 中号常规数字 | 123.45 |
| `.font-din-light` | DIN细体数字 | 轻量数字展示 |
| `.font-din-heavy` | DIN粗体数字 | 强调数字 |

---

## 4. 设计参数

### 4.1 圆角

| Token | 值 | 用途 | 组件示例 |
|-------|-----|------|----------|
| `--radius-sm` | `4px` | 按钮、输入框、标签 | el-button, el-input |
| `--radius-base` | `6px` | 下拉菜单、小卡片 | el-dropdown |
| `--radius-lg` | `8px` | 大卡片、对话框、表格 | el-card, el-dialog |
| `--radius-xl` | `16px` | 登录页品牌图标 | 特殊装饰元素 |

### 4.2 阴影

| Token | 值 | 用途 | 组件示例 |
|-------|-----|------|----------|
| `--shadow-sm` | `0 1px 3px rgba(0,0,0,0.08)` | 卡片默认 | 卡片 |
| `--shadow-base` | `0 2px 8px rgba(0,0,0,0.08)` | 卡片悬停 | 卡片hover |
| `--shadow-lg` | `0 4px 16px rgba(0,0,0,0.1)` | 下拉菜单 | el-dropdown |
| `--shadow-xl` | `0 8px 30px rgba(0,0,0,0.12)` | 对话框 | el-dialog |
| `--shadow-focus` | `0 0 0 3px rgba(26,54,93,0.08)` | 聚焦外阴影 | 输入框focus |

### 4.3 间距

| Token | 值 | 用途 | 工具类 |
|-------|-----|------|--------|
| `--space-xs` | `4px` | 紧凑间距 | `.p-0` `.m-0` |
| `--space-sm` | `8px` | 元素内间距 | `.p-1` `.m-1` |
| `--space-md` | `16px` | 区块间距 | `.p-2` `.m-2` |
| `--space-lg` | `24px` | 大区块间距 | `.p-3` `.m-3` |
| `--space-xl` | `32px` | 页面级间距 | `.p-4` `.m-4` |

### 4.4 过渡动画

| Token | 值 | 用途 |
|-------|-----|------|
| `--transition-fast` | `0.15s ease-out` | 快速交互 |
| `--transition-base` | `0.2s ease-out` | 常规过渡 |
| `--transition-slow` | `0.3s ease-out` | 复杂动画 |

---

## 5. 布局规范

### 5.1 整体布局

```
┌────────────────────────────────────────────────────┐
│                   顶部导航栏 (56px)                  │
├──────────┬─────────────────────────────────────────┤
│          │                                          │
│  侧边栏   │                                          │
│  (220px) │              主内容区                    │
│          │          (padding: 20px)                 │
│          │                                          │
│          │                                          │
└──────────┴─────────────────────────────────────────┘
```

| 参数 | 值 | 说明 |
|------|-----|------|
| 侧边栏宽度 | 220px | 展开状态 |
| 侧边栏折叠宽度 | 64px | 折叠状态 |
| 顶部导航高度 | 56px | 固定高度 |
| 内容区内边距 | 20px | 全局内容区padding |
| 布局方式 | CSS Grid | `220px 1fr` |

### 5.2 登录页

**布局结构**：左右分栏

```
┌────────────────────────────────────────────────────┐
│  左侧品牌区 (flex: 1)     │    右侧表单区 (480px)    │
│                          │                         │
│  深蓝渐变背景              │    纯白背景              │
│  品牌图标 + 标题           │    登录表单              │
│  功能特性列表              │    输入框 + 按钮          │
│                          │                         │
└────────────────────────────────────────────────────┘
```

| 参数 | 值 |
|------|-----|
| 左侧背景 | `linear-gradient(160deg, #0F2440, #1A365D, #2A4A7F)` |
| 右侧宽度 | 480px |
| 右侧背景 | `#FFFFFF` |
| 品牌图标圆角 | 16px |
| 品牌图标边框 | 2px 金色半透明 |

### 5.3 侧边栏

| 参数 | 值 |
|------|-----|
| 背景 | `#0F2440` |
| Logo区分隔线 | 1px `rgba(255,255,255,0.06)` |
| 菜单项高度 | 44px |
| 菜单项字号 | 13px |
| 菜单项默认色 | `rgba(255,255,255,0.6)` |
| 菜单项悬停色 | `rgba(255,255,255,0.9)` |
| 菜单项悬停背景 | `rgba(255,255,255,0.06)` |
| 菜单激活态文字 | `#C49A6C`（铜金色） |
| 菜单激活态背景 | `rgba(196,154,108,0.1)` |
| 分组标题字号 | 11px |
| 分组标题颜色 | `rgba(255,255,255,0.3)` |

### 5.4 顶部导航

| 参数 | 值 |
|------|-----|
| 背景 | `#FFFFFF` |
| 底部分隔线 | 1px `#EDF2F7` |
| 左侧 | 面包屑导航 |
| 右侧 | 组织徽章 + 用户头像 |

---

## 6. 组件规范

### 6.1 按钮 (el-button)

#### 6.1.1 常规按钮

| 类型 | 背景 | 文字色 | 高度 | 圆角 |
|------|------|--------|------|------|
| 主按钮 | `#1A365D` | `#FFFFFF` | 44px(登录)/34px(常规) | 4px |
| 轮廓按钮 | `#FFFFFF` | 主色 | 34px | 4px |
| 成功按钮 | `#2D8A56` | `#FFFFFF` | 34px | 4px |
| 警告按钮 | `#D4840A` | `#FFFFFF` | 34px | 4px |
| 危险按钮 | `#C53030` | `#FFFFFF` | 34px | 4px |
| 悬停效果 | `#2A4A7F` | `#FFFFFF` | - | 添加阴影 |

**代码示例**：
```vue
<el-button type="primary" size="large">登录</el-button>
<el-button type="primary">确定</el-button>
<el-button>取消</el-button>
```

#### 6.1.2 Link 按钮（表格操作列专用）

**用途**：专门用于表格操作列中的编辑、删除等操作。

| 属性 | 文字色 | 悬停背景 | 字号 | 内边距 |
|------|--------|----------|------|--------|
| `link type="primary"` | `#1A365D` | `rgba(26,54,93,0.08)` | 13px | 4px 8px |
| `link type="danger"` | `#C53030` | `rgba(197,48,48,0.08)` | 13px | 4px 8px |
| `link type="success"` | `#2D8A56` | `rgba(45,138,86,0.08)` | 13px | 4px 8px |
| `link type="warning"` | `#D4840A` | `rgba(212,132,10,0.08)` | 13px | 4px 8px |
| `link type="info"` | `#64748B` | `rgba(100,116,139,0.08)` | 13px | 4px 8px |
| `link`（无type） | `#4A5568` | `rgba(26,54,93,0.08)` | 13px | 4px 8px |
| `link size="small"` | 同上 | 同上 | 12px | 2px 6px |

**规则**：
- 操作列 link 按钮**不加图标**，只显示纯文字，确保紧凑排列在一行
- 常用操作（最多2个）直接显示，其余折叠到 MoreVertical 下拉菜单
- 操作列标准宽度 `160px`，仅2个按钮无下拉时可用 `140px`

**代码示例**：
```vue
<!-- 表格操作列标准用法：2个常用按钮 + 更多下拉 -->
<el-table-column label="操作" width="160" fixed="right" align="center">
  <template #default="{ row }">
    <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
    <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
    <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
      <el-button link type="info">
        <Icon name="MoreVertical" :size="14" />
      </el-button>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item command="xxx">更多操作</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </template>
</el-table-column>
```

**样式要点**：
- ✅ 图标和文字必须都放在按钮内部
- ✅ 图标尺寸：常规14px，小尺寸12px
- ✅ 悬停时显示对应类型的半透明背景色
- ✅ 禁用状态颜色为 `#A0AEC0`
- ❌ 不要单独使用图标按钮（无文字）
- ❌ 不要将图标放在按钮外面

#### 6.1.3 Plain 按钮（朴素按钮，工具栏/次要操作专用）

**用途**：用于表格工具栏中的次要操作（展开/收起、批量删除、导出等），视觉权重介于实心按钮和文字按钮之间。

**样式规则**：淡色半透明背景 + 深色文字 + 浅色边框，确保高对比度可读性。

| 属性 | 默认态背景 | 默认态文字 | 默认态边框 | 悬停态 |
|------|-----------|-----------|-----------|--------|
| `plain type="primary"` | `rgba(26,54,93,0.08)` | `#1A365D` | `rgba(26,54,93,0.2)` | 实心主色背景 + 白色文字 |
| `plain type="success"` | `rgba(45,138,86,0.08)` | `#2D8A56` | `rgba(45,138,86,0.2)` | 实心成功色背景 + 白色文字 |
| `plain type="warning"` | `rgba(212,132,10,0.08)` | `#D4840A` | `rgba(212,132,10,0.2)` | 实心警告色背景 + 白色文字 |
| `plain type="danger"` | `rgba(197,48,48,0.08)` | `#C53030` | `rgba(197,48,48,0.2)` | 实心危险色背景 + 白色文字 |
| `plain type="info"` | `rgba(100,116,139,0.08)` | `#64748B` | `rgba(100,116,139,0.2)` | 实心信息色背景 + 白色文字 |

**代码示例**：
```vue
<!-- 表格工具栏标准用法 -->
<div class="table-actions">
  <el-button type="success" plain @click="handleExpandAll">
    <Icon name="ChevronsDown" :size="14" />
    展开全部
  </el-button>
  <el-button type="info" plain @click="handleCollapseAll">
    <Icon name="ChevronsUp" :size="14" />
    收起全部
  </el-button>
  <el-button type="danger" plain @click="handleBatchDelete" :disabled="!selected.length">
    <Icon name="Trash2" :size="14" />
    批量删除
  </el-button>
</div>
```

**样式要点**：
- ✅ 默认态：淡色背景 + 深色文字，保证高对比度可读性
- ✅ 悬停态：转为实心背景 + 白色文字，提供明确的交互反馈
- ✅ 禁用态：统一灰色 `#A0AEC0`
- ❌ 不要在表格操作列中使用 plain 按钮（应使用 link 按钮）
- ❌ 不要用 plain 按钮作为页面主要操作（应使用实心按钮）

#### 6.1.4 Text 按钮（文字按钮，卡片/面板内轻量操作专用）

**用途**：用于卡片头部、面板内等场景的轻量级操作按钮（查看详情、修改配置等），视觉最轻量。

**样式规则**：透明背景 + 深色文字，无边框，悬停时显示淡色背景。

| 属性 | 默认态文字 | 默认态背景 | 悬停态背景 |
|------|-----------|-----------|-----------|
| `text type="primary"` | `#1A365D` | 透明 | `rgba(26,54,93,0.08)` |
| `text type="success"` | `#2D8A56` | 透明 | `rgba(45,138,86,0.08)` |
| `text type="warning"` | `#D4840A` | 透明 | `rgba(212,132,10,0.08)` |
| `text type="danger"` | `#C53030` | 透明 | `rgba(197,48,48,0.08)` |
| `text type="info"` | `#64748B` | 透明 | `rgba(100,116,139,0.08)` |
| `text`（无type） | `#4A5568` | 透明 | `rgba(26,54,93,0.08)` |

**代码示例**：
```vue
<!-- 卡片头部操作按钮 -->
<el-card>
  <template #header>
    <div class="card-header">
      <span>招商政策</span>
      <div class="card-actions">
        <el-button type="primary" text size="small" @click="handleView">
          查看详情
        </el-button>
        <el-button type="warning" text size="small" @click="handleEdit">
          修改政策
        </el-button>
      </div>
    </div>
  </template>
</el-card>
```

**样式要点**：
- ✅ 默认态：完全透明背景，文字使用对应类型的深色，确保在白色卡片上清晰可读
- ✅ 悬停态：显示对应类型的淡色半透明背景
- ✅ 禁用态：文字颜色变为 `#A0AEC0`，背景保持透明
- ❌ 不要给 text 按钮添加 border 或 shadow
- ❌ 不要在需要强调的操作场景使用 text 按钮（应使用实心或 plain 按钮）

#### 6.1.5 按钮变体选择指南

| 场景 | 推荐变体 | 示例 |
|------|---------|------|
| 页面主操作（新增、提交、登录） | **实心按钮** `type="primary"` | 新增角色、确认提交 |
| 页面次操作（取消、重置） | **轮廓按钮** 默认 `el-button` | 取消、重置 |
| 工具栏操作（展开/收起、批量、导出） | **Plain 按钮** `type="xxx" plain` | 展开全部、批量删除、导出 |
| 卡片/面板内操作（查看、修改） | **Text 按钮** `type="xxx" text` | 查看详情、修改政策 |
| 表格行内操作（编辑、删除） | **Link 按钮** `link type="xxx"` | 编辑、删除、权限配置 |

### 6.2 输入框 (el-input)

| 属性 | 值 |
|------|-----|
| 高度 | 42px(登录)/34px(常规) |
| 边框 | 1px `#E2E8F0` |
| 圆角 | 4px |
| 聚焦边框 | `#1A365D` |
| 聚焦外阴影 | `0 0 0 3px rgba(26,54,93,0.08)` |
| 默认背景 | `#F7F8FA` |
| 聚焦背景 | `#FFFFFF` |

### 6.3 表格 (el-table)

| 属性 | 值 |
|------|-----|
| 表头背景 | `#F7F8FA` |
| 表头字号 | 13px |
| 表头字重 | 600 |
| 表头文字色 | `#718096` |
| 单元格padding | 12px 16px |
| 行悬停背景 | `rgba(26,54,93,0.02)` |
| 行间边框 | 1px `#EDF2F7` |
| 容器圆角 | 8px |

### 6.4 标签 (el-tag)

| 类型 | 背景 | 文字色 | 圆角 | 内边距 |
|------|------|--------|------|--------|
| 成功 | `rgba(45,138,86,0.08)` | `#2D8A56` | 3px | 2px 10px |
| 警告 | `rgba(212,132,10,0.08)` | `#D4840A` | 3px | 2px 10px |
| 危险 | `rgba(197,48,48,0.08)` | `#C53030` | 3px | 2px 10px |
| 信息 | `rgba(100,116,139,0.08)` | `#64748B` | 3px | 2px 10px |
| 字号 | 12px | - | - | - |

### 6.5 卡片 (el-card)

| 属性 | 值 |
|------|-----|
| 背景 | `#FFFFFF` |
| 圆角 | 8px |
| 默认阴影 | `0 1px 3px rgba(0,0,0,0.08)` |
| 悬停阴影 | `0 2px 8px rgba(0,0,0,0.08)` |
| 边框 | 1px `#EDF2F7` |
| 头部padding | 16px 24px |
| 内容padding | 24px |

### 6.6 对话框 (el-dialog)

| 属性 | 值 |
|------|-----|
| 默认宽度 | 520px |
| 圆角 | 8px |
| 阴影 | `0 8px 30px rgba(0,0,0,0.12)` |
| 遮罩层 | `rgba(15,36,64,0.5)` |
| 头部padding | 24px 32px 16px |
| 内容padding | 24px 32px |
| 底部padding | 16px 32px 24px |

### 6.7 分页 (el-pagination)

| 属性 | 值 |
|------|-----|
| 按钮尺寸 | 32px × 32px |
| 圆角 | 4px |
| 激活态背景 | `#1A365D` |
| 激活态文字 | `#FFFFFF` |

---

## 7. 图标规范

### 7.1 图标库

**图标库**：Lucide Icons（基于 `lucide-vue-next`）

### 7.2 图标风格

| 属性 | 值 |
|------|-----|
| 风格 | 线性描边（stroke） |
| 描边宽度 | 菜单 1.75px，Logo 2px，品牌 1.5px |
| 颜色 | 继承父元素 `currentColor` |

### 7.3 图标尺寸

| 用途 | 尺寸 |
|------|------|
| 菜单图标 | 18px |
| 统计卡图标 | 20px |
| Logo图标 | 18px |
| 品牌/大图标 | 28px |
| 徽章图标 | 14px |

### 7.4 图标使用

```vue
<!-- 基础用法 -->
<Icon name="User" :size="18" />

<!-- 自定义颜色 -->
<Icon name="Settings" color="#C49A6C" />

<!-- 自定义线条粗细 -->
<Icon name="Search" :stroke-width="2.5" />
```

---

## 8. 实施指南

### 8.1 样式文件结构

```
frontend/src/assets/styles/
├── theme.scss                   # CSS变量系统（核心）
├── element-plus-override.scss   # Element Plus组件覆盖
├── index.scss                   # 全局样式和工具类
└── variables.scss               # 旧版变量（兼容）
```

### 8.2 样式导入顺序（main.js）

```javascript
// 1. 主题变量（CSS变量定义）
import './assets/styles/theme.scss'

// 2. Element Plus默认样式
import 'element-plus/dist/index.css'

// 3. Element Plus商务精致风覆盖
import './assets/styles/element-plus-override.scss'

// 4. 全局样式和工具类
import './assets/styles/index.scss'
```

### 8.3 使用CSS变量

```vue
<template>
  <div class="my-component">
    <h1 class="title">标题</h1>
    <p class="description">描述文字</p>
  </div>
</template>

<style lang="scss" scoped>
.my-component {
  padding: var(--space-md);
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
}

.title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-semibold);
  color: var(--text-primary);
  margin-bottom: var(--space-sm);
}

.description {
  font-size: var(--font-size-base);
  color: var(--text-regular);
  line-height: var(--line-height-base);
}
</style>
```

### 8.4 使用工具类

```vue
<template>
  <!-- 布局工具类 -->
  <div class="flex justify-between items-center p-4">
    <!-- 文字工具类 -->
    <span class="text-lg font-semibold text-primary">标题</span>
    <span class="text-sm text-secondary">辅助文字</span>
  </div>

  <!-- 背景和圆角 -->
  <div class="bg-card rounded-lg shadow-sm p-4">
    内容...
  </div>
</template>
```

### 8.5 DIN数字字体使用

```vue
<template>
  <!-- 统计数字 -->
  <div class="font-din-stat text-primary">
    ¥1,285,600
  </div>

  <!-- 普通数字 -->
  <div class="font-din-number">
    123.45
  </div>
</template>
```

### 8.6 新功能页面开发检查清单

开发新页面时，请确保：

- [ ] 使用 Element Plus 组件而非自定义组件
- [ ] 使用 CSS 变量定义颜色、间距、圆角等
- [ ] 按钮使用正确的 size 属性
- [ ] 表格使用正确的列宽和对齐
- [ ] 表单使用正确的标签和验证样式
- [ ] 图标使用 Icon 组件（Lucide Icons）
- [ ] 响应式设计符合断点规范
- [ ] 页面加载状态有合适的 loading 提示
- [ ] 错误状态有合适的错误提示
- [ ] 空状态有合适的空状态提示

---

## 9. 代码规范

### 9.1 样式书写规范

```scss
// ✅ 推荐：使用CSS变量
.component {
  color: var(--text-primary);
  background: var(--bg-card);
  border-radius: var(--radius-sm);
  padding: var(--space-md);
}

// ❌ 禁止：硬编码颜色值
.component {
  color: #333333;
  background: #ffffff;
  border-radius: 4px;
  padding: 16px;
}
```

### 9.2 组件样式覆盖规范

```vue
<style lang="scss" scoped>
// ✅ 推荐：使用 :deep() 覆盖 Element Plus 组件样式
:deep(.el-button) {
  border-radius: var(--radius-sm);
}

// ❌ 禁止：全局覆盖组件样式
.el-button {
  border-radius: 2px;
}
</style>
```

### 9.3 工具类使用规范

```vue
<template>
  <!-- ✅ 推荐：优先使用工具类 -->
  <div class="flex items-center gap-4 p-4 bg-card rounded-lg">

  <!-- ❌ 不推荐：重复写样式 -->
  <div style="display: flex; padding: 16px; background: white;">
</template>
```

---

## 10. 附录

### 10.1 设计规范速查表

```scss
// 主色
--primary: #1A365D
--primary-dark: #0F2440
--accent: #C49A6C

// 功能色
--success: #2D8A56
--warning: #D4840A
--danger: #C53030
--info: #64748B

// 圆角
--radius-sm: 4px
--radius-base: 6px
--radius-lg: 8px

// 布局
--sidebar-width: 220px
--header-height: 56px
--content-padding: 20px
```

### 10.2 关键文件位置

```
frontend/
├── src/
│   ├── assets/styles/
│   │   ├── theme.scss                  # CSS变量系统
│   │   ├── element-plus-override.scss  # 组件样式覆盖
│   │   └── index.scss                  # 全局样式
│   ├── components/Icon/
│   │   └── index.vue                   # 图标组件
│   ├── views/login/index.vue           # 登录页示例
│   └── layouts/index.vue               # 主布局示例
├── index.html                          # 字体引入
└── preview/
    └── scheme-a-business.html          # 设计预览
```

### 10.3 设计规范文档

```
docs/
├── UI_DESIGN_STANDARD.md               # 本文档（官方规范）
└── UI设计体系优化/
    ├── SCHEME_A_商务精致风.md          # 详细设计方案
    ├── ACCEPTANCE_UI设计体系优化.md    # 验收记录
    └── TODO_UI设计体系优化.md          # 待办事项
```

---

## 版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| v1.3.1 | 2026-02-11 | 操作列link按钮移除图标，纯文字确保单行 |
| v1.3.0 | 2026-02-11 | 表头字号 12px→13px，操作列精简为一行+更多下拉 |
| v1.2.0 | 2026-02-10 | 新增 Plain/Text 按钮规范，修复按钮变体样式对比度 |
| v1.0.0 | 2026-02-09 | 初始版本，定义商务精致风设计规范 |

---

**维护者**：前端开发团队
**反馈渠道**：项目Issue或团队会议
**更新频率**：根据产品需求定期评审更新

---

> ⚠️ **重要提醒**：本设计规范为项目官方标准，所有开发人员必须严格遵照执行。任何对设计规范的修改都需要经过团队评审和正式批准。
