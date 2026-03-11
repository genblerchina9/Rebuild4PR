# 风格C - 玻璃拟态+渐变 设计规范

> 物管通小程序 UI 设计系统 | 更新日期：2026-03-11

## 概述

基于风格 C（玻璃拟态 + 品牌渐变）的设计系统，适用于物管通小程序。特点：毛玻璃效果、品牌渐变、时尚质感。

---

## 颜色系统 ✅ 已统一

### 品牌色 ✅

| 变量 | 值 | 用途 |
|------|-----|------|
| `$brand-primary` | #2563EB | 主按钮、选中状态、链接 |
| `$brand-primary-light` | #3B82F6 | 渐变辅助色 |
| `$brand-gradient` | linear-gradient(135deg, #2563EB 0%, #3B82F6 50%, #60A5FA 100%) | 头部背景、强调区域 |

### 功能色 ✅

| 变量 | 值 | 用途 |
|------|-----|------|
| `$color-success` | #10B981 | 完成状态、成功提示 |
| `$color-warning` | #F59E0B | 警告、待处理 |
| `$color-danger` | #EF4444 | 紧急、删除、错误 |
| `$color-accent` | #7C3AED | 进行中、强调 |
| `$color-info` | #64748B | 信息、未处理 |

### 背景色

| 变量 | 值 | 用途 |
|------|-----|------|
| `$bg-page` | #F0F2F5 | 页面背景 |
| `$bg-card` | rgba(255, 255, 255, 0.7) | 卡片背景（玻璃效果） |
| `$bg-glass` | rgba(255, 255, 255, 0.7) | 毛玻璃背景 |

### 文字色

| 变量 | 值 | 用途 |
|------|-----|------|
| `$text-primary` | #1A1A2E | 主要文字 |
| `$text-secondary` | #8E8EA0 | 次要文字 |
| `$text-muted` | #B8B8CC | 辅助文字、占位符 |

---

## 组件规范

### 玻璃卡片 (GlassCard)

```scss
.glass-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20rpx);
  border-radius: 18rpx;
  padding: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.08);
}
```

### 状态标签 (StatusTag)

```scss
.status-tag {
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 500;
}

/* 类型变体 */
.status-tag--pending {
  background: rgba(255, 184, 0, 0.15);
  color: #CC9400;
}
.status-tag--processing {
  background: rgba(43, 90, 237, 0.15);
  color: #2B5AED;
}
.status-tag--done {
  background: rgba(0, 196, 140, 0.15);
  color: #00C48C;
}
.status-tag--urgent {
  background: rgba(255, 71, 87, 0.15);
  color: #FF4757;
}
```

### KPI 卡片 (KpiCard)

```scss
.kpi-card {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20rpx);
  border-radius: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  padding: 24rpx;
}

/* 颜色变体 */
.kpi-value--blue { color: $brand-primary; }
.kpi-value--orange { color: $color-accent; }
.kpi-value--green { color: $color-success; }
.kpi-value--red { color: $color-danger; }
```

### 待办卡片 (TodoCard)

```scss
.todo-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20rpx);
  border-radius: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.08);
}
```

---

## 页面布局

### 头部区域

```scss
.header-gradient {
  background: linear-gradient(135deg, #2B5AED 0%, #5B8DEF 50%, #7BA4FF 100%);
  border-radius: 0 0 32rpx 32rpx;
  padding: 120rpx 32rpx 40rpx;
  position: relative;
  overflow: hidden;
}

/* 毛玻璃装饰 */
.header-gradient::before {
  content: '';
  position: absolute;
  top: -50%;
  right: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle, rgba(255,255,255,0.1) 0%, transparent 50%);
}
```

### 列表卡片

```scss
.list-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20rpx);
  border-radius: 24rpx;
  padding: 24rpx;
  margin: 16rpx 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
}
```

---

## 间距规范

| 变量 | 值 | 用途 |
|------|-----|------|
| `$spacing-xs` | 8rpx | 紧凑间距 |
| `$spacing-sm` | 16rpx | 组件内间距 |
| `$spacing-md` | 24rpx | 卡片间距 |
| `$spacing-lg` | 32rpx | 区块间距 |
| `$spacing-xl` | 48rpx | 大区块间距 |

---

## 圆角规范

| 变量 | 值 | 用途 |
|------|-----|------|
| `$radius-sm` | 12rpx | 小按钮、标签 |
| `$radius-md` | 16rpx | 卡片、输入框 |
| `$radius-lg` | 18rpx | 玻璃卡片 |
| `$radius-xl` | 24rpx | 大卡片、头部 |
| `$radius-full` | 999rpx | 胶囊按钮 |

---

## 阴影规范

| 变量 | 值 | 用途 |
|------|-----|------|
| `$shadow-card` | 0 4rpx 16rpx rgba(0, 0, 0, 0.08) | 卡片阴影 |
| `$shadow-glass` | 0 8rpx 32rpx rgba(43, 90, 237, 0.15) | 玻璃阴影 |
| `$shadow-btn` | 0 4rpx 16rpx rgba(43, 90, 237, 0.24) | 按钮阴影 |

---

## 已更新组件列表 ✅

| 组件 | 路径 | 状态 |
|------|------|------|
| GlassCard | components/GlassCard/index.vue | ✅ 新增 |
| StatusTag | components/StatusTag/index.vue | ✅ 新增 |
| KpiCard | components/KpiCard.vue | ✅ 适配 |
| TodoCard | components/TodoCard.vue | ✅ 适配 |
| AppIcon | components/AppIcon/index.vue | ✅ 新增 |
| 首页工作台 | pages/home/index.vue | ✅ 适配 |

## 待完成项目 ⚠️

| 项目 | 状态 | 说明 |
|------|------|------|
| TabBar 图标 | ⚠️ 需手动创建 | 需要在 `static/tab/` 目录下创建 8 个 PNG 图标文件 (81x81px) |
| 快捷操作图标 | ✅ 已统一颜色 | 渐变背景待适配 |

---

## 使用示例

### 使用 GlassCard

```vue
<GlassCard>
  <view>卡片内容</view>
</GlassCard>

<GlassCard :small="true">
  <view>小卡片</view>
</GlassCard>
```

### 使用 StatusTag

```vue
<StatusTag type="pending">待处理</StatusTag>
<StatusTag type="done">已完成</StatusTag>
<StatusTag type="urgent">紧急</StatusTag>
```

### 使用 KpiCard

```vue
<KpiCard value="12" label="待处理工单" color="blue" />
<KpiCard value="3" label="紧急工单" color="red" />
```

---

## 设计原则

1. **玻璃效果**：所有卡片使用 `backdrop-filter: blur(20rpx)` 实现毛玻璃效果
2. **半透明背景**：卡片背景使用 `rgba(255, 255, 255, 0.7)` 半透明白色
3. **微妙边框**：使用 `1rpx solid rgba(255, 255, 255, 0.5)` 增加层次感
4. **品牌渐变**：头部使用三色渐变 `#2B5AED → #5B8DEF → #7BA4FF`
5. **柔和阴影**：使用更柔和的阴影 `0 4rpx 16rpx rgba(0, 0, 0, 0.08)`

---

*最后更新：2026-03-11*
