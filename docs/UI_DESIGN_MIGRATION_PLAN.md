# UI设计规范 - 现有页面迁移计划

> 小函购物中心运营管理系统 - 将现有页面迁移到新设计规范的计划

**创建日期**：2026-02-09
**规范版本**：v1.1.0
**状态**：进行中（高优先级系统管理页面已完成）

**最近更新**：
- v1.1.0 (2026-02-09): 完成所有7个高优先级系统管理页面迁移，修复Link按钮样式问题

---

## 一、迁移概述

### 1.1 迁移目标

将现有页面从旧的 Material Design 风格迁移到商务精致风（深海军蓝 + 铜金色）。

### 1.2 迁移范围

| 模块 | 页面数量 | 优先级 |
|------|----------|--------|
| 系统管理 | 8+ | 🔴 高 |
| 资产管理 | 10+ | 🟡 中 |
| 商户管理 | 8+ | 🟡 中 |
| 招商管理 | 6+ | 🟢 低 |
| 报表统计 | 4+ | 🟢 低 |
| 工作流 | 4+ | 🟢 低 |

---

## 二、优先级排序

### 2.1 高优先级（系统管理）

用户最常访问的核心管理功能：

| 页面 | 文件路径 | 状态 |
|------|----------|------|
| 用户管理 | `views/system/user/index.vue` | ✅ 已完成 |
| 角色管理 | `views/system/roles/index.vue` | ✅ 已完成 |
| 部门管理 | `views/system/dept/index.vue` | ✅ 已完成 |
| 菜单管理 | `views/system/menu/index.vue` | ✅ 已完成 |
| 组织管理 | `views/system/organization/index.vue` | ✅ 已完成 |
| 权限矩阵 | `views/system/permission-matrix/index.vue` | ✅ 已完成 |
| 操作日志 | `views/system/logs/index.vue` | ✅ 已完成 |
| 权限分配 | `views/system/permission-assign/index.vue` | ✅ 已完成 |

### 2.2 中优先级（业务管理）

| 页面 | 文件路径 | 状态 |
|------|----------|------|
| 楼宇管理 | `views/asset/building/index.vue` | ⏳ 待迁移 |
| 商户管理 | `views/merchant/info/index.vue` | ⏳ 待迁移 |
| 招商政策 | `views/merchant/policy/index.vue` | ⏳ 待迁移 |
| 招商合同 | `views/merchant/contract/index.vue` | ⏳ 待迁移 |

---

## 三、迁移检查清单

### 3.1 图标迁移

- [ ] 将 `<el-icon>` 替换为 `<Icon>` 组件
- [ ] 将 `@element-plus/icons-vue` 替换为 `lucide-vue-next`

```vue
<!-- ❌ 旧代码 -->
<el-icon><Plus /></el-icon>
<el-icon><Search /></el-icon>

<!-- ✅ 新代码 -->
<Icon name="Plus" :size="16" />
<Icon name="Search" :size="16" />
```

### 3.2 样式迁移

- [ ] 使用 CSS 变量替换硬编码颜色
- [ ] 使用工具类替换内联样式
- [ ] 使用新的 Element Plus 覆盖样式

```scss
// ❌ 旧代码
color: #333;
background: #fff;
padding: 16px;

// ✅ 新代码
color: var(--text-primary);
background: var(--bg-card);
padding: var(--space-md);
```

### 3.3 组件迁移

- [ ] 按钮使用正确的 type 和 size
- [ ] 表格使用新的样式规范
- [ ] 表单使用正确的布局和验证样式
- [ ] 对话框使用新的宽度和样式

---

## 四、迁移进度跟踪

### 4.1 已完成

| 页面 | 完成日期 | 备注 |
|------|----------|------|
| 登录页 | 2026-02-09 | 完全重构 |
| 主布局 | 2026-02-09 | 完全重构 |

### 4.2 进行中

| 页面 | 进度 | 状态 | 完成日期 |
|------|------|------|----------|
| 用户管理 | 100% | ✅ 完成 | 2026-02-09 |
| 角色管理 | 0% | ⏳ 待迁移 | - |
| 部门管理 | 0% | ⏳ 待迁移 | - |
| 菜单管理 | 0% | ⏳ 待迁移 | - |
| 组织管理 | 0% | ⏳ 待迁移 | - |
| 权限管理 | 0% | ⏳ 待迁移 | - |
| 操作日志 | 0% | ⏳ 待迁移 | - |

### 4.3 待开始

| 页面 | 优先级 | 预计工时 |
|------|--------|----------|
| 角色管理 | 高 | 2h |
| 部门管理 | 高 | 2h |
| 菜单管理 | 中 | 1.5h |

---

## 五、迁移指南

### 5.1 标准列表页迁移

#### 步骤 1：图标替换

```bash
# 查找旧图标使用
grep -r "<el-icon>" views/
```

#### 步骤 2：样式替换

1. 移除页面级 `<style>` 中的硬编码样式
2. 使用 CSS 变量替换颜色值
3. 使用工具类替换常用样式

#### 步骤 3：组件调整

1. 按钮统一使用 `type="primary"`
2. 表格添加 `border` 属性
3. 对话框使用 `width="520px"`（或默认）

### 5.2 标准表单页迁移

1. 表单项使用正确的 `label-width`
2. 输入框添加 `clearable` 属性
3. 表单分组使用卡片分隔
4. 按钮组使用正确的间距

### 5.3 详情页迁移

1. 使用卡片组织信息
2. 关键数据使用 DIN 字体
3. 操作按钮使用正确的类型

---

## 六、常见问题

### Q1：图标不显示怎么办？

```vue
<!-- 确保正确导入 Icon 组件 -->
import Icon from '@/components/Icon/index.vue'

<!-- 图标名称参考 Lucide Icons 官网 -->
<!-- https://lucide.dev/icons/ -->
```

### Q2：样式没有生效？

```javascript
// 确保 main.js 中正确导入样式
import './assets/styles/theme.scss'
import 'element-plus/dist/index.css'
import './assets/styles/element-plus-override.scss'
import './assets/styles/index.scss'
```

### Q3：表格样式不对？

```vue
<!-- 确保表格有 border 属性 -->
<el-table :data="data" border>
```

---

## 七、验收标准

迁移完成后，页面必须满足：

- [ ] 使用 Icon 组件（Lucide Icons）
- [ ] 使用 CSS 变量（无硬编码颜色）
- [ ] 符合组件规范（按钮、表格、表单等）
- [ ] 响应式适配正常
- [ ] 无控制台错误
- [ ] 视觉效果符合商务精致风

---

## 八、快速参考

### 8.1 图标名称对照表

| 旧图标 | 新图标 |
|--------|--------|
| `Plus` | `Plus` |
| `Edit` | `Edit` |
| `Delete` | `Trash2` |
| `Search` | `Search` |
| `Refresh` | `RefreshCw` |
| `Download` | `Download` |
| `Upload` | `Upload` |
| `Close` | `X` |
| `Check` | `Check` |
| `Warning` | `AlertTriangle` |
| `Info` | `Info` |
| `User` | `User` |
| `Setting` | `Settings` |

### 8.2 常用样式替换

| 旧代码 | 新代码 |
|--------|--------|
| `color: #333` | `color: var(--text-primary)` |
| `color: #666` | `color: var(--text-regular)` |
| `color: #999` | `color: var(--text-secondary)` |
| `background: #fff` | `background: var(--bg-card)` |
| `background: #f5f5f5` | `background: var(--bg-page)` |
| `border: 1px solid #eee` | `border: 1px solid var(--border-base)` |

---

**维护者**：前端开发团队
**更新频率**：每周更新进度
**相关问题**：请在 Issue 中标记 `ui-migration`
