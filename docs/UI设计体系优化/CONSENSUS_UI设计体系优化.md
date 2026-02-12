# CONSENSUS - UI设计体系优化任务共识

## 1. 需求描述

将小函系统前端（mall-manage-system-frontend）的UI设计体系升级为"商务精致风"风格，实现深海军蓝主色调与铜金色点缀的高端商务视觉效果。

## 2. 技术实现方案

### 2.1 技术栈
- **框架**：Vue 3.3.4 + Vite 4.4.5
- **UI库**：Element Plus 2.3.9（样式覆盖定制）
- **样式**：SCSS + CSS Custom Properties
- **图标**：Lucide Icons (lucide-vue-next)
- **字体**：Google Fonts (Noto Sans SC + DIN Alternate)

### 2.2 实现策略
1. **CSS变量系统**：使用`:root`定义设计Token，便于全局维护
2. **Element Plus定制**：SCSS变量覆盖 + 样式覆盖双管齐下
3. **渐进式迁移**：先建立基础设施，再逐步应用各组件
4. **图标库共存**：Lucide与Element Plus Icons共存，逐步迁移

### 2.3 文件结构
```
src/assets/styles/
├── theme.scss                    # 新增：CSS变量定义
├── element-plus-override.scss    # 新增：Element Plus样式覆盖
├── variables.scss                # 保留：SCSS变量
└── index.scss                    # 更新：全局样式入口

src/
├── views/login/index.vue         # 更新：登录页重构
└── layouts/index.vue             # 更新：主布局重构

index.html                        # 更新：Google Fonts引入
```

## 3. 技术约束和集成方案

### 3.1 约束条件
- **不修改业务逻辑**：只改动样式和模板结构
- **保持响应式**：不破坏现有响应式布局
- **功能完整性**：所有交互功能必须保持正常
- **兼容性**：保持与现有代码的兼容性

### 3.2 集成方案
1. **样式优先级**：自定义样式 > Element Plus覆盖 > Element Plus默认
2. **图标迁移**：新建组件使用Lucide，旧组件逐步迁移
3. **字体降级**：Google Fonts加载失败时使用系统字体

### 3.3 开发规范
- 代码风格与项目保持一致
- 使用项目现有的ESLint和Prettier配置
- 组件使用Composition API编写
- 样式使用scoped避免污染

## 4. 任务边界限制

### 4.1 包含范围
- 全局CSS变量系统定义
- 登录页面和主布局重构
- Element Plus核心组件样式覆盖
- Lucide Icons集成
- Google Fonts引入和字体配置

### 4.2 不包含范围
- 业务逻辑修改
- 新功能开发
- 后端接口修改
- 完整响应式重构（保持现有）
- 所有页面的样式更新（仅登录页和主布局）

## 5. 验收标准

### 5.1 功能验收
- [ ] 登录功能正常工作
- [ ] 侧边栏菜单导航正常
- [ ] 侧边栏折叠功能正常
- [ ] 用户信息显示正确
- [ ] 退出登录功能正常
- [ ] 面包屑导航正确显示

### 5.2 视觉验收
- [ ] 配色与设计规范 `SCHEME_A_商务精致风.md` 一致
- [ ] 登录页左右分栏布局正确
- [ ] 侧边栏深蓝背景，铜金色激活态
- [ ] 顶部导航白色背景，分隔线正确
- [ ] 按钮样式符合规范（深蓝主色，圆角4px）
- [ ] 输入框聚焦态有蓝色外阴影
- [ ] 表格表头浅灰，行悬停淡蓝

### 5.3 代码质量验收
- [ ] CSS变量定义完整，命名清晰
- [ ] 样式导入顺序正确
- [ ] 无控制台错误或警告
- [ ] 代码符合项目规范
- [ ] 无过时代码或注释

### 5.4 浏览器兼容性
- [ ] Chrome最新版正常显示
- [ ] Edge最新版正常显示
- [ ] Firefox最新版正常显示
- [ ] Safari最新版正常显示

## 6. 确认事项

### 6.1 需求确认
✅ 设计规范完整明确，无歧义
✅ 项目结构清晰，技术栈成熟
✅ 任务范围界定清楚
✅ 验收标准具体可执行

### 6.2 技术方案确认
✅ CSS变量 + SCSS覆盖方案可行
✅ Element Plus支持SCSS变量定制
✅ Lucide Icons与Vue 3兼容
✅ Google Fonts可访问

### 6.3 风险评估
⚠️ **字体加载延迟**：Google Fonts可能加载慢，已配置字体降级
⚠️ **图标迁移工作量大**：采用渐进迁移策略，新旧共存
⚠️ **Element Plus样式覆盖复杂**：使用SCSS变量+样式覆盖双保险

### 6.4 关键假设
- 开发环境网络可访问Google Fonts
- Element Plus版本稳定，API不发生变化
- 现有业务代码与样式改动无耦合

## 7. 执行计划

### Phase 1: 基础设施（T1, T2, T7）- 并行执行
- 定义全局CSS变量系统
- 集成Lucide Icons
- 引入Google Fonts

### Phase 2: 样式系统（T3, T6）- 串行执行
- 创建Element Plus样式覆盖
- 更新全局样式入口

### Phase 3: 组件实现（T4, T5）- 并行执行
- 重构登录页面
- 重构主布局

---

## 8. 附录

### 8.1 参考文档
- 设计规范：`docs/UI设计体系优化/SCHEME_A_商务精致风.md`
- 对齐文档：`docs/UI设计体系优化/ALIGNMENT_UI设计体系优化.md`
- 任务分解：`docs/UI设计体系优化/TASK_UI设计体系优化.md`

### 8.2 关键配色速查
```scss
// 主色（深海军蓝）
--primary-dark: #0F2440   // 侧边栏背景
--primary: #1A365D        // 主按钮
--primary-light: #2A4A7F  // 按钮悬停
--primary-lighter: #3D5F99 // 轻量背景

// 强调色（铜金色）
--accent: #C49A6C         // 侧边栏激活态

// 功能色
--success: #2D8A56
--warning: #D4840A
--danger: #C53030
--info: #64748B
```

---

**共识达成时间**：2026-02-09
**状态**：✅ 已确认，可执行
**文档版本**：v1.0
