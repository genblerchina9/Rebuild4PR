# UI_DESIGN_购物中心运营管理系统

## 设计概述

本文档定义了购物中心运营管理系统的UI设计规范，采用**扁平化Material Design风格**，为整个系统提供统一、直观、易用的用户界面设计指导。

## 设计原则

### 1. 扁平化Material设计原则
- **简洁明了**: 去除多余的装饰，突出内容和功能
- **层次清晰**: 通过阴影、层级来区分信息优先级
- **动画自然**: 使用Material Design的动画原则
- **响应式设计**: 适配不同设备屏幕尺寸

### 2. 一致性原则
- **视觉一致**: 统一的颜色、字体、间距规范
- **交互一致**: 相同功能在不同页面有相同的交互方式
- **布局一致**: 相同类型页面采用相似的布局结构

### 3. 可用性原则
- **易于学习**: 符合用户认知习惯
- **易于操作**: 减少操作步骤，提供快捷方式
- **易于理解**: 清晰的标识和提示信息

## 颜色系统

### 主色调
```scss
// 主色 - 蓝色系
$primary: #1976D2;        // 主色
$primary-light: #42A5F5;  // 主色浅色
$primary-dark: #1565C0;   // 主色深色

// 辅助色
$secondary: #6C757D;      // 辅助色
$secondary-light: #868E96; // 辅助色浅色
$secondary-dark: #495057;  // 辅助色深色
```

### 功能色
```scss
// 成功色
$success: #28A745;
$success-bg: #D4EDDA;
$success-border: #C3E6CB;

// 警告色
$warning: #FFC107;
$warning-bg: #FFF3CD;
$warning-border: #FFEAA7;

// 危险色
$danger: #DC3545;
$danger-bg: #F8D7DA;
$danger-border: #F5C6CB;

// 信息色
$info: #17A2B8;
$info-bg: #D1ECF1;
$info-border: #BEE5EB;
```

### 中性色
```scss
// 文本色
$text-primary: #212529;     // 主文本
$text-secondary: #6C757D;   // 次要文本
$text-muted: #ADB5BD;        // 辅助文本
$text-disabled: #E9ECEF;     // 禁用文本

// 背景色
$bg-primary: #FFFFFF;         // 主背景
$bg-secondary: #F8F9FA;     // 次要背景
$bg-tertiary: #E9ECEF;      // 三级背景
$bg-disabled: #F8F9FA;       // 禁用背景

// 边框色
$border-primary: #DEE2E6;     // 主边框
$border-secondary: #CED4DA;   // 次要边框
$border-light: #F1F3F4;       // 浅边框
```

## 字体系统

### 字体族
```scss
// 中文字体
$font-family-zh: "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "微软雅黑", sans-serif;

// 英文字体
$font-family-en: "Helvetica Neue", Helvetica, Arial, sans-serif;

// 等宽字体
$font-family-mono: "SF Mono", Monaco, Inconsolata, "Roboto Mono", monospace;
```

### 字号规范
```scss
$font-size-xs: 12px;    // 超小号文字
$font-size-sm: 13px;    // 小号文字
$font-size-base: 14px;  // 基础文字
$font-size-md: 16px;    // 中等文字
$font-size-lg: 18px;    // 大号文字
$font-size-xl: 20px;    // 超大号文字
$font-size-2xl: 24px;   // 2倍大号
$font-size-3xl: 30px;   // 3倍大号
```

### 行高规范
```scss
$line-height-tight: 1.25;  // 紧凑行高
$line-height-base: 1.5;    // 基础行高
$line-height-relaxed: 1.75; // 宽松行高
```

## 间距系统

### 基础间距单位
```scss
$spacing-xs: 4px;     // 超小间距
$spacing-sm: 8px;     // 小间距
$spacing-md: 16px;    // 中等间距
$spacing-lg: 24px;    // 大间距
$spacing-xl: 32px;    // 超大间距
$spacing-2xl: 48px;   // 2倍超大间距
```

### 组件间距
```scss
// 容器边距
$container-padding: 24px;

// 卡片间距
$card-padding: 24px;
$card-margin: 16px;

// 表单间距
$form-item-margin: 16px;
$form-label-margin: 8px;

// 按钮间距
$button-padding: 12px 24px;
$button-margin: 8px;

// 表格间距
$table-cell-padding: 12px 16px;
$table-header-height: 48px;
```

## 圆角系统

```scss
$border-radius-sm: 4px;    // 小圆角
$border-radius-md: 6px;    // 中等圆角
$border-radius-lg: 8px;    // 大圆角
$border-radius-xl: 12px;   // 超大圆角
$border-radius-circle: 50%; // 圆形
```

## 阴影系统

### Material Design阴影
```scss
// 阴影层级
$shadow-1: 0 1px 3px rgba(0,0,0,0.12), 0 1px 2px rgba(0,0,0,0.24);
$shadow-2: 0 3px 6px rgba(0,0,0,0.16), 0 3px 6px rgba(0,0,0,0.23);
$shadow-3: 0 10px 20px rgba(0,0,0,0.19), 0 6px 6px rgba(0,0,0,0.23);
$shadow-4: 0 14px 28px rgba(0,0,0,0.25), 0 10px 10px rgba(0,0,0,0.22);
$shadow-5: 0 19px 38px rgba(0,0,0,0.30), 0 15px 12px rgba(0,0,0,0.22);

// 组件阴影
$card-shadow: $shadow-1;
$modal-shadow: $shadow-3;
$dropdown-shadow: $shadow-2;
```

## 图标系统

### 图标风格规范
- **风格**: Material Design线性图标
- **尺寸**: 16px、20px、24px、32px
- **颜色**: 继承文本颜色或使用主题色
- **状态**: 正常、悬停、禁用、激活状态

### 图标使用规范
```scss
// 图标尺寸
$icon-xs: 16px;
$icon-sm: 18px;
$icon-md: 20px;
$icon-lg: 24px;
$icon-xl: 32px;

// 图标颜色
$icon-primary: $text-secondary;
$icon-active: $primary;
$icon-hover: $primary-light;
$icon-disabled: $text-disabled;
```

## 按钮系统

### 按钮类型
```scss
// 主要按钮
.btn-primary {
  background: $primary;
  color: white;
  border: none;
  box-shadow: $shadow-1;

  &:hover {
    background: $primary-light;
    box-shadow: $shadow-2;
  }

  &:active {
    background: $primary-dark;
    box-shadow: $shadow-1;
  }
}

// 次要按钮
.btn-secondary {
  background: transparent;
  color: $primary;
  border: 1px solid $primary;

  &:hover {
    background: $primary;
    color: white;
  }
}

// 文字按钮
.btn-text {
  background: transparent;
  color: $primary;
  border: none;

  &:hover {
    background: rgba($primary, 0.1);
  }
}
```

### 按钮尺寸
```scss
// 尺寸规范
.btn-sm {
  padding: 8px 16px;
  font-size: $font-size-sm;
}

.btn-md {
  padding: 12px 24px;
  font-size: $font-size-base;
}

.btn-lg {
  padding: 16px 32px;
  font-size: $font-size-md;
}
```

## 表单系统

### 输入框设计
```scss
// 基础输入框
.form-control {
  height: 40px;
  padding: 8px 12px;
  border: 1px solid $border-primary;
  border-radius: $border-radius-md;
  font-size: $font-size-base;

  &:focus {
    border-color: $primary;
    box-shadow: 0 0 0 2px rgba($primary, 0.2);
  }

  &:disabled {
    background: $bg-disabled;
    color: $text-disabled;
    border-color: $border-light;
  }
}
```

### 标签设计
```scss
.form-label {
  font-size: $font-size-sm;
  color: $text-secondary;
  margin-bottom: $form-label-margin;
  font-weight: 500;
}

.required-label::after {
  content: "*";
  color: $danger;
  margin-left: 4px;
}
```

## 表格系统

### 表格设计规范
```scss
// 表头
.table-header {
  background: $bg-secondary;
  color: $text-primary;
  font-weight: 600;
  height: $table-header-height;

  th {
    padding: $table-cell-padding;
    text-align: left;
    border-bottom: 2px solid $border-primary;
  }
}

// 表格行
.table-row {
  border-bottom: 1px solid $border-light;

  &:hover {
    background: $bg-secondary;
  }

  td {
    padding: $table-cell-padding;
    vertical-align: middle;
  }
}

// 状态样式
.status-active {
  color: $success;
  background: $success-bg;
  border: 1px solid $success-border;
}

.status-inactive {
  color: $secondary;
  background: $bg-secondary;
  border: 1px solid $border-secondary;
}
```

## 卡片系统

### 卡片设计规范
```scss
.card {
  background: white;
  border-radius: $border-radius-lg;
  box-shadow: $card-shadow;
  padding: $card-padding;
  margin: $card-margin;
  border: 1px solid $border-light;

  // 卡片头部
  .card-header {
    border-bottom: 1px solid $border-light;
    padding: 16px 24px;
    margin: -24px -24px 24px -24px;

    .card-title {
      font-size: $font-size-lg;
      font-weight: 600;
      color: $text-primary;
    }
  }

  // 卡片内容
  .card-body {
    // 内容样式
  }

  // 卡片底部
  .card-footer {
    border-top: 1px solid $border-light;
    padding: 16px 24px;
    margin: 24px -24px -24px -24px;
  }
}
```

## 导航系统

### 侧边导航设计
```scss
.sidebar {
  width: 240px;
  background: white;
  border-right: 1px solid $border-primary;
  height: 100vh;

  .logo {
    height: 64px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-bottom: 1px solid $border-light;
  }

  .nav-menu {
    .menu-item {
      height: 48px;
      padding: 0 24px;
      display: flex;
      align-items: center;
      color: $text-secondary;
      text-decoration: none;

      &:hover {
        background: $bg-secondary;
        color: $primary;
      }

      &.active {
        background: rgba($primary, 0.1);
        color: $primary;
        border-right: 3px solid $primary;
      }
    }
  }
}
```

### 面包屑导航
```scss
.breadcrumb {
  padding: 16px 24px;
  background: $bg-primary;

  .breadcrumb-item {
    color: $text-secondary;
    text-decoration: none;

    &:not(:last-child)::after {
      content: "/";
      margin: 0 8px;
    }

    &:last-child {
      color: $text-primary;
    }

    &:hover {
      color: $primary;
    }
  }
}
```

## 响应式设计

### 断点设置
```scss
// 响应式断点
$breakpoint-sm: 576px;
$breakpoint-md: 768px;
$breakpoint-lg: 992px;
$breakpoint-xl: 1200px;
$breakpoint-2xl: 1600px;
```

### 响应式布局
```scss
// 移动端适配
@media (max-width: $breakpoint-md) {
  .sidebar {
    width: 100%;
    position: fixed;
    z-index: 1000;
    transform: translateX(-100%);
    transition: transform 0.3s ease;

    &.open {
      transform: translateX(0);
    }
  }

  .main-content {
    margin-left: 0;
    padding: 16px;
  }
}

// 平板适配
@media (min-width: $breakpoint-md) and (max-width: $breakpoint-lg) {
  .sidebar {
    width: 200px;
  }

  .main-content {
    margin-left: 200px;
  }
}
```

## 动画系统

### 过渡动画
```scss
// 基础过渡
$transition-fast: 0.15s ease-in-out;
$transition-base: 0.3s ease-in-out;
$transition-slow: 0.5s ease-in-out;

// 常用动画
.fade-enter-active,
.fade-leave-active {
  transition: opacity $transition-base;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

.slide-enter-active,
.slide-leave-active {
  transition: transform $transition-base;
}

.slide-enter-from {
  transform: translateX(-100%);
}

.slide-leave-to {
  transform: translateX(100%);
}
```

## 状态设计

### 加载状态
```scss
.loading {
  display: inline-block;
  width: 20px;
  height: 20px;
  border: 2px solid $border-light;
  border-top: 2px solid $primary;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}
```

### 空状态
```scss
.empty-state {
  text-align: center;
  padding: $spacing-2xl;
  color: $text-muted;

  .empty-icon {
    font-size: 48px;
    margin-bottom: $spacing-md;
    opacity: 0.5;
  }

  .empty-text {
    font-size: $font-size-md;
    margin-bottom: $spacing-sm;
  }
}
```

---

**设计完成时间**: 2025-10-25
**设计风格**: 扁平化Material Design
**下一步**: 创建页面布局设计和线框图