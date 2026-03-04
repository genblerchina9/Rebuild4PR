# 物管通微信小程序 — 最终共识文档

> 文档阶段：Consensus（共识） | 状态：✅ 已确认 | 日期：2026-03-04

---

## 一、需求描述

开发微信小程序"物管通"，作为现有 Web 管理后台（融商智管）的移动端协同入口，复用现有后端 API，实现物业工单、审批、合同、开业筹备、收付管理等核心业务的移动端操作。

### 验收标准

1. 小程序可通过微信开发者工具及真机预览正常运行
2. 微信登录 → 绑定系统账号 → JWT 认证链路完整
3. 17 个页面功能完整、数据对接正确
4. 主包 ≤ 2MB，总包 ≤ 20MB
5. 所有角色（物业/营运/财务/招商）均可使用，KPI 按角色动态显示
6. UI 与选定的 Style D（品牌渐变活力风）原型一致

---

## 二、确认结果汇总

| 确认项 | 结果 |
|--------|------|
| 微信小程序 AppID | ✅ 有测试用 appid |
| 后端 HTTPS 域名 | ✅ 有域名和 SSL 证书 |
| 技术框架 | ✅ uni-app (Vue 3 + Vite) |
| 开发优先级 | ✅ 三期计划合适 |
| 角色权限 | ✅ 所有角色均可使用 |
| **UI 设计风格** | ✅ **Style D — 品牌渐变活力风**（蓝色渐变 + 毛玻璃 KPI 卡片） |

---

## 三、技术实现方案

### 3.1 技术栈

| 项目 | 选择 |
|------|------|
| 小程序框架 | uni-app (Vue 3 + Vite) |
| UI 组件库 | uView Plus 3.x |
| 状态管理 | Pinia |
| 图表 | uCharts |
| 微信 SDK（后端） | WxJava 4.4.0 (`weixin-java-miniapp`) |
| 项目目录 | `miniprogram/`（与 `backend/`、`frontend/` 平级） |

### 3.2 UI 设计规范（Style D 品牌渐变活力风）

| 设计变量 | 值 |
|---------|-----|
| 主色 | `#2B5AED` → `#5B8DEF` 渐变 |
| 成功色 | `#00C48C` |
| 警告色 | `#FFB800` |
| 危险色 | `#FF4757` |
| 辅助色 | `#FF6B35` |
| 信息色 | `#748DA6` |
| 背景色 | `#F5F6FA` |
| 卡片色 | `#FFFFFF` |
| 文字主色 | `#1A1A2E` |
| 文字次色 | `#8E8EA0` |
| 文字弱色 | `#B8B8CC` |
| 边框色 | `#E8E8F0` |
| 圆角 | 12px / 8px / 16px |
| 阴影 | `0 2px 12px rgba(43,90,237,0.08)` |
| 毛玻璃 | `rgba(255,255,255,0.18)` + `backdrop-filter: blur(12px)` |
| 字体 | PingFang SC（系统）/ Noto Sans SC（备选） |
| 原型文件 | `docs/小程序UI设计/miniprogram-ui-prototype.html` |

### 3.3 分包策略

微信小程序主包限制 2MB，总包限制 20MB。

```
主包（≤2MB）— 启动必需页面
├── pages/login/index        # 登录
├── pages/bind/index         # 绑定账号
├── pages/home/index         # 工作台首页（TabBar）
├── pages/workorder/list     # 工单列表（TabBar）
├── pages/message/index      # 消息中心（TabBar）
├── pages/profile/index      # 我的（TabBar）
└── components/              # 通用组件

分包A: pagesWorkorder（工单相关）
├── pages/workorder/create   # 创建工单
└── pages/workorder/detail   # 工单详情

分包B: pagesApproval（审批相关）
├── pages/approval/list      # 审批列表
└── pages/approval/detail    # 审批详情

分包C: pagesBusiness（业务模块）
├── pages/renovation/list    # 筹备列表
├── pages/renovation/detail  # 筹备详情
├── pages/finance/overview   # 收付总览
├── pages/finance/payment    # 账单详情
├── pages/intention/list     # 意向列表
├── pages/intention/detail   # 意向详情
└── pages/contract/list      # 合同列表
```

### 3.4 后端改造（改动极小）

#### 新增数据库字段

```sql
ALTER TABLE sys_user ADD COLUMN wx_openid VARCHAR(64) DEFAULT NULL COMMENT '微信小程序openid';
CREATE UNIQUE INDEX idx_wx_openid ON sys_user(wx_openid);
```

#### 新增 Maven 依赖

```xml
<dependency>
    <groupId>com.github.binarywang</groupId>
    <artifactId>weixin-java-miniapp</artifactId>
    <version>4.4.0</version>
</dependency>
```

#### 新增后端文件（6 个）

| 文件 | 作用 |
|------|------|
| `config/WxMaConfig.java` | WxMaService Bean 配置 |
| `controller/WxAuthController.java` | 3 个端点：login / bind / unbind |
| `service/IWxAuthService.java` | 微信认证服务接口 |
| `service/impl/WxAuthServiceImpl.java` | code2session、openid 查找、绑定逻辑 |
| `dto/WxLoginRequest.java` | `{ code: String }` |
| `dto/WxBindRequest.java` | `{ tempToken, username, password, orgId }` |

#### 修改已有文件（3 个）

| 文件 | 改动 |
|------|------|
| `SecurityConfig.java` | 添加 `/public/wx/**` 到 permitAll |
| `SysUser.java` | 添加 `wxOpenid` 字段 |
| `SysUserMapper.java` + `.xml` | 添加 `selectUserByWxOpenid` 方法 |

#### 新增 API 端点（仅 3 个）

| 方法 | 路径 | 认证 | 用途 |
|------|------|------|------|
| POST | `/public/wx/login` | 公开 | 微信 code 换 JWT，或返回 needBind |
| POST | `/public/wx/bind` | 公开 | 绑定系统账号 + 返回 JWT |
| POST | `/public/wx/unbind` | JWT | 解绑微信 |

### 3.5 微信登录流程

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

### 3.6 API 复用（15/17 页面零改动）

| 页面 | 后端 API |
|------|---------|
| 工作台首页 | `GET /dashboard/overview`、`/dashboard/todos`、`/notification/unread-count` |
| 工单列表 | `GET /mobile/wo/my-todo`、`/mobile/wo/my-created`、`/mobile/wo/pool` |
| 创建工单 | `POST /mobile/wo/create`、`/file/upload` |
| 工单详情 | `GET /mobile/wo/{id}`、`POST /mobile/wo/{id}/accept,process,complete,claim` |
| 审批列表 | `GET /workflow/task/todo`、`/workflow/task/done` |
| 审批详情 | `GET /workflow/task/{id}`、`POST /workflow/task/{id}/complete` |
| 筹备列表 | `GET /operation/renovation/page` |
| 筹备详情 | `GET /operation/renovation/{id}` |
| 收付总览 | `GET /dashboard/overview`、`/merchant/payment-plan/page` |
| 账单详情 | `GET /merchant/payment-plan/{id}`、`POST /merchant/payment-plan/register` |
| 意向列表 | `GET /merchant/intention/page` |
| 意向详情 | `GET /merchant/intention/{id}` |
| 合同列表 | `GET /merchant/contract/page` |
| 消息中心 | `GET /notification/list`、`PUT /notification/{id}/read` |
| 个人中心 | `GET /auth/user-info`、`POST /auth/logout` |

---

## 四、任务边界

### 包含在范围内

- 微信小程序前端（uni-app Vue3）17 个页面开发
- 后端微信认证模块（3 个 API + 配置）
- 数据库 `wx_openid` 字段迁移
- 与现有后端 API 的对接联调

### 不在范围内

- 微信支付集成
- 小程序云开发
- 后端业务逻辑修改（仅新增微信认证）
- App / H5 多端适配（仅微信小程序）
- 微信后台域名配置（需用户自行操作）

---

## 五、开发分期

### Phase 1（P0 核心）：认证 + 工作台 + 工单

```
T1  数据库迁移（wx_openid 字段）                     [后端]
T2  后端微信认证（WxAuthController + Service）        [后端]  ← T1
T3  SecurityConfig 放行 /public/wx/**                [后端]  ← T2
T4  小程序脚手架（uni-app Vue3 + Vite + uView Plus）  [小程序]
T5  request.js JWT 拦截器 + auth.js + image.js        [小程序] ← T4
T6  Pinia stores（user + app）                       [小程序] ← T4
T7  登录页 + 绑定页                                   [小程序] ← T2, T5
T8  TabBar + pages.json 路由（含分包配置）             [小程序] ← T4
T9  工作台首页（角色 KPI + 待办 + 快捷入口）            [小程序] ← T6, T8
T10 工单列表（待办/创建/工单池 tab 切换）               [小程序] ← T5, T8
T11 创建工单（含拍照上传）                             [小程序] ← T5
T12 工单详情（步骤条 + 时间线 + 操作按钮）              [小程序] ← T10
T13 消息中心                                         [小程序] ← T8
T14 个人中心                                         [小程序] ← T8
T15 端到端联调测试                                    [测试]   ← T7
```

### Phase 2（P1 业务）：审批 + 合同 + 意向

```
T16 审批列表页（待审/已审 tab）
T17 审批详情页（合同信息 + 审批记录 + 通过/驳回）
T18 意向列表页（品牌卡片 + 状态筛选）
T19 意向详情页（洽谈记录时间线 + 确认流程）
T20 合同列表页（状态筛选 + 信息卡片）
T21 通用组件抽取优化（StatusTag、TimelineItem、KpiCard）
```

### Phase 3（P2 扩展）：筹备 + 收付 + 增强

```
T22 筹备列表页（进度条卡片 + 状态筛选）
T23 筹备详情页（验收检查项 + 进度时间线）
T24 收付总览页（KPI + 趋势图 uCharts）
T25 账单详情页（账单信息 + 收款登记表单）
T26 微信订阅消息推送（审批通知、工单派单）
T27 离线缓存策略（首页数据缓存）
```

---

## 六、部署前置条件

- [x] 注册微信小程序账号（有测试用 appid）
- [x] 后端 HTTPS 域名 + SSL 证书
- [ ] 在微信后台配置服务器域名（request 合法域名）
- [ ] 配置 appid/secret 到后端 `.env` 环境变量

---

## 七、技术约束

1. **后端 Java 8**：不可使用 Java 9+ 特性
2. **微信小程序主包 ≤ 2MB**：通过分包策略解决
3. **所有 API 必须 HTTPS**：生产环境已具备
4. **JWT 认证**：复用现有 `accessToken + refreshToken` 机制
5. **跨域**：小程序直接请求后端域名，不存在跨域问题

---

> 📌 **下一步**：进入 6A 工作流 Architect 阶段，生成 `DESIGN_物管通小程序.md`（架构设计文档），然后拆分原子任务并开始实施。
