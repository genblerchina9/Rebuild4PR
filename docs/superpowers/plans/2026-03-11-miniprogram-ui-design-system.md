# 小程序 UI 设计系统实施计划

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 基于风格C（玻璃拟态+渐变）创建完整的设计系统，包括设计规范和可复用组件库

**Architecture:** 使用 uni-app + uView Plus，通过 SCSS 变量统一管理设计系统，创建基础组件封装样式，确保所有页面风格一致

**Tech Stack:** uni-app, uView Plus, SCSS, Vue 3

---

## 文件结构

```
miniprogram/src/
├── uni.scss                      # 设计系统变量（更新）
├── components/                   # 公共组件
│   ├── GlassCard/              # 玻璃卡片组件
│   ├── StatusTag/              # 状态标签组件
│   └── KpiCard/               # KPI卡片组件（已有，需适配）
├── pages/home/index.vue         # 首页工作台（更新样式）
├── pages/workorder/list.vue     # 工单列表（更新样式）
├── pages/approval/list.vue      # 审批列表（更新样式）
└── App.vue                     # 全局样式
```

---

## Chunk 1: 设计系统基础

### Task 1: 更新 uni.scss 设计变量

**Files:**
- Modify: `miniprogram/src/uni.scss:1-131`

- [ ] **Step 1: 备份现有 uni.scss**

- [ ] **Step 2: 更新颜色变量为风格C**

```scss
/* 品牌色 - 风格C */
$brand-primary: #2B5AED;
$brand-primary-light: #5B8DEF;
$brand-gradient: linear-gradient(135deg, #2B5AED 0%, #5B8DEF 50%, #7BA4FF 100%);

/* 功能色 */
$color-success: #00C48C;
$color-warning: #FFB800;
$color-danger: #FF4757;
$color-accent: #FF6B35;
$color-info: #748DA6;

/* 背景色 - 浅色模式 */
$bg-page: #F0F2F5;
$bg-card: rgba(255, 255, 255, 0.7);
$bg-glass: rgba(255, 255, 255, 0.7);

/* 文字色 */
$text-primary: #1A1A2E;
$text-secondary: #8E8EA0;
$text-tertiary: #B8B8CC;

/* 边框色 */
$border-color: rgba(255, 255, 255, 0.5);

/* 圆角 - 风格C */
$radius-sm: 12px;
$radius-md: 16px;
$radius-lg: 18px;
$radius-xl: 24px;

/* 阴影 */
$shadow-card: 0 4px 16px rgba(0, 0, 0, 0.08);
$shadow-glass: 0 8px 32px rgba(43, 90, 237, 0.15);
```

- [ ] **Step 3: 提交代码**

```bash
git add miniprogram/src/uni.scss
git commit -m "feat(design): 更新设计系统变量为风格C"
```

---

### Task 2: 创建 GlassCard 玻璃卡片组件

**Files:**
- Create: `miniprogram/src/components/GlassCard/index.vue`
- Create: `miniprogram/src/components/GlassCard/index.scss`

- [ ] **Step 1: 创建 GlassCard 组件**

```vue
<template>
  <view class="glass-card" :class="{ 'glass-card--small': small }">
    <slot></slot>
  </view>
</template>

<script setup>
defineProps({
  small: { type: Boolean, default: false }
})
</script>

<style lang="scss" scoped>
.glass-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-radius: $radius-lg;
  padding: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: $shadow-card;

  &--small {
    padding: 16rpx;
    border-radius: $radius-sm;
  }
}
</style>
```

- [ ] **Step 2: 提交代码**

```bash
git add miniprogram/src/components/GlassCard/
git commit -m "feat(component): 添加 GlassCard 玻璃卡片组件"
```

---

## Chunk 2: 业务组件

### Task 3: 创建 StatusTag 状态标签组件

**Files:**
- Create: `miniprogram/src/components/StatusTag/index.vue`
- Create: `miniprogram/src/components/StatusTag/index.scss`

- [ ] **Step 1: 创建 StatusTag 组件**

```vue
<template>
  <view class="status-tag" :class="[`status-tag--${type}`]">
    <slot></slot>
  </view>
</template>

<script setup>
defineProps({
  type: { type: String, default: 'default', validator: v => ['default', 'pending', 'processing', 'done', 'urgent'].includes(v) }
})
</script>

<style lang="scss" scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 500;

  &--default {
    background: rgba(116, 141, 166, 0.15);
    color: #748DA6;
  }
  &--pending {
    background: rgba(255, 184, 0, 0.15);
    color: #CC9400;
  }
  &--processing {
    background: rgba(43, 90, 237, 0.15);
    color: $brand-primary;
  }
  &--done {
    background: rgba(0, 196, 140, 0.15);
    color: $color-success;
  }
  &--urgent {
    background: rgba(255, 71, 87, 0.15);
    color: $color-danger;
  }
}
</style>
```

- [ ] **Step 2: 提交代码**

```bash
git add miniprogram/src/components/StatusTag/
git commit -m "feat(component): 添加 StatusTag 状态标签组件"
```

---

### Task 4: 适配 KpiCard 组件

**Files:**
- Modify: `miniprogram/src/components/KpiCard.vue:1-80`

- [ ] **Step 1: 更新 KpiCard 样式**

```scss
// 更新 KpiCard 组件样式匹配风格C
.kpi-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px);
  border-radius: $radius-md;
  padding: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);

  .kpi-value {
    font-size: 48rpx;
    font-weight: 700;

    &.blue { color: $brand-primary; }
    &.orange { color: $color-accent; }
    &.green { color: $color-success; }
    &.red { color: $color-danger; }
  }
}
```

- [ ] **Step 2: 提交代码**

```bash
git add miniprogram/src/components/KpiCard.vue
git commit -m "feat(component): 适配 KpiCard 组件为风格C"
```

---

## Chunk 3: 页面样式更新

### Task 5: 更新首页工作台样式

**Files:**
- Modify: `miniprogram/src/pages/home/index.vue:1000-1100`

- [ ] **Step 1: 更新首页 header 样式**

```scss
// 头部渐变背景
.header-gradient {
  background: linear-gradient(135deg, #2B5AED 0%, #5B8DEF 50%, #7BA4FF 100%);
  border-radius: 0 0 32rpx 32rpx;
  padding: 120rpx 32rpx 40rpx;
  position: relative;
  overflow: hidden;

  &::before {
    content: '';
    position: absolute;
    top: -50%;
    right: -50%;
    width: 200%;
    height: 200%;
    background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, transparent 50%);
  }
}
```

- [ ] **Step 2: 提交代码**

```bash
git add miniprogram/src/pages/home/index.vue
git commit -m "feat(home): 更新首页工作台为风格C"
```

---

### Task 6: 更新工单列表样式

**Files:**
- Modify: `miniprogram/src/pages/workorder/list.vue`

- [ ] **Step 1: 更新列表卡片样式**

```scss
.workorder-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  border-radius: $radius-md;
  padding: 24rpx;
  margin: 16rpx 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
}
```

- [ ] **Step 2: 提交代码**

```bash
git add miniprogram/src/pages/workorder/list.vue
git commit -m "feat(workorder): 更新工单列表为风格C"
```

---

### Task 7: 更新审批列表样式

**Files:**
- Modify: `miniprogram/src/pagesApproval/approval/list.vue`

- [ ] **Step 1: 更新审批卡片样式**

```scss
.approval-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20px);
  border-radius: $radius-md;
  padding: 24rpx;
  margin: 16rpx 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
}
```

- [ ] **Step 2: 提交代码**

```bash
git add miniprogram/src/pagesApproval/approval/list.vue
git commit -m "feat(approval): 更新审批列表为风格C"
```

---

## Chunk 4: 设计规范文档

### Task 8: 创建设计规范文档

**Files:**
- Create: `docs/小程序UI设计/风格C-设计规范.md`

- [ ] **Step 1: 创建设计规范文档**

```markdown
# 风格C - 玻璃拟态+渐变 设计规范

## 概述
基于风格C的设计系统，适用于物管通小程序。特点：毛玻璃效果、品牌渐变、时尚质感。

## 颜色系统

### 品牌色
| 变量 | 值 | 用途 |
|------|-----|------|
| $brand-primary | #2B5AED | 主按钮、选中状态 |
| $brand-primary-light | #5B8DEF | 渐变辅助色 |
| $brand-gradient | linear-gradient(135deg, #2B5AED 0%, #5B8DEF 50%, #7BA4FF 100%) | 头部背景 |

### 功能色
| 变量 | 值 | 用途 |
|------|-----|------|
| $color-success | #00C48C | 完成状态 |
| $color-warning | #FFB800 | 警告/待处理 |
| $color-danger | #FF4757 | 紧急/删除 |
| $color-accent | #FF6B35 | 强调/进行中 |

## 组件规范

### 玻璃卡片
- 背景: rgba(255, 255, 255, 0.7)
- backdrop-filter: blur(20px)
- 边框: 1rpx solid rgba(255, 255, 255, 0.5)
- 圆角: 18rpx ($radius-lg)
- 阴影: 0 4rpx 16rpx rgba(0, 0, 0, 0.08)

### 状态标签
- 圆角: 20rpx
- 内边距: 4rpx 16rpx
- 字号: 22rpx

## 页面布局

### 头部
- 渐变背景覆盖顶部
- 固定高度约 300rpx

### 列表
- 卡片间距: 16rpx
- 卡片内边距: 24rpx
```

- [ ] **Step 2: 提交文档**

```bash
git add docs/小程序UI设计/风格C-设计规范.md
git commit -m "docs: 添加风格C设计规范文档"
```

---

## 执行说明

1. 按顺序执行每个 Chunk
2. 每个 Task 完成后验证样式效果
3. 遇到问题记录到 `docs/superpowers/plans/2026-03-11-miniprogram-ui-design-system.md`

---

## 验收标准

- [ ] uni.scss 变量更新完成
- [ ] GlassCard 组件可复用
- [ ] StatusTag 组件可复用
- [ ] KpiCard 组件适配风格C
- [ ] 首页工作台样式更新
- [ ] 工单列表样式更新
- [ ] 审批列表样式更新
- [ ] 设计规范文档完成
