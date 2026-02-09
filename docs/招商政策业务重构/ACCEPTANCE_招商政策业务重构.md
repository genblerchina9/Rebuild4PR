# 招商政策业务重构 - 验收记录

## 完成情况

| 任务 | 内容 | 状态 |
|------|------|------|
| T1 | Bug Fix: DynamicFieldGroup getFieldProp + PolicyForm destroy-on-close | 已完成 |
| T2 | SQL 迁移: merchant_policy 新增 5 个字段 + 3 个索引 | 已完成 |
| T3 | 后端: Entity 新增字段 + 大政策 Service/Controller 改造 | 已完成 |
| T4 | 后端: 资源政策 Service/Controller（快照复制、批量创建、可用资源查询） | 已完成 |
| T5 | 前端: 大政策页面改造（年度筛选、资源定价入口） | 已完成 |
| T6 | 前端: 新建 assets.vue + AssetPolicyForm.vue | 已完成 |
| T7 | 编译验证: mvn compile + vite build 通过 | 已完成 |

## 用户反馈修复（第二轮）

针对用户反馈的 3 个问题进行了 PolicyForm.vue 完整重写：

| 问题 | 修复 |
|------|------|
| 没有选择项目 | 新增项目选择器（orgId），从 `getOrgsForSelect()` 获取项目列表，过滤 orgLevel=2 |
| 强行设置铺位/资源类型 | 资源类型改为可选字段，移至"策略配置"分组，核心信息（项目+年度+名称）优先展示 |
| 点击保存无反应 | 使用 `yearProxy` computed 属性桥接 el-date-picker(string) ↔ form.year(integer)，修复表单验证 |
| 弹窗小、信息显示不全 | 弹窗宽度 1100px，top: 5vh，三列布局（span=8） |

## 编译结果

- **后端**: `mvn clean compile` 通过，无错误
- **前端**: `vite build` 通过，构建成功 (29.87s)
- **二次编译验证**: 用户反馈修复后再次通过（前后端均无错误）

## 变更文件清单

### 后端
| 文件 | 变更类型 | 说明 |
|------|----------|------|
| `entity/MerchantPolicy.java` | 修改 | 新增 orgId/year/policyLevel/parentPolicyId/assetId + 展示字段 |
| `service/IMerchantPolicyService.java` | 修改 | getPolicyPage 新增参数 + 新增 4 个资源政策方法 |
| `service/impl/MerchantPolicyServiceImpl.java` | 重写 | orgId 自动注入、年度筛选、资源政策 CRUD |
| `controller/MerchantPolicyController.java` | 重写 | 新增 policyLevel/year 参数 + 4 个资源政策接口 |
| `mapper/MerchantPolicyMapper.java` | 修改 | checkPolicyNameExists 增加 orgId 参数 + selectAvailableAssets |
| `resources/mapper/MerchantPolicyMapper.xml` | 重写 | 适配新参数 + 可用资源查询 SQL |

### 前端
| 文件 | 变更类型 | 说明 |
|------|----------|------|
| `components/DynamicFieldGroup.vue` | 修改 | getFieldProp 修复（始终返回 field.prop） |
| `components/PolicyForm.vue` | **重写** | 项目选择器 + yearProxy + 资源类型可选 + 1100px宽弹窗 |
| `views/merchant/policy/index.vue` | 重写 | 年度筛选 + 资源定价按钮 |
| `views/merchant/policy/assets.vue` | **新建** | 资源定价管理页面 |
| `components/AssetPolicyForm.vue` | **新建** | 资源政策编辑表单 |
| `api/merchant/policy.js` | 修改 | 新增 4 个资源政策 API |
| `router/index.js` | 修改 | 新增资源定价页面路由 |

### 数据库
| 文件 | 说明 |
|------|------|
| `database/sql/70_merchant_policy_refactor.sql` | **重写** - 完整 CREATE TABLE（含所有字段+索引） |
