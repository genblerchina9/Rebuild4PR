# UI设计规范 - Code Review 检查清单

> 小函购物中心运营管理系统 - PR 审核时的UI规范检查清单

**适用场景**：前端代码 Pull Request 审核
**规范版本**：v1.0.0
**更新日期**：2026-02-09

---

## 使用说明

本清单用于在 Code Review 时检查代码是否符合 UI 设计规范。Reviewer 应逐项检查，确保所有修改都符合官方设计规范。

---

## 一、快速检查（必须项）

### 1.1 颜色使用

- [ ] **禁止硬编码颜色值**
  ```scss
  // ❌ 错误
  color: #333333;
  background: #ffffff;

  // ✅ 正确
  color: var(--text-primary);
  background: var(--bg-card);
  ```

- [ ] **使用正确的 CSS 变量**
  - 主色：`--primary`, `--primary-dark`, `--primary-light`
  - 强调色：`--accent`, `--accent-light`
  - 功能色：`--success`, `--warning`, `--danger`, `--info`
  - 文字色：`--text-primary`, `--text-regular`, `--text-secondary`
  - 背景色：`--bg-page`, `--bg-card`, `--bg-sidebar`

### 1.2 组件使用

- [ ] **优先使用 Element Plus 组件**
  ```vue
  // ✅ 使用 Element Plus
  <el-button type="primary">确定</el-button>
  <el-input v-model="value" />
  <el-table :data="data">...</el-table>

  // ❌ 除非有特殊需求，否则不自定义组件
  ```

- [ ] **使用正确的 size 属性**
  - 登录页按钮/输入框：`size="large"`
  - 常规按钮/输入框：默认（不加 size）
  - 小按钮：`size="small"`

### 1.3 图标使用

- [ ] **使用 Icon 组件（Lucide Icons）**
  ```vue
  // ✅ 正确
  <Icon name="User" :size="18" />
  <Icon name="Settings" color="#C49A6C" />

  // ❌ 错误
  <el-icon><User /></el-icon>
  <i class="el-icon-user"></i>
  ```

---

## 二、详细检查

### 2.1 样式书写规范

- [ ] **使用 scoped 样式**
  ```vue
  <style lang="scss" scoped>
  // 组件样式
  </style>
  ```

- [ ] **覆盖 Element Plus 样式使用 :deep()**
  ```vue
  <style lang="scss" scoped>
  :deep(.el-button) {
    border-radius: var(--radius-sm);
  }
  </style>
  ```

- [ ] **优先使用工具类**
  ```vue
  <!-- ✅ 推荐 -->
  <div class="flex items-center gap-4 p-4 bg-card">

  <!-- ❌ 不推荐 -->
  <div style="display: flex; padding: 16px;">
  ```

### 2.2 字体使用

- [ ] **使用正确的字号变量**
  ```scss
  font-size: var(--font-size-page-title);  // 18px
  font-size: var(--font-size-base);        // 14px
  font-size: var(--font-size-secondary);   // 13px
  ```

- [ ] **数字使用 DIN 字体**
  ```vue
  <!-- 统计数字 -->
  <div class="font-din-stat">¥1,285,600</div>

  <!-- 普通数字 -->
  <div class="font-din-number">123.45</div>
  ```

### 2.3 圆角和阴影

- [ ] **使用圆角变量**
  ```scss
  border-radius: var(--radius-sm);   // 4px - 按钮、输入框
  border-radius: var(--radius-lg);   // 8px - 卡片、对话框
  ```

- [ ] **使用阴影变量**
  ```scss
  box-shadow: var(--shadow-sm);      // 卡片默认
  box-shadow: var(--shadow-base);    // 卡片悬停
  ```

### 2.4 间距使用

- [ ] **使用间距变量或工具类**
  ```scss
  padding: var(--space-md);          // 16px
  margin: var(--space-lg);           // 24px
  ```

  ```vue
  <!-- 工具类 -->
  <div class="p-4">   <!-- padding: 16px -->
  <div class="m-2">   <!-- margin: 8px -->
  <div class="gap-4"> <!-- gap: 16px (flex gap) -->
  ```

---

## 三、组件特定检查

### 3.1 表格

- [ ] 表格单元格内边距：`padding: 12px 16px`
- [ ] 表头背景：`var(--bg-page)`
- [ ] 行悬停背景：`var(--primary-lightest)`

### 3.2 表单

- [ ] 输入框高度：42px (large) / 34px (默认)
- [ ] 输入框聚焦外阴影：`var(--shadow-focus)`
- [ ] 表单项间距：`margin-bottom: 24px`

### 3.3 按钮

- [ ] 主按钮：`type="primary"`
- [ ] 按钮圆角：`var(--radius-sm)` (4px)
- [ ] 悬停效果：自动（通过样式覆盖）

### 3.4 卡片

- [ ] 卡片圆角：`var(--radius-lg)` (8px)
- [ ] 卡片阴影：`var(--shadow-sm)`
- [ ] 卡片内边距：`var(--space-lg)` (24px)

### 3.5 对话框

- [ ] 默认宽度：520px
- [ ] 对话框圆角：`var(--radius-lg)`
- [ ] 遮罩层颜色：`rgba(15, 36, 64, 0.5)`

---

## 四、布局检查

### 4.1 页面结构

- [ ] 使用统一的主布局（如适用）
- [ ] 侧边栏宽度：220px
- [ ] 顶部导航高度：56px
- [ ] 内容区内边距：20px

### 4.2 响应式

- [ ] 移动端适配（断点 768px）
- [ ] 表格横向滚动（如需要）
- [ ] 弹窗移动端全屏（如适用）

---

## 五、常见问题检查

### 5.1 禁止的模式

- [ ] 禁止使用 `!important`（除非绝对必要）
- [ ] 禁止全局修改 Element Plus 样式
- [ ] 禁止使用内联样式写大量样式
- [ ] 禁止引入未使用的 CSS 文件

### 5.2 性能检查

- [ ] 按需引入组件（已在项目中配置）
- [ ] 图标按需加载
- [ ] 无未使用的依赖

---

## 六、检查结果

### 通过条件

- [ ] 所有"必须项"检查通过
- [ ] 无"禁止的模式"
- [ ] 组件使用符合规范
- [ ] 样式使用 CSS 变量

### 需要修改

如果发现以下问题，请要求作者修改：
- ❌ 硬编码颜色值
- ❌ 自定义组件样式
- ❌ 使用旧的图标系统
- ❌ 不符合设计规范的视觉效果

---

## 七、快速参考

### 常用 CSS 变量速查

```scss
// 主色
--primary: #1A365D
--primary-dark: #0F2440
--accent: #C49A6C

// 功能色
--success: #2D8A56
--warning: #D4840A
--danger: #C53030

// 文字色
--text-primary: #1A202C
--text-regular: #4A5568
--text-secondary: #718096

// 背景色
--bg-page: #F7F8FA
--bg-card: #FFFFFF
--bg-sidebar: #0F2440

// 圆角
--radius-sm: 4px
--radius-lg: 8px

// 阴影
--shadow-sm: 0 1px 3px rgba(0,0,0,0.08)
--shadow-base: 0 2px 8px rgba(0,0,0,0.08)

// 间距
--space-md: 16px
--space-lg: 24px
```

---

**维护者**：前端开发团队
**更新频率**：随设计规范更新
**相关问题**：请在 PR 中标记 `@frontend-team` 进行审核
