# ALIGNMENT - UI设计体系优化任务

## 1. 任务特性规范

### 1.1 项目特性
- **项目名称**：mall-manage-system-frontend（小函系统前端）
- **技术栈**：Vue 3.3.4 + Vite 4.4.5 + Element Plus 2.3.9
- **样式方案**：SCSS预处理器 + CSS变量
- **组件库**：Element Plus 2.3.9
- **图标库**：@element-plus/icons-vue（需替换为Lucide Icons）

### 1.2 任务特性
- **任务类型**：UI设计体系重构
- **设计风格**：商务精致风（Scheme A）
- **设计文档**：`docs/UI设计体系优化/SCHEME_A_商务精致风.md`

## 2. 原始需求

将小函系统前端的UI设计体系升级为"商务精致风"风格，实现：
- 深沉稳重、高端商务、精致克制的视觉风格
- 深海军蓝主色调 + 铜金色点缀
- 完整的配色、字体、布局、组件规范落地

## 3. 边界确认

### 3.1 任务范围
**包含**：
1. 全局CSS变量系统（颜色、字体、间距、圆角、阴影）
2. 登录页面重构
3. 主布局重构（侧边栏、顶部导航）
4. 核心组件样式覆盖（按钮、输入框、表格、标签、卡片、对话框、分页）
5. Element Plus主题定制
6. 图标库迁移（Element Plus Icons → Lucide Icons）

**不包含**：
- 业务逻辑修改
- 新功能开发
- 后端接口修改
- 响应式布局重构（保持现有响应式）

### 3.2 交付物清单
1. 更新的 `src/assets/styles/variables.scss`
2. 新建 `src/assets/styles/theme.scss`（CSS变量定义）
3. 重构的 `src/views/login/index.vue`
4. 重构的 `src/layouts/index.vue`
5. 新建 `src/assets/styles/element-plus-override.scss`（Element Plus样式覆盖）
6. 更新的 `src/assets/styles/index.scss`
7. Lucide Icons集成配置

## 4. 需求理解

### 4.1 现有项目分析
- 使用Element Plus默认主题（蓝色#409EFF）
- SCSS变量定义在 `src/assets/styles/variables.scss`
- 布局组件在 `src/layouts/index.vue`
- 登录页在 `src/views/login/index.vue`
- 已有 `styles/element-plus-fixes.css` 用于修复Element Plus样式

### 4.2 设计风格核心要素
| 要素 | 现有 | 目标 |
|------|------|------|
| 主色调 | #409EFF（蓝色） | #1A365D（深海军蓝） |
| 强调色 | 无 | #C49A6C（铜金色） |
| 侧边栏 | 未明确 | #0F2440（极深蓝） |
| 字体 | 系统默认 | Noto Sans SC + DIN |
| 图标库 | Element Plus Icons | Lucide Icons |
| 圆角 | 未统一 | 4px/6px/8px规范 |
| 阴影 | 未统一 | 4级阴影规范 |

### 4.3 技术实现路径
1. **CSS变量系统**：使用`:root`定义设计Token
2. **Element Plus定制**：使用SCSS变量覆盖 + 样式覆盖
3. **组件样式**：在现有组件基础上应用新设计规范
4. **图标迁移**：安装Lucide Vue，替换现有图标

## 5. 疑问澄清

### 5.1 无疑问事项
- 设计规范完整明确，无歧义
- 现有项目结构清晰，技术栈成熟
- Element Plus支持SCSS变量定制

### 5.2 已确认决策
1. **保留现有功能**：只修改样式，不改变交互逻辑
2. **渐进式迁移**：先定义全局变量，再逐步应用各组件
3. **图标迁移策略**：保持图标语义一致，只替换视觉实现

## 6. 设计规范摘要

### 6.1 配色体系
```scss
// 主色（深海军蓝）
--primary-dark: #0F2440
--primary: #1A365D
--primary-light: #2A4A7F
--primary-lighter: #3D5F99

// 强调色（铜金色）
--accent-dark: #A67D4F
--accent: #C49A6C
--accent-light: #D4B48E
--accent-lighter: #E8D5BC

// 功能色
--success: #2D8A56
--warning: #D4840A
--danger: #C53030
--info: #64748B
```

### 6.2 关键布局参数
```scss
--sidebar-width: 220px
--header-height: 56px
--content-padding: 20px
```

### 6.3 组件规范摘要
- **按钮**：主按钮深蓝背景44px/34px高
- **输入框**：42px/34px高，聚焦蓝色边框+外阴影
- **表格**：浅灰表头，行悬停淡蓝背景
- **标签**：半透明背景+对应色文字，3px圆角
- **卡片**：白色8px圆角，精致阴影

## 7. 验收标准

1. 全局CSS变量完整定义，与设计规范一致
2. 登录页左右分栏布局，深蓝渐变+白色表单
3. 侧边栏深蓝背景，铜金色激活态
4. Element Plus组件样式覆盖完整
5. Lucide Icons集成并替换关键图标
6. 无视觉回归问题（功能不受影响）
7. 代码符合项目规范

---

**文档版本**：v1.0
**创建时间**：2026-02-09
**状态**：待确认
