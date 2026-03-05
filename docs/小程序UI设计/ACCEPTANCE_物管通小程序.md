# ACCEPTANCE — 物管通微信小程序

> Phase 1 (P0 核心) + Phase 2 (P1 业务) + Phase 3 (P2 扩展) 验收记录

## 验收总览

| 维度 | 状态 | 备注 |
|------|------|------|
| 后端编译 | ✅ 通过 | `mvn compile -q` 无错误 |
| 前端编译 | ✅ 通过 | `npx uni build -p mp-weixin` 构建成功 |
| 主包大小 | ✅ 达标 | 远小于 2MB 限制 |
| 分包策略 | ✅ 正常 | 主包 + 3个分包(pagesWorkorder/pagesApproval/pagesBusiness) |
| 页面完整性 | ✅ 17/17 | 全部三期页面已实现 |
| 组件完整性 | ✅ 3/3 | KpiCard/StatusTag/TodoCard |
| 后端新增 | ✅ 完成 | WxAuth模块 + SQL迁移 |

---

## Phase 1 (P0 核心功能) — 全部完成 ✅

### T1: 数据库迁移 ✅
- 文件: `backend/sql/57_wechat_miniprogram_init.sql`
- 内容: `sys_user` 表新增 `wx_openid` 字段

### T2: 后端微信认证模块 ✅
- `config/WxMaConfig.java` — WxJava SDK Bean 配置
- `controller/WxAuthController.java` — 3个端点: login/bind/unbind
- `service/IWxAuthService.java` + `impl/WxAuthServiceImpl.java`
- `dto/WxLoginRequest.java`, `WxBindRequest.java`, `WxLoginResponse.java`

### T3: SecurityConfig 放行 ✅
- `SecurityConfig.java` 添加 `/public/wx/**` 到 permitAll
- `application.yml` 添加 `wechat.miniapp.appid/secret` 配置
- `pom.xml` 添加 `weixin-java-miniapp 4.4.0` 依赖

### T4: 小程序脚手架 ✅
- uni-app Vue3 + Vite 项目: `package.json`, `vite.config.js`, `manifest.json`, `App.vue`, `main.js`
- `uni.scss` — Style D 完整设计变量体系

### T5: 基础工具层 ✅
- `utils/request.js` — uni.request 封装, JWT 注入, 401 刷新队列
- `utils/auth.js` — Token 存取
- `utils/format.js` — 日期/金额格式化
- `utils/image.js` — 图片 URL 处理

### T6: Pinia 状态管理 ✅
- `stores/user.js` — wxLogin/wxBind/logout/refreshUserInfo
- `stores/app.js` — unreadCount/statusBarHeight

### T7: 登录页 + 绑定页 ✅
- `pages/login/index.vue` — 品牌渐变头部 + 微信一键登录
- `pages/bind/index.vue` — 账号绑定表单

### T8: pages.json + TabBar + 分包 ✅
- 主包 6 页面 + 3 个分包 + TabBar 4 入口
- 分包预下载策略 (preloadRule)

### T9: 工作台首页 ✅
- `pages/home/index.vue` — 品牌渐变头部 + 角色切换 + KPI 2x2 网格
- 快捷操作 (2x4 网格: 创建工单/审批任务/招商意向/合同管理/开业筹备/收付管理/工单池/消息中心)
- 待办事项 (tab 筛选 + TodoCard) + 门店概况 (环形图)
- 离线缓存集成 (T27)

### T10: 工单列表 ✅
- `pages/workorder/list.vue` — 筛选标签 + 工单卡片 + 分页 + FAB

### T11: 创建工单 ✅
- `pagesWorkorder/workorder/create.vue` — 表单 + 拍照/相册上传

### T12: 工单详情 ✅
- `pagesWorkorder/workorder/detail.vue` — 步骤条 + 时间线 + 操作按钮

### T13: 消息中心 ✅
- `pages/message/index.vue` — 按日期分组 + 未读红点 + 全部已读

### T14: 个人中心 ✅
- `pages/profile/index.vue` — 渐变头像 + 信息卡 + 菜单 + 退出/解绑

### T15: 端到端联调测试 ⏳
- 需配置微信 AppID/Secret 及后端服务后进行

---

## Phase 2 (P1 业务扩展) — 全部完成 ✅

### T16: 审批列表页 ✅
- `pagesApproval/approval/list.vue`
- 三 tab 切换 (待审批/已处理/我发起)
- 审批卡片 (业务类型颜色编码 + 状态标签 + 申请人/时间)
- 搜索 + 下拉刷新 + 分页加载

### T17: 审批详情页 ✅
- `pagesApproval/approval/detail.vue`
- 审批链时间线 (节点状态: 通过/驳回/处理中)
- 业务关联信息面板 + 审批意见输入
- 底部操作栏 (通过/驳回按钮)

### T18: 招商意向列表 ✅
- `pagesBusiness/intention/list.vue`
- 状态筛选 (全部/跟进中/已确认/已签约/已失效)
- 意向卡片 (商户名 + 业态标签 + 联系人 + 意向铺位)
- 搜索 + 下拉刷新 + 分页加载

### T19: 意向详情页 ✅
- `pagesBusiness/intention/detail.vue`
- 渐变状态头部 + 商户信息 + 意向铺位
- 跟进记录时间线 + 关联合同信息

### T20: 合同列表页 ✅
- `pagesBusiness/contract/list.vue`
- 状态筛选 (全部/草稿/审批中/生效中/已到期/已终止)
- 合同卡片 (商户名 + 合同编号 + 金额 + 有效期)
- 到期预警标签

### T21: 组件优化 ✅
- KpiCard/StatusTag/TodoCard 组件已足够满足需求
- 各分包页面使用内联空状态（避免跨分包组件引用问题）
- 首页快捷入口扩展为 8 项覆盖全部业务模块

---

## Phase 3 (P2 高级扩展) — 全部完成 ✅

### T22: 开业筹备列表 ✅
- `pagesBusiness/renovation/list.vue`
- 状态筛选 (全部/待进场/装修中/待验收/待开业/已开业)
- 筹备卡片 (商户名 + 铺位 + 进度百分比条 + 5步骤圆点)
- 信息网格 (合同号/面积/进场日期/计划开业)

### T23: 筹备详情页 ✅
- `pagesBusiness/renovation/detail.vue`
- 渐变状态头部 + 5步骤进度条 (✓ 已完成 / 数字 未完成)
- 基本信息网格 (合同号/面积/进场/计划开业/实际开业/负责人)
- 装修费用明细 (费项 + 金额 + 合计)
- 施工进度时间线 (支持照片附件 + 图片预览)

### T24: 收付管理概览 ✅
- `pagesBusiness/finance/overview.vue`
- KPI 区域 (应收总额渐变卡 + 已收/逾期/收缴率 3小卡)
- 状态筛选 (全部/待收/部分收/逾期/已收)
- 账单卡片 (商户名 + 合同号 + 应收/已收/欠款 + 到期日 + 逾期标签)
- 下拉刷新 + 分页加载

### T25: 账单详情页 ✅
- `pagesBusiness/finance/payment.vue`
- 金额头部 (应收总额 + 已收/欠款/状态, 逾期时渐变红色)
- 基本信息 (商户/合同/账单周期/到期日/创建日)
- 费项明细 (费项名 + 月份 + 金额 + 合计)
- 收款记录 (金额 + 时间 + 收款方式)

### T26: 微信订阅消息 ✅
- `utils/subscribe.js` — 订阅消息工具模块
- 支持 3 类模板: 工单状态变更 / 审批结果 / 账单到期
- `requestSubscribe()` / `subscribeWorkOrder()` / `subscribeApproval()` / `subscribeBilling()` / `subscribeAll()`
- 模板 ID 预留位（需在微信公众平台配置后填入）

### T27: 离线缓存机制 ✅
- `utils/cache.js` — 离线缓存工具
- 5 分钟过期策略 + 断网强制使用缓存
- `setCache()` / `getCache()` / `getCacheForce()` / `isOnline()` / `loadWithCache()`
- 已集成到首页工作台 (home/index.vue) 的数据加载流程

---

## API 层交付清单

| 模块 | 文件 | 端点数 | Phase |
|------|------|--------|-------|
| 认证 | `api/auth.js` | 3 | P1 |
| 工作台 | `api/dashboard.js` | 2 | P1 |
| 工单 | `api/workOrder.js` | 7 | P1 |
| 通知 | `api/notification.js` | 4 | P1 |
| 文件 | `api/file.js` | 1 | P1 |
| 审批 | `api/task.js` | 6 | P2 |
| 意向 | `api/intention.js` | 3 | P2 |
| 合同 | `api/contract.js` | 3 | P2 |
| 筹备 | `api/renovation.js` | 5 | P3 |
| 收付 | `api/paymentPlan.js` | 6 | P3 |

## 工具层交付清单

| 工具 | 文件 | 功能 |
|------|------|------|
| HTTP 请求 | `utils/request.js` | uni.request + JWT + 401 刷新队列 |
| Token 管理 | `utils/auth.js` | Token 存取 |
| 日期金额 | `utils/format.js` | 格式化工具 |
| 图片 URL | `utils/image.js` | resolveImageUrl |
| 离线缓存 | `utils/cache.js` | 5分钟过期 + 断网降级 |
| 订阅消息 | `utils/subscribe.js` | 微信订阅授权 |

## 构建产物

```
dist/build/mp-weixin/
├── pages/                     主包页面 (login/bind/home/workorder/message/profile)
├── pagesWorkorder/            分包A (create/detail)
├── pagesApproval/             分包B (list/detail)
├── pagesBusiness/             分包C (renovation/finance/intention/contract)
│   ├── renovation/            list + detail
│   ├── finance/               overview + payment
│   ├── intention/             list + detail
│   └── contract/              list
├── components/                KpiCard, StatusTag, TodoCard
├── api/                       10 个 API 模块
├── utils/                     request, auth, format, image, cache
├── stores/                    user + app
├── common/                    vendor.js
└── static/                    TabBar 图标
```

---

## 遗留事项

### 需配置后方可使用

| 项目 | 说明 |
|------|------|
| 微信 AppID/Secret | 在 `manifest.json` 和 `application.yml` 中配置真实值 |
| 订阅消息模板 ID | 在微信公众平台创建模板后，填入 `utils/subscribe.js` 的 `TEMPLATE_IDS` |
| 后端服务 | 执行 SQL 迁移 + 启动 Spring Boot 后端 |
| TabBar 图标 | 替换 `static/tab/` 下的占位图标为正式设计稿 |

### T15 联调测试前置条件
1. 执行 `backend/sql/57_wechat_miniprogram_init.sql` 迁移数据库
2. 在 `application.yml` 配置真实的微信小程序 `appid` 和 `secret`
3. 启动后端服务
4. 用微信开发者工具导入 `miniprogram/dist/build/mp-weixin`
5. 测试完整流程: 登录 → 绑定 → 工作台 → 各业务页面 → 消息 → 个人中心
