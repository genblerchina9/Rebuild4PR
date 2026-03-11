# 物管通小程序 UI 设计规范 v2.0

> Liquid Glassmorphism + Organic Modernism Design System
> 液态玻璃拟态 + 有机现代主义设计系统

---

## 目录

1. [设计理念](#1-设计理念)
2. [设计原则](#2-设计原则)
3. [色彩系统](#3-色彩系统)
4. [字体系统](#4-字体系统)
5. [间距与圆角](#5-间距与圆角)
6. [阴影系统](#6-阴影系统)
7. [组件规范](#7-组件规范)
8. [页面布局](#8-页面布局)
9. [动画与交互](#9-动画与交互)
10. [实施指南](#10-实施指南)

---

## 1. 设计理念

### 1.1 设计方向

**风格定位**：「液态玻璃拟态 (Liquid Glassmorphism) + 有机现代主义 (Organic Modernism)」

结合 2024-2025 年最流行的设计趋势：
- **液态玻璃**：比传统玻璃拟态更柔和、更有流动感
- **有机曲线**：摒弃硬朗直角，使用超椭圆、连续曲线
- **微重力动效**：轻盈、有弹性的交互动画
- **深邃渐变**：多层次、有深度的色彩过渡

### 1.2 设计目标

| 目标 | 说明 |
|------|------|
| **专业感** | 符合 B 端管理工具的定位，传递可信赖感 |
| **亲和力** | 打破传统管理系统的冰冷感，增加温度 |
| **现代感** | 走在设计趋势前沿，体现技术先进性 |
| **一致性** | 全应用统一的视觉语言，降低认知成本 |

### 1.3 核心记忆点

**「流动的信息卡片」** — 所有信息都承载在具有液态质感的玻璃卡片上，卡片之间通过流畅的动画过渡连接，营造出一个轻盈、有序、有温度的管理空间。

### 1.4 设计风格对比

| 维度 | 传统设计 | v2.0 新设计 |
|------|----------|-------------|
| 背景 | 纯色/简单渐变 | 深邃海洋蓝多层次渐变 |
| 卡片 | 纯白/浅灰 | 液态玻璃半透明效果 |
| 圆角 | 标准圆角 8-16rpx | 超椭圆 24-40rpx |
| 阴影 | 简单投影 | 多层柔和阴影 + 内发光 |
| 动效 | 线性过渡 | 弹性重力动效 |
| 图标 | 单色线性 | 渐变彩色 + 表情符号 |

---

## 2. 设计原则

### 2.1 五大核心原则

#### 1. 一致性 (Consistency)
全应用统一的视觉语言，相同组件在不同页面保持一致表现，建立用户认知模型。

#### 2. 层次性 (Hierarchy)
通过阴影、透明度、色彩建立清晰的视觉层次，引导用户注意力到重要信息。

#### 3. 反馈性 (Feedback)
每个交互都有即时、明确的视觉反馈，让用户感知操作已被系统接收。

#### 4. 克制性 (Restraint)
避免过度装饰，保持界面简洁专业，内容优先于装饰，功能优先于形式。

#### 5. 可达性 (Accessibility)
确保足够的对比度（WCAG 4.5:1）、触控区域（≥88rpx），支持各类用户访问。

### 2.2 设计检查清单

- [ ] 所有卡片使用统一的玻璃效果
- [ ] 按钮具有明确的按压状态（scale 0.96）
- [ ] 文字对比度符合 WCAG 4.5:1 标准
- [ ] 列表具有交错进入动画
- [ ] 页面具有平滑的转场效果
- [ ] 图标风格统一（Emoji + CSS）
- [ ] 颜色使用符合语义（成功绿、警告橙、错误红）
- [ ] 触控区域不小于 88rpx
- [ ] 支持深色模式适配
- [ ] 适配安全区域（刘海屏、底部手势条）

---

## 3. 色彩系统

### 3.1 品牌色 (Brand Colors)

```scss
// 核心品牌渐变 - 深邃海洋蓝
$brand-deep: #1E3A8A;      // 深海蓝 - 用于深色头部
$brand-primary: #3B82F6;   // 主蓝色 - 主要操作色
$brand-light: #60A5FA;     // 天空蓝 - 渐变辅助
$brand-glow: #93C5FD;      // 发光蓝 - 光晕效果

// 品牌渐变
$gradient-brand: linear-gradient(135deg, #1E3A8A 0%, #3B82F6 50%, #60A5FA 100%);
$gradient-brand-soft: linear-gradient(180deg, rgba(59, 130, 246, 0.15) 0%, rgba(59, 130, 246, 0.05) 100%);
```

### 3.2 功能色 (Functional Colors)

| 类型 | 深色 | 主色 | 浅色 | 背景透明度 |
|------|------|------|------|-----------|
| **成功** | #059669 | #10B981 | #6EE7B7 | rgba(16, 185, 129, 0.12) |
| **警告** | #D97706 | #F59E0B | #FCD34D | rgba(245, 158, 11, 0.12) |
| **错误** | #DC2626 | #EF4444 | #FCA5A5 | rgba(239, 68, 68, 0.12) |
| **信息** | #4B5563 | #6B7280 | #9CA3AF | rgba(107, 114, 128, 0.12) |

### 3.3 中性色 (Neutral Colors)

```scss
// 页面背景 - 暖灰调
$bg-primary: #F8FAFC;      // 主背景
$bg-secondary: #F1F5F9;    // 次级背景（筛选栏、输入框）
$bg-tertiary: #E2E8F0;     // 第三层背景（分割线、边框）

// 文字颜色
$text-primary: #0F172A;    // 主文字 - 深 slate
$text-secondary: #475569;  // 次要文字
$text-tertiary: #94A3B8;   // 辅助文字（时间、说明）
$text-inverse: #FFFFFF;    // 反色文字（深色背景上）

// 玻璃效果
$glass-white: rgba(255, 255, 255, 0.75);
$glass-white-soft: rgba(255, 255, 255, 0.5);
$glass-border: rgba(255, 255, 255, 0.6);
```

### 3.4 色彩使用规范

#### 背景使用
- **页面背景**：`$bg-primary` (#F8FAFC)
- **卡片背景**：玻璃效果（rgba + backdrop-filter）
- **头部背景**：品牌渐变（$gradient-brand）
- **筛选栏背景**：`$bg-secondary` (#F1F5F9)

#### 文字使用
- **标题/主要文字**：`$text-primary`
- **正文/描述**：`$text-secondary`
- **辅助说明**：`$text-tertiary`
- **深色背景上**：`$text-inverse`

#### 状态色使用
- **成功/完成**：绿色系（#10B981）
- **警告/待处理**：橙色系（#F59E0B）
- **错误/紧急**：红色系（#EF4444）
- **进行中/信息**：蓝色系（#3B82F6）

---

## 4. 字体系统

### 4.1 字体选择

```scss
// 字体栈
$font-family-base: 'PingFang SC', 'Noto Sans SC', -apple-system, BlinkMacSystemFont, sans-serif;
$font-family-mono: 'SF Mono', 'Monaco', 'Consolas', monospace;
```

### 4.2 字号规范

| 层级 | 字号 | 用途 |
|------|------|------|
| **Hero** | 56rpx | 超大标题（登录页 Logo） |
| **Display** | 48rpx | 展示标题（KPI 数值） |
| **Headline** | 40rpx | 页面标题 |
| **Title-1** | 36rpx | 一级标题 |
| **Title-2** | 32rpx | 二级标题（卡片标题） |
| **Title-3** | 28rpx | 三级标题（列表项标题） |
| **Body** | 28rpx | 正文 |
| **Body-Small** | 26rpx | 小正文 |
| **Caption** | 24rpx | 说明文字 |
| **Micro** | 22rpx | 微型文字（徽章、标签） |

### 4.3 字重规范

```scss
$weight-regular: 400;   // 正文
$weight-medium: 500;    // 按钮、标签
$weight-semibold: 600;  // 标题、强调
$weight-bold: 700;      // 大标题、数值
```

### 4.4 行高规范

```scss
$leading-tight: 1.25;    // 标题
$leading-normal: 1.5;    // 正文
$leading-relaxed: 1.75;  // 段落
```

---

## 5. 间距与圆角

### 5.1 间距系统

基于 8rpx 基准单位：

```scss
$space-1: 8rpx;      // 紧凑间距（图标内边距）
$space-2: 16rpx;     // 小间距（组件内间距）
$space-3: 24rpx;     // 中间距（卡片内边距）
$space-4: 32rpx;     // 大间距（页面边距）
$space-5: 40rpx;     // 超大间距
$space-6: 48rpx;     // 区块间距
$space-8: 64rpx;     // 大区块间距
```

### 5.2 页面边距

```scss
$page-padding-x: 32rpx;  // 水平边距
$page-padding-y: 24rpx;  // 垂直边距
```

### 5.3 圆角系统

```scss
$radius-sm: 12rpx;       // 小圆角 - 按钮、标签
$radius-md: 16rpx;       // 中圆角 - 输入框、小卡片
$radius-lg: 24rpx;       // 大圆角 - 卡片
$radius-xl: 32rpx;       // 超大圆角 - 大卡片、模态框
$radius-2xl: 40rpx;      // 2倍圆角 - 特殊卡片
$radius-full: 9999rpx;   // 完全圆角 - 胶囊按钮
```

### 5.4 超椭圆效果

使用百分比圆角实现 iOS 风格的连续曲率：

```scss
border-radius: 30%;  // 超椭圆形状
```

---

## 6. 阴影系统

### 6.1 基础阴影

```scss
// 柔和阴影
$shadow-sm: 0 2rpx 8rpx rgba(0, 0, 0, 0.04);
$shadow-md: 0 4rpx 16rpx rgba(0, 0, 0, 0.06);
$shadow-lg: 0 8rpx 32rpx rgba(0, 0, 0, 0.08);
$shadow-xl: 0 16rpx 48rpx rgba(0, 0, 0, 0.12);
```

### 6.2 品牌光晕

```scss
$shadow-glow-sm: 0 0 20rpx rgba(59, 130, 246, 0.3);
$shadow-glow-md: 0 0 40rpx rgba(59, 130, 246, 0.25);
```

### 6.3 复合阴影（玻璃卡片）

```scss
$shadow-glass:
  0 4rpx 24rpx rgba(0, 0, 0, 0.05),    // 外部阴影
  inset 0 1rpx 0 rgba(255, 255, 255, 0.8);  // 内发光
```

---

## 7. 组件规范

### 7.1 液态卡片 (LiquidCard)

**设计特征**：
- 超大圆角（24-32rpx）
- 连续曲率边框
- 多层次玻璃效果
- 悬浮阴影

**SCSS 实现**：

```scss
@mixin liquid-card {
  background: linear-gradient(135deg,
    rgba(255, 255, 255, 0.9) 0%,
    rgba(255, 255, 255, 0.75) 100%
  );
  backdrop-filter: blur(40rpx);
  -webkit-backdrop-filter: blur(40rpx);
  border-radius: $radius-xl;
  border: 1rpx solid rgba(255, 255, 255, 0.7);
  box-shadow:
    0 4rpx 24rpx rgba(0, 0, 0, 0.05),
    inset 0 1rpx 0 rgba(255, 255, 255, 0.8);
}

.liquid-card {
  @include liquid-card;
  padding: $card-padding-lg;
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.3s ease;

  &:active {
    transform: scale(0.96);
    box-shadow: $shadow-md;
  }
}
```

### 7.2 气泡按钮 (BubbleButton)

**设计特征**：
- 胶囊形状（完全圆角）
- 柔和渐变背景
- 悬浮光晕效果
- 点击涟漪动画

**变体**：

| 变体 | 背景 | 用途 |
|------|------|------|
| **Primary** | 品牌渐变 | 主要操作 |
| **Secondary** | $bg-secondary | 次要操作 |
| **Ghost** | 透明 + 边框 | 辅助操作 |
| **Floating** | 品牌渐变 + 圆形 | 悬浮操作按钮 |

**SCSS 实现**：

```scss
.bubble-btn {
  height: 80rpx;
  padding: 0 48rpx;
  border-radius: $radius-full;
  font-weight: $weight-semibold;
  font-size: $text-body;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);

  &--primary {
    background: $gradient-brand;
    color: $text-inverse;
    box-shadow: 0 8rpx 24rpx rgba(59, 130, 246, 0.35);

    &:active {
      transform: scale(0.96);
      box-shadow: 0 4rpx 12rpx rgba(59, 130, 246, 0.25);
    }
  }

  &--floating {
    width: 112rpx;
    height: 112rpx;
    padding: 0;
    border-radius: 50%;
    box-shadow: 0 8rpx 32rpx rgba(59, 130, 246, 0.4);
  }
}
```

### 7.3 状态标签 (StatusBadge)

**设计特征**：
- 圆点 + 文字组合
- 柔和背景色
- 微动画（呼吸效果）

**类型**：

| 类型 | 背景 | 文字色 |
|------|------|--------|
| Success | rgba(16, 185, 129, 0.12) | #10B981 |
| Warning | rgba(245, 158, 11, 0.12) | #F59E0B |
| Error | rgba(239, 68, 68, 0.12) | #EF4444 |
| Primary | rgba(59, 130, 246, 0.12) | #3B82F6 |

**SCSS 实现**：

```scss
.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 20rpx;
  border-radius: $radius-full;
  font-size: $text-micro;
  font-weight: $weight-medium;

  &::before {
    content: '';
    width: 16rpx;
    height: 16rpx;
    border-radius: 50%;
    animation: pulse 2s ease-in-out infinite;
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.7; transform: scale(0.9); }
}
```

### 7.4 数据指标卡 (MetricCard)

**设计特征**：
- 大号数字展示
- 趋势指示器
- 玻璃背景
- 悬停微抬升

**SCSS 实现**：

```scss
.metric-card {
  @include liquid-card;
  padding: 24rpx;
  position: relative;
  overflow: hidden;

  &__value {
    font-size: $text-display;
    font-weight: $weight-bold;
    color: var(--text-primary);
    font-family: $font-mono;
  }

  &__label {
    font-size: $text-caption;
    color: var(--text-tertiary);
    margin-top: 8rpx;
  }

  &__trend {
    position: absolute;
    top: 20rpx;
    right: 20rpx;
    font-size: $text-caption;
    font-weight: $weight-semibold;
    padding: 4rpx 12rpx;
    border-radius: 20rpx;

    &--up {
      color: var(--success);
      background: rgba(16, 185, 129, 0.1);
    }
  }
}
```

### 7.5 待办项卡片 (TodoCard)

**设计特征**：
- 左侧彩色指示条（渐变）
- 玻璃背景
- 图标 + 内容 + 徽章
- 按压反馈

**SCSS 实现**：

```scss
.todo-item {
  @include liquid-card;
  border-radius: $radius-lg;
  padding: 24rpx;
  display: flex;
  align-items: center;
  gap: 16rpx;
  position: relative;
  overflow: hidden;

  &__indicator {
    position: absolute;
    left: 0;
    top: 0;
    bottom: 0;
    width: 6rpx;
    border-radius: $radius-lg 0 0 $radius-lg;

    &--urgent {
      background: linear-gradient(180deg, var(--error) 0%, var(--error-light) 100%);
    }
    &--normal {
      background: linear-gradient(180deg, var(--brand-primary) 0%, var(--brand-light) 100%);
    }
  }
}
```

---

## 8. 页面布局

### 8.1 首页工作台 (Home)

#### 布局结构

```
┌─────────────────────────────────────────┐
│  液态玻璃头部 (200rpx)                   │
│  ├─ 深海蓝渐变背景                      │
│  ├─ 装饰性光晕图案                      │
│  ├─ 用户问候语                          │
│  └─ 头像 + 日期                          │
├─────────────────────────────────────────┤
│  KPI 指标区域                            │
│  ├─ 2x2 网格布局（负边距重叠头部）        │
│  ├─ 液态玻璃卡片                        │
│  └─ 数据指标 + 趋势                     │
├─────────────────────────────────────────┤
│  快捷入口区域                            │
│  ├─ 2行4列网格                          │
│  ├─ Emoji 图标 + 渐变背景               │
│  └─ 玻璃质感按钮                        │
├─────────────────────────────────────────┤
│  待办事项区域                            │
│  ├─ 顶部胶囊筛选标签                    │
│  ├─ 待办列表（液态卡片）                │
│  └─ 左侧渐变指示条                      │
├─────────────────────────────────────────┤
│  TabBar（玻璃效果）                     │
└─────────────────────────────────────────┘
```

#### 视觉规范

**头部区域**：
```scss
.liquid-header {
  background: linear-gradient(165deg,
    #1E3A8A 0%,
    #3B82F6 40%,
    #60A5FA 100%
  );
  border-radius: 0 0 48px 48px;
  padding: 40px 20px 80px;

  // 装饰光晕
  &::before {
    content: '';
    position: absolute;
    top: -100px;
    right: -50px;
    width: 300px;
    height: 300px;
    background: radial-gradient(circle,
      rgba(255, 255, 255, 0.15) 0%,
      transparent 60%
    );
  }
}
```

**KPI 卡片网格**：
```scss
.kpi-container {
  margin: -50px 16px 24px;  // 负边距重叠头部
  position: relative;
  z-index: 10;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}
```

### 8.2 列表页 (List)

#### 布局结构

```
┌─────────────────────────────────────────┐
│  顶部导航栏                              │
├─────────────────────────────────────────┤
│  搜索栏（圆角输入框）                    │
├─────────────────────────────────────────┤
│  筛选标签（横向滚动）                    │
├─────────────────────────────────────────┤
│  列表内容区                              │
│  ├─ 下拉刷新指示器                       │
│  ├─ 液态玻璃卡片列表                     │
│  │  ├─ 左侧渐变指示条                    │
│  │  ├─ 状态徽章                          │
│  │  └─ 操作按钮                          │
│  └─ 加载更多                             │
├─────────────────────────────────────────┤
│  TabBar                                  │
└─────────────────────────────────────────┘
```

#### 筛选标签样式

```scss
.filter-bar {
  display: flex;
  gap: 8rpx;
  padding: 12rpx 32rpx;
  overflow-x: auto;

  &__item {
    padding: 12rpx 28rpx;
    border-radius: $radius-full;
    font-size: $text-caption;
    font-weight: $weight-medium;
    color: $text-secondary;
    background: $bg-secondary;
    white-space: nowrap;
    transition: all 0.25s ease;

    &--active {
      background: $brand-primary;
      color: $text-inverse;
      box-shadow: 0 4rpx 16rpx rgba(59, 130, 246, 0.3);
    }
  }
}
```

### 8.3 详情页 (Detail)

#### 布局结构

```
┌─────────────────────────────────────────┐
│  深色渐变头部                            │
│  ├─ 导航栏                               │
│  ├─ 状态图标 + 状态文字                  │
│  ├─ 标题                                 │
│  └─ 编号                                 │
├─────────────────────────────────────────┤
│  内容区域（负边距重叠）                  │
│  ├─ 信息卡片（玻璃效果）                 │
│  ├─ 描述卡片                             │
│  ├─ 图片网格                             │
│  ├─ 时间线组件                           │
│  └─ 处理人信息                           │
├─────────────────────────────────────────┤
│  底部操作栏（玻璃效果）                  │
│  └─ 主要/次要操作按钮                    │
└─────────────────────────────────────────┘
```

---

## 9. 动画与交互

### 9.1 页面转场动画

```scss
// 页面进入
@keyframes pageEnter {
  from {
    opacity: 0;
    transform: translateY(40rpx);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.page-enter {
  animation: pageEnter 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
}

// 页面退出
@keyframes pageExit {
  from {
    opacity: 1;
    transform: translateY(0);
  }
  to {
    opacity: 0;
    transform: translateY(-20rpx);
  }
}
```

### 9.2 列表项交错动画

```scss
@keyframes listItemEnter {
  from {
    opacity: 0;
    transform: translateY(30rpx) scale(0.95);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}

.list-item {
  animation: listItemEnter 0.4s cubic-bezier(0.34, 1.56, 0.64, 1) forwards;
  animation-delay: calc(var(--index) * 0.05s);
  opacity: 0;
}
```

### 9.3 卡片悬浮效果

```scss
.card-hover {
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1),
              box-shadow 0.3s ease;

  &:hover {
    transform: translateY(-4rpx);
    box-shadow: 0 12rpx 40rpx rgba(0, 0, 0, 0.12);
  }

  &:active {
    transform: translateY(0) scale(0.98);
  }
}
```

### 9.4 按钮涟漪效果

```scss
.ripple-btn {
  position: relative;
  overflow: hidden;

  &::after {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 0;
    height: 0;
    background: rgba(255, 255, 255, 0.3);
    border-radius: 50%;
    transform: translate(-50%, -50%);
    transition: width 0.6s, height 0.6s;
  }

  &:active::after {
    width: 300%;
    height: 300%;
  }
}
```

### 9.5 Logo 呼吸动画

```scss
@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10rpx); }
}

.logo-icon {
  animation: float 3s ease-in-out infinite;
}
```

---

## 10. 实施指南

### 10.1 优先级排序

**P0 - 核心样式（必须优先完成）**：
1. 更新 `uni.scss` 变量系统
2. 重构 `GlassCard` 组件
3. 更新首页工作台页面样式
4. 统一按钮组件

**P1 - 重要组件（第二批次）**：
1. 列表卡片样式更新
2. 表单输入组件
3. 状态标签组件
4. TabBar 样式优化

**P2 - 增强体验（第三批次）**：
1. 页面转场动画
2. 列表交错动画
3. 骨架屏加载
4. 微交互细节

### 10.2 文件变更清单

| 文件 | 变更类型 | 优先级 |
|------|----------|--------|
| `uni.scss` | 完全重写 | P0 |
| `App.vue` | 样式更新 | P0 |
| `components/GlassCard/index.vue` | 重构 | P0 |
| `components/StatusTag/index.vue` | 重构 | P0 |
| `components/KpiCard.vue` | 样式更新 | P0 |
| `components/TodoCard.vue` | 样式更新 | P0 |
| `pages/home/index.vue` | 完全重写样式 | P0 |
| `pages/workorder/list.vue` | 样式更新 | P1 |
| `pages/message/index.vue` | 样式更新 | P1 |
| `pages/profile/index.vue` | 样式更新 | P1 |

### 10.3 技术实现要点

#### 玻璃效果兼容性

```scss
// 基础玻璃效果
.glass {
  background: rgba(255, 255, 255, 0.75);
  backdrop-filter: blur(40rpx);
  -webkit-backdrop-filter: blur(40rpx);  // iOS 兼容
  border: 1rpx solid rgba(255, 255, 255, 0.6);
}

// 降级方案（不支持 backdrop-filter 的浏览器）
@supports not (backdrop-filter: blur(40rpx)) {
  .glass {
    background: rgba(255, 255, 255, 0.95);
  }
}
```

#### 安全区域适配

```scss
// 底部安全区域
.safe-area-bottom {
  padding-bottom: constant(safe-area-inset-bottom);  // iOS < 11.2
  padding-bottom: env(safe-area-inset-bottom);       // iOS >= 11.2
}

// 顶部刘海屏
.notch-padding {
  padding-top: constant(safe-area-inset-top);
  padding-top: env(safe-area-inset-top);
}
```

#### 性能优化

1. **减少重绘**：使用 `transform` 和 `opacity` 进行动画
2. **GPU 加速**：对动画元素添加 `will-change: transform`
3. **延迟加载**：图片懒加载，骨架屏占位
4. **减少模糊层级**：backdrop-filter 会增加 GPU 负担，适度使用

### 10.4 验收标准

- [ ] 所有页面视觉风格统一
- [ ] 玻璃效果在各机型正常显示
- [ ] 动画流畅（60fps）
- [ ] 触控区域符合规范（≥88rpx）
- [ ] 文字对比度符合 WCAG 标准
- [ ] 适配 iPhone 全系列（包括刘海屏、灵动岛）
- [ ] 适配 Android 主流机型
- [ ] 暗黑模式基础适配

---

## 附录

### A. 参考资源

- **Apple Design Resources** - iOS 玻璃拟态效果
- **Material Design 3** - 动态色彩与圆角系统
- **Linear App** - 精致的卡片与动画
- **Raycast** - 命令面板的交互设计

### B. 更新日志

| 版本 | 日期 | 更新内容 |
|------|------|----------|
| v2.0 | 2026-03-11 | 全新设计系统，液态玻璃拟态风格 |

### C. 设计团队

- **设计负责人**：AI Design Assistant
- **项目**：物管通小程序 UI 升级
- **文档版本**：v2.0

---

**文档结束**
