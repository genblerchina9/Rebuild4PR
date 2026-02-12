# TASK - UI设计体系优化任务分解

## 任务依赖图

```mermaid
graph TD
    T1[T1: 定义全局CSS变量系统] --> T3[T3: 创建Element Plus样式覆盖文件]
    T1 --> T4[T4: 重构登录页面]
    T1 --> T5[T5: 重构主布局]
    T2[T2: 集成Lucide Icons图标库] --> T4
    T2 --> T5
    T1 --> T6[T6: 更新全局样式入口文件]
    T3 --> T6
    T7[T7: 更新字体配置和引入Google Fonts] --> T4
    T7 --> T5

    style T1 fill:#e1f5ff
    style T2 fill:#e1f5ff
    style T7 fill:#e1f5ff
```

## 任务分配

| 任务ID | 任务名称 | 负责人 | 依赖 |
|--------|----------|--------|------|
| T1 | 定义全局CSS变量系统 | ui-designer | 无 |
| T2 | 集成Lucide Icons图标库 | frontend-dev | 无 |
| T3 | 创建Element Plus样式覆盖文件 | ui-designer | T1 |
| T4 | 重构登录页面 | frontend-dev | T1, T2, T7 |
| T5 | 重构主布局 | frontend-dev | T1, T2, T7 |
| T6 | 更新全局样式入口文件 | ui-designer | T1, T3 |
| T7 | 更新字体配置和引入Google Fonts | frontend-dev | 无 |

## 详细任务定义

### T1: 定义全局CSS变量系统

**输入契约**：
- 前置依赖：无
- 输入数据：`docs/UI设计体系优化/SCHEME_A_商务精致风.md`
- 环境依赖：Vue 3项目结构

**输出契约**：
- 输出数据：`src/assets/styles/theme.scss` 文件
- 交付物：完整的CSS变量定义
- 验收标准：与设计规范一致，变量命名清晰

**实现约束**：
- 技术栈：CSS Custom Properties
- 接口规范：使用 `--var-name` 命名规范
- 质量要求：注释完整，分类清晰

**依赖关系**：
- 后置任务：T3, T4, T5, T6
- 并行任务：T2, T7

---

### T2: 集成Lucide Icons图标库

**输入契约**：
- 前置依赖：无
- 输入数据：npm包 `lucide-vue-next`
- 环境依赖：Vue 3项目

**输出契约**：
- 输出数据：更新的 `main.js`，新增图标配置
- 交付物：可用的Lucide Icons集成
- 验收标准：图标可正常渲染

**实现约束**：
- 技术栈：Lucide Vue Next
- 质量要求：与Element Plus Icons共存

**依赖关系**：
- 后置任务：T4, T5
- 并行任务：T1, T7

---

### T3: 创建Element Plus样式覆盖文件

**输入契约**：
- 前置依赖：T1
- 输入数据：设计规范、Element Plus文档
- 环境依赖：SCSS预处理器

**输出契约**：
- 输出数据：`src/assets/styles/element-plus-override.scss`
- 交付物：完整的组件样式覆盖
- 验收标准：与设计规范一致，不影响功能

**实现约束**：
- 技术栈：SCSS + Element Plus变量覆盖
- 质量要求：按组件分组，代码清晰

**依赖关系**：
- 后置任务：T6
- 并行任务：T4, T5
- 阻塞任务：T1

---

### T4: 重构登录页面

**输入契约**：
- 前置依赖：T1, T2, T7
- 输入数据：设计规范、现有登录页代码
- 环境依赖：Vue 3 + Element Plus

**输出契约**：
- 输出数据：更新的 `src/views/login/index.vue`
- 交付物：左右分栏布局的登录页
- 验收标准：布局正确，功能正常，符合设计规范

**实现约束**：
- 技术栈：Vue 3 Composition API
- 质量要求：响应式设计，表单验证正常

**依赖关系**：
- 后置任务：无
- 并行任务：T5
- 阻塞任务：T1, T2, T7

---

### T5: 重构主布局

**输入契约**：
- 前置依赖：T1, T2, T7
- 输入数据：设计规范、现有布局代码
- 环境依赖：Vue 3 + Element Plus

**输出契约**：
- 输出数据：更新的 `src/layouts/index.vue`
- 交付物：深蓝侧边栏+白色顶栏的布局
- 验收标准：布局正确，菜单激活正常，响应式正确

**实现约束**：
- 技术栈：Vue 3 Composition API
- 质量要求：折叠功能正常，菜单高亮正确

**依赖关系**：
- 后置任务：无
- 并行任务：T4
- 阻塞任务：T1, T2, T7

---

### T6: 更新全局样式入口文件

**输入契约**：
- 前置依赖：T1, T3
- 输入数据：现有 `index.scss`
- 环境依赖：SCSS预处理器

**输出契约**：
- 输出数据：更新的 `src/assets/styles/index.scss`
- 交付物：正确导入顺序的全局样式
- 验收标准：所有样式正确导入和生效

**实现约束**：
- 技术栈：SCSS
- 质量要求：导入顺序正确，无重复定义

**依赖关系**：
- 后置任务：无
- 并行任务：T4, T5
- 阻塞任务：T1, T3

---

### T7: 更新字体配置和引入Google Fonts

**输入契约**：
- 前置依赖：无
- 输入数据：设计规范、现有 `index.html`
- 环境依赖：HTML项目入口

**输出契约**：
- 输出数据：更新的 `index.html` 和 `theme.scss`
- 交付物：Google Fonts引入和字体栈配置
- 验收标准：字体正确加载，显示正常

**实现约束**：
- 技术栈：Google Fonts API + CSS字体栈
- 质量要求：考虑字体加载失败降级

**依赖关系**：
- 后置任务：T4, T5
- 并行任务：T1, T2

---

## 执行顺序建议

### Phase 1: 基础设施（可并行）
- T1: 定义全局CSS变量系统
- T2: 集成Lucide Icons图标库
- T7: 更新字体配置和引入Google Fonts

### Phase 2: 样式系统（依赖Phase 1）
- T3: 创建Element Plus样式覆盖文件（依赖T1）
- T6: 更新全局样式入口文件（依赖T1, T3）

### Phase 3: 组件实现（依赖Phase 1）
- T4: 重构登录页面（依赖T1, T2, T7）
- T5: 重构主布局（依赖T1, T2, T7）

---

**文档版本**：v1.0
**创建时间**：2026-02-09
