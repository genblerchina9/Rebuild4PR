# 物管通微信小程序 — 开发方案（待确认）

> 文档阶段：Align（对齐） | 状态：待用户确认 | 日期：2026-03-04

---

## 一、项目背景

现有购物中心管理系统（融商智管）Web 管理后台已 100% 完成：

| 维度 | 数量 |
|------|------|
| 后端 Controller | 30+ 个 |
| 后端 API 接口 | 375+ 个 |
| 前端页面（.vue） | 161 个 |
| 前端 API 模块 | 57 个 |
| 数据库 Mapper | 55 个 |

后端已有移动端 API（`MobileWorkOrderController`、`PublicWorkOrderController`）。UI 原型（`docs/小程序UI设计/miniprogram-ui-prototype.html`）已设计 17 个页面。

**目标**：开发微信小程序"物管通"，复用现有后端 API，实现物业工单、审批、合同、开业筹备、收付管理等核心业务的移动端协同。

---

## 二、技术选型

| 项目 | 选择 | 理由 |
|------|------|------|
| **小程序框架** | uni-app (Vue 3 + Vite + TS) | 团队熟悉 Vue 3，API 层/工具函数可复用 |
| **UI 组件库** | uView Plus 3.x | 类 Element Plus 的 API，学习成本低 |
| **状态管理** | Pinia | 与 Web 前端一致 |
| **图表** | uCharts | 原生微信 Canvas，性能好 |
| **微信 SDK（后端）** | WxJava 4.4.0 (`weixin-java-miniapp`) | Java 8 兼容，成熟稳定 |
| **项目目录** | `miniprogram/`（项目根目录新建） | 与 `backend/`、`frontend/` 平级 |

---

## 三、后端改造（改动极小）

### 3.1 数据库迁移（1 个文件）

**新建**: `backend/sql/55_wechat_miniprogram_init.sql`

```sql
ALTER TABLE sys_user ADD COLUMN wx_openid VARCHAR(64) DEFAULT NULL COMMENT '微信小程序openid';
CREATE UNIQUE INDEX idx_wx_openid ON sys_user(wx_openid);
```

### 3.2 Maven 依赖

**修改**: `backend/pom.xml` — 新增：

```xml
<dependency>
    <groupId>com.github.binarywang</groupId>
    <artifactId>weixin-java-miniapp</artifactId>
    <version>4.4.0</version>
</dependency>
```

### 3.3 配置

**修改**: `backend/src/main/resources/application.yml` — 新增：

```yaml
wechat:
  miniapp:
    appid: ${WECHAT_MINIAPP_APPID:}
    secret: ${WECHAT_MINIAPP_SECRET:}
```

### 3.4 新建后端文件（6 个）

| 文件 | 作用 |
|------|------|
| `config/WxMaConfig.java` | WxMaService Bean 配置 |
| `controller/WxAuthController.java` | 3 个端点：login / bind / unbind |
| `service/IWxAuthService.java` | 微信认证服务接口 |
| `service/impl/WxAuthServiceImpl.java` | code2session、openid 查找、绑定逻辑 |
| `dto/WxLoginRequest.java` | `{ code: String }` |
| `dto/WxBindRequest.java` | `{ tempToken, username, password, orgId }` |

### 3.5 修改已有文件（3 个）

| 文件 | 改动 |
|------|------|
| `SecurityConfig.java` | 添加 `/public/wx/**` 到 permitAll |
| `SysUser.java` | 添加 `wxOpenid` 字段 |
| `SysUserMapper.java` + `.xml` | 添加 `selectUserByWxOpenid` 方法 |

### 3.6 新增 API 端点（仅 3 个）

| 方法 | 路径 | 认证 | 用途 |
|------|------|------|------|
| POST | `/public/wx/login` | 公开 | 微信 code 换 JWT，或返回 needBind |
| POST | `/public/wx/bind` | 公开 | 绑定系统账号 + 返回 JWT |
| POST | `/public/wx/unbind` | JWT | 解绑微信 |

### 3.7 微信登录流程

```
首次登录：
  wx.login() → code → POST /public/wx/login
  → 后端 code2session 获取 openid → 查无绑定
  → 返回 { needBind: true, tempToken }
  → 小程序显示绑定页面 → 输入用户名 + 密码 + 组织
  → POST /public/wx/bind → 验证账号 → 绑定 openid → 返回 JWT

再次登录：
  wx.login() → code → POST /public/wx/login
  → 后端 code2session → openid 已绑定
  → 直接返回 JWT（accessToken + refreshToken）
```

---

## 四、小程序项目结构

```
miniprogram/
├── src/
│   ├── api/                         # API 请求模块
│   │   ├── auth.js                  # 微信登录 + 绑定
│   │   ├── dashboard.js             # GET /dashboard/overview, /todos
│   │   ├── workOrder.js             # /mobile/wo/* 系列
│   │   ├── notification.js          # /notification/* 系列
│   │   ├── contract.js              # /merchant/contract/*
│   │   ├── intention.js             # /merchant/intention/*
│   │   ├── approval.js              # /workflow/task/*
│   │   ├── renovation.js            # /operation/renovation/*
│   │   ├── payment.js               # /merchant/payment-plan/*
│   │   └── file.js                  # /file/upload
│   ├── components/                  # 通用组件
│   │   ├── StatusTag.vue            # 状态标签
│   │   ├── EmptyState.vue           # 空列表占位
│   │   ├── TimelineItem.vue         # 时间线条目
│   │   ├── KpiCard.vue              # KPI 指标卡（毛玻璃风格）
│   │   ├── TodoCard.vue             # 待办卡片
│   │   └── ImageUploader.vue        # 拍照/相册上传
│   ├── pages/                       # 17 个页面
│   │   ├── login/index.vue          # 微信登录
│   │   ├── bind/index.vue           # 绑定系统账号
│   │   ├── home/index.vue           # 工作台首页
│   │   ├── workorder/list.vue       # 工单列表
│   │   ├── workorder/create.vue     # 创建工单
│   │   ├── workorder/detail.vue     # 工单详情
│   │   ├── approval/list.vue        # 审批列表
│   │   ├── approval/detail.vue      # 审批详情
│   │   ├── renovation/list.vue      # 筹备列表
│   │   ├── renovation/detail.vue    # 筹备详情
│   │   ├── finance/overview.vue     # 收付总览
│   │   ├── finance/payment.vue      # 账单详情
│   │   ├── intention/list.vue       # 意向列表
│   │   ├── intention/detail.vue     # 意向详情
│   │   ├── contract/list.vue        # 合同列表
│   │   ├── message/index.vue        # 消息中心
│   │   └── profile/index.vue        # 我的
│   ├── stores/
│   │   ├── user.js                  # 用户状态、Token
│   │   └── app.js                   # 应用状态（角色、未读数）
│   ├── utils/
│   │   ├── request.js               # uni.request 封装（JWT 拦截 + 自动刷新）
│   │   ├── auth.js                  # Token 存储工具
│   │   ├── format.js                # 日期、金额格式化
│   │   └── image.js                 # 图片 URL 解析
│   ├── pages.json                   # 路由 + TabBar
│   ├── manifest.json                # uni-app 配置
│   ├── App.vue
│   └── main.js
├── package.json
└── vite.config.js
```

### TabBar 结构

| Tab | 页面 | 图标 |
|-----|------|------|
| 工作台 | `pages/home/index` | 🏠 |
| 工单 | `pages/workorder/list` | 📋 |
| 消息 | `pages/message/index` | 💬 (带未读角标) |
| 我的 | `pages/profile/index` | 👤 |

---

## 五、API 复用分析

### 可直接复用的 API（15/17 页面，零改动）

| 页面 | 后端 API | 说明 |
|------|---------|------|
| 工作台首页 | `GET /dashboard/overview`、`/dashboard/todos`、`/notification/unread-count` | 角色感知 KPI |
| 工单列表 | `GET /mobile/wo/my-todo`、`/mobile/wo/my-created`、`/mobile/wo/pool` | 已有移动端 Controller |
| 创建工单 | `POST /mobile/wo/create`、`/file/upload` | source 自动设为 MERCHANT |
| 工单详情 | `GET /mobile/wo/{id}`、`POST /mobile/wo/{id}/accept,process,complete,claim` | 含 logs 的完整 VO |
| 审批列表 | `GET /workflow/task/todo`、`/workflow/task/done` | 按 businessType 筛选 |
| 审批详情 | `GET /workflow/task/{id}`、`POST /workflow/task/{id}/complete` | 通过/驳回 |
| 筹备列表 | `GET /operation/renovation/page` | 按状态筛选 |
| 筹备详情 | `GET /operation/renovation/{id}` + 进度/费用接口 | 检查项 + 时间线 |
| 收付总览 | `GET /dashboard/overview`（财务 KPI）、`/merchant/payment-plan/page` | 逾期列表 |
| 账单详情 | `GET /merchant/payment-plan/{id}`、`POST /merchant/payment-plan/register` | 收款登记 |
| 意向列表 | `GET /merchant/intention/page` | 状态筛选 |
| 意向详情 | `GET /merchant/intention/{id}` | 洽谈记录 |
| 合同列表 | `GET /merchant/contract/page` | 状态筛选 |
| 消息中心 | `GET /notification/list`、`PUT /notification/{id}/read`、`PUT /notification/read-all` | 完整通知 API |
| 个人中心 | `GET /auth/user-info`、`POST /auth/logout` | 用户信息 |

### 需新增的 API（仅 3 个）

| API | 路径 | 用途 |
|-----|------|------|
| 微信登录 | `POST /public/wx/login` | code 换 JWT 或返回 needBind |
| 账号绑定 | `POST /public/wx/bind` | 绑定系统账号 |
| 解绑微信 | `POST /public/wx/unbind` | 从个人中心解绑 |

---

## 六、开发分期

### Phase 1（P0 核心）：认证 + 工作台 + 工单 — 约 2~3 周

```
T1  数据库迁移（wx_openid 字段）                     [后端]
T2  后端微信认证（WxAuthController + Service）        [后端]  ← T1
T3  SecurityConfig 放行 /public/wx/**                [后端]  ← T2
T4  小程序脚手架（uni-app Vue3 + Vite + uView Plus）  [小程序]
T5  request.js JWT 拦截器 + auth.js + image.js        [小程序] ← T4
T6  Pinia stores（user + app）                       [小程序] ← T4
T7  登录页 + 绑定页                                   [小程序] ← T2, T5
T8  TabBar + pages.json 路由                         [小程序] ← T4
T9  工作台首页（角色 KPI + 待办 + 快捷入口）            [小程序] ← T6, T8
T10 工单列表（待办/创建/工单池 tab 切换）               [小程序] ← T5, T8
T11 创建工单（含拍照上传）                             [小程序] ← T5
T12 工单详情（步骤条 + 时间线 + 操作按钮）              [小程序] ← T10
T13 消息中心                                         [小程序] ← T8
T14 个人中心                                         [小程序] ← T8
T15 端到端联调测试                                    [测试]   ← T7
```

### Phase 2（P1 业务）：审批 + 合同 + 意向 — 约 2 周

```
T16 审批列表页（待审/已审 tab）
T17 审批详情页（合同信息 + 审批记录 + 通过/驳回）
T18 意向列表页（品牌卡片 + 状态筛选）
T19 意向详情页（洽谈记录时间线 + 确认流程）
T20 合同列表页（状态筛选 + 信息卡片）
T21 通用组件抽取优化（StatusTag、TimelineItem、KpiCard）
```

### Phase 3（P2 扩展）：筹备 + 收付 + 增强 — 约 1~2 周

```
T22 筹备列表页（进度条卡片 + 状态筛选）
T23 筹备详情页（验收检查项 + 进度时间线）
T24 收付总览页（KPI + 趋势图 uCharts）
T25 账单详情页（账单信息 + 收款登记表单）
T26 微信订阅消息推送（审批通知、工单派单）
T27 离线缓存策略（首页数据缓存）
```

---

## 七、UI 设计规范（沿用原型）

| 设计变量 | 值 |
|---------|-----|
| 主色 | `#2B5AED` → `#5B8DEF` 渐变 |
| 成功 | `#00C48C` |
| 警告 | `#FFB800` |
| 危险 | `#FF4757` |
| 圆角 | 12px / 8px / 16px |
| 阴影 | `0 2px 12px rgba(43,90,237,0.08)` |
| 字体 | Noto Sans SC / PingFang SC |
| 设计风格 | 品牌渐变活力风 — 毛玻璃 KPI 卡片、品牌渐变 Header |

---

## 八、部署前置条件

- [ ] 注册微信小程序账号，获取 AppID + AppSecret
- [ ] 后端部署 HTTPS 域名（微信要求所有 API 必须 HTTPS）
- [ ] 在微信后台配置服务器域名（request 合法域名）
- [ ] 配置 appid/secret 到后端环境变量

---

## 九、待确认事项

1. **微信小程序 AppID**：是否已注册？如未注册需先申请
2. **后端 HTTPS 域名**：生产环境是否已有域名和 SSL 证书？
3. **技术框架确认**：uni-app (Vue 3) 是否可接受？
4. **开发优先级**：Phase 1 的范围是否合适？是否需要调整页面优先级？
5. **角色权限**：小程序是否所有角色（物业/营运/财务/招商）都可使用，还是仅限部分角色？

---

> 📌 **下一步**：待以上事项确认后，将生成 `CONSENSUS_物管通小程序.md`（最终共识文档）和 `DESIGN_物管通小程序.md`（架构设计文档），进入 6A 工作流的 Architect 阶段。
