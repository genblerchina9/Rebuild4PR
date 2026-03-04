# 物管通微信小程序 — 架构设计文档

> 文档阶段：Architect（架构） | 状态：📐 设计完成 | 日期：2026-03-04

---

## 一、整体架构图

```mermaid
graph TB
    subgraph "微信客户端"
        MP["物管通小程序<br/>uni-app Vue3 + Vite<br/>uView Plus 3.x + Pinia"]
    end

    subgraph "小程序分包"
        Main["主包 ≤2MB<br/>登录/工作台/工单列表/消息/我的"]
        SubA["分包A: pagesWorkorder<br/>创建工单/工单详情"]
        SubB["分包B: pagesApproval<br/>审批列表/审批详情"]
        SubC["分包C: pagesBusiness<br/>筹备/收付/意向/合同"]
    end

    subgraph "后端 API (Spring Boot 2.7.18)"
        NewAPI["新增模块<br/>WxAuthController<br/>/public/wx/login|bind|unbind"]
        ExistAPI["现有 API 复用<br/>Dashboard / MobileWO /<br/>Workflow / Contract /<br/>Notification / Renovation /<br/>Intention / PaymentPlan"]
        Auth["JWT 认证<br/>JwtTokenFilter<br/>accessToken 2h + refreshToken 30d"]
    end

    subgraph "数据层"
        MySQL["MySQL<br/>sys_user + wx_openid"]
        Redis["Redis<br/>Token 缓存"]
    end

    subgraph "微信开放平台"
        WxAPI["微信服务器<br/>code2session API"]
    end

    MP --> Main
    MP --> SubA
    MP --> SubB
    MP --> SubC

    Main -->|"HTTPS + JWT"| Auth
    SubA -->|"HTTPS + JWT"| Auth
    SubB -->|"HTTPS + JWT"| Auth
    SubC -->|"HTTPS + JWT"| Auth

    Auth --> NewAPI
    Auth --> ExistAPI
    NewAPI -->|"code2session"| WxAPI
    NewAPI --> MySQL
    ExistAPI --> MySQL
    Auth --> Redis
```

---

## 二、小程序分层架构

```mermaid
graph TB
    subgraph "表现层 Pages"
        P1["login/index"]
        P2["bind/index"]
        P3["home/index"]
        P4["workorder/list"]
        P5["message/index"]
        P6["profile/index"]
        P7["workorder/create"]
        P8["workorder/detail"]
    end

    subgraph "组件层 Components"
        C1["KpiCard — 毛玻璃指标卡"]
        C2["StatusTag — 状态标签"]
        C3["TodoCard — 待办卡片"]
        C4["TimelineItem — 时间线条目"]
        C5["ImageUploader — 拍照上传"]
        C6["EmptyState — 空列表占位"]
    end

    subgraph "状态层 Stores (Pinia)"
        S1["user.js — token/用户信息/角色"]
        S2["app.js — 全局状态/未读数/角色"]
    end

    subgraph "API 层"
        A1["auth.js — 微信登录/绑定"]
        A2["dashboard.js — 工作台数据"]
        A3["workOrder.js — 工单 CRUD"]
        A4["notification.js — 通知"]
        A5["file.js — 文件上传"]
    end

    subgraph "基础层 Utils"
        U1["request.js — uni.request + JWT"]
        U2["auth.js — Token 存取"]
        U3["format.js — 日期/金额"]
        U4["image.js — 图片 URL"]
    end

    P1 & P2 & P3 & P4 & P5 & P6 & P7 & P8 --> C1 & C2 & C3 & C4 & C5 & C6
    P1 & P2 & P3 & P4 & P5 & P6 & P7 & P8 --> S1 & S2
    S1 & S2 --> A1 & A2 & A3 & A4 & A5
    A1 & A2 & A3 & A4 & A5 --> U1
    U1 --> U2 & U3 & U4
```

---

## 三、后端新增模块设计

### 3.1 新增文件清单

| 文件 | 路径 | 职责 |
|------|------|------|
| `WxMaConfig.java` | `config/` | `@Configuration`，读取 `wechat.miniapp.appid/secret`，创建 `WxMaService` Bean |
| `WxAuthController.java` | `controller/` | `@RestController("/public/wx")`，3 个端点 |
| `IWxAuthService.java` | `service/` | 微信认证服务接口 |
| `WxAuthServiceImpl.java` | `service/impl/` | code2session、openid 查找、绑定/解绑逻辑 |
| `WxLoginRequest.java` | `dto/` | `{ code: String }` |
| `WxBindRequest.java` | `dto/` | `{ tempToken, username, password, orgId }` |

### 3.2 修改文件清单

| 文件 | 改动内容 |
|------|---------|
| `pom.xml` | 新增 `weixin-java-miniapp 4.4.0` 依赖 |
| `application.yml` | 新增 `wechat.miniapp.appid` / `wechat.miniapp.secret` 配置项（从环境变量读取） |
| `SysUser.java` | 新增字段 `wxOpenid` (String, `@TableField("wx_openid")`) |
| `SysUserMapper.java` | 新增方法 `selectUserByWxOpenid(String openid)` |
| `SysUserMapper.xml` | 新增 `<select id="selectUserByWxOpenid">` + `Base_Column_List` 补充 `wx_openid` |

> **注意**：`SecurityConfig.java` 无需修改 — `/public/**` 已在 permitAll 列表中，`/public/wx/**` 自动放行。

### 3.3 新增 SQL 迁移

```sql
-- backend/sql/57_wechat_miniprogram_init.sql
ALTER TABLE sys_user ADD COLUMN wx_openid VARCHAR(64) DEFAULT NULL COMMENT '微信小程序openid';
CREATE UNIQUE INDEX idx_sys_user_wx_openid ON sys_user(wx_openid);
```

### 3.4 API 端点定义

#### POST `/public/wx/login` — 微信登录

**请求体**：
```json
{ "code": "wx_login_code_xxx" }
```

**响应（已绑定）**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "needBind": false,
    "accessToken": "eyJhbG...",
    "refreshToken": "eyJhbG...",
    "userInfo": {
      "id": "1234567890",
      "username": "zhangsan",
      "realname": "张三",
      "roles": ["recruitment_manager"],
      "permissions": ["wo:view", "wo:create"]
    }
  }
}
```

**响应（未绑定）**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "needBind": true,
    "tempToken": "temp_xxx_openid_encrypted"
  }
}
```

#### POST `/public/wx/bind` — 绑定系统账号

**请求体**：
```json
{
  "tempToken": "temp_xxx_openid_encrypted",
  "username": "zhangsan",
  "password": "pwd123",
  "orgId": 1
}
```

**响应**：同 login 已绑定响应格式。

#### POST `/public/wx/unbind` — 解绑微信

**请求头**：`Authorization: Bearer {accessToken}`

**响应**：
```json
{
  "code": 200,
  "message": "微信解绑成功",
  "data": null
}
```

---

## 四、微信登录时序图

```mermaid
sequenceDiagram
    participant U as 用户
    participant MP as 小程序
    participant WX as 微信服务器
    participant BE as 后端API
    participant DB as MySQL

    Note over U,DB: 场景1: 首次登录（未绑定）

    U->>MP: 打开小程序
    MP->>WX: wx.login() 获取 code
    WX-->>MP: code
    MP->>BE: POST /public/wx/login {code}
    BE->>WX: code2session(code)
    WX-->>BE: {openid, session_key}
    BE->>DB: SELECT * FROM sys_user WHERE wx_openid = ?
    DB-->>BE: 无记录
    BE-->>MP: {needBind: true, tempToken}
    MP->>U: 显示绑定页面

    U->>MP: 输入用户名 + 密码 + 组织
    MP->>BE: POST /public/wx/bind {tempToken, username, password, orgId}
    BE->>DB: 验证账号密码
    DB-->>BE: 用户信息
    BE->>DB: UPDATE sys_user SET wx_openid = ? WHERE id = ?
    BE-->>MP: {accessToken, refreshToken, userInfo}
    MP->>MP: 存储 Token → 跳转工作台

    Note over U,DB: 场景2: 再次登录（已绑定）

    U->>MP: 打开小程序
    MP->>WX: wx.login() 获取 code
    WX-->>MP: code
    MP->>BE: POST /public/wx/login {code}
    BE->>WX: code2session(code)
    WX-->>BE: {openid, session_key}
    BE->>DB: SELECT * FROM sys_user WHERE wx_openid = ?
    DB-->>BE: 用户记录
    BE-->>MP: {needBind: false, accessToken, refreshToken, userInfo}
    MP->>MP: 存储 Token → 跳转工作台
```

---

## 五、小程序 request.js 核心设计

```
┌────────────────────────────────────────────────────────────────┐
│                    request.js 核心流程                          │
│                                                                │
│  业务调用 → request(options)                                    │
│    │                                                           │
│    ├─ 1. 注入 Header: Authorization = Bearer {token}           │
│    ├─ 2. 拼接 baseURL + url                                    │
│    ├─ 3. uni.request(options)                                  │
│    │                                                           │
│    ├─ 成功 (statusCode 200)                                    │
│    │   ├─ data.code === 200 → resolve(data.data)               │
│    │   └─ data.code !== 200 → uni.showToast(data.message)      │
│    │                          → reject(data)                   │
│    │                                                           │
│    ├─ 401 (Token 过期)                                         │
│    │   ├─ isRefreshing = false?                                │
│    │   │   ├─ Y → 发起 refreshToken 请求                       │
│    │   │   │      ├─ 成功 → 更新 Token → 重放队列               │
│    │   │   │      └─ 失败 → 清除 Token → 跳转登录页             │
│    │   │   └─ N → 加入等待队列                                  │
│    │   └─ 重放原始请求                                          │
│    │                                                           │
│    └─ 其他错误 → uni.showToast(错误信息) → reject               │
└────────────────────────────────────────────────────────────────┘
```

**Token 存储方案**：

| 存储项 | key | API |
|-------|-----|-----|
| accessToken | `token` | `uni.getStorageSync('token')` / `uni.setStorageSync('token', val)` |
| refreshToken | `refreshToken` | `uni.getStorageSync('refreshToken')` / `uni.setStorageSync(...)` |
| 用户信息 | `userInfo` | `uni.getStorageSync('userInfo')` / `uni.setStorageSync(...)` |

---

## 六、pages.json 路由与分包配置

```json
{
  "pages": [
    { "path": "pages/login/index", "style": { "navigationBarTitleText": "物管通" } },
    { "path": "pages/bind/index", "style": { "navigationBarTitleText": "绑定账号" } },
    { "path": "pages/home/index", "style": { "navigationBarTitleText": "工作台", "enablePullDownRefresh": true } },
    { "path": "pages/workorder/list", "style": { "navigationBarTitleText": "工单", "enablePullDownRefresh": true } },
    { "path": "pages/message/index", "style": { "navigationBarTitleText": "消息", "enablePullDownRefresh": true } },
    { "path": "pages/profile/index", "style": { "navigationBarTitleText": "我的" } }
  ],
  "subPackages": [
    {
      "root": "pagesWorkorder",
      "pages": [
        { "path": "workorder/create", "style": { "navigationBarTitleText": "创建工单" } },
        { "path": "workorder/detail", "style": { "navigationBarTitleText": "工单详情" } }
      ]
    },
    {
      "root": "pagesApproval",
      "pages": [
        { "path": "approval/list", "style": { "navigationBarTitleText": "审批" } },
        { "path": "approval/detail", "style": { "navigationBarTitleText": "审批详情" } }
      ]
    },
    {
      "root": "pagesBusiness",
      "pages": [
        { "path": "renovation/list", "style": { "navigationBarTitleText": "开业筹备" } },
        { "path": "renovation/detail", "style": { "navigationBarTitleText": "筹备详情" } },
        { "path": "finance/overview", "style": { "navigationBarTitleText": "收付管理" } },
        { "path": "finance/payment", "style": { "navigationBarTitleText": "账单详情" } },
        { "path": "intention/list", "style": { "navigationBarTitleText": "招商意向" } },
        { "path": "intention/detail", "style": { "navigationBarTitleText": "意向详情" } },
        { "path": "contract/list", "style": { "navigationBarTitleText": "合同管理" } }
      ]
    }
  ],
  "preloadRule": {
    "pages/workorder/list": { "network": "all", "packages": ["pagesWorkorder"] },
    "pages/home/index": { "network": "wifi", "packages": ["pagesApproval", "pagesBusiness"] }
  },
  "tabBar": {
    "color": "#8E8EA0",
    "selectedColor": "#2B5AED",
    "borderStyle": "white",
    "backgroundColor": "#FFFFFF",
    "list": [
      { "pagePath": "pages/home/index", "text": "工作台", "iconPath": "static/tab/home.png", "selectedIconPath": "static/tab/home-active.png" },
      { "pagePath": "pages/workorder/list", "text": "工单", "iconPath": "static/tab/order.png", "selectedIconPath": "static/tab/order-active.png" },
      { "pagePath": "pages/message/index", "text": "消息", "iconPath": "static/tab/message.png", "selectedIconPath": "static/tab/message-active.png" },
      { "pagePath": "pages/profile/index", "text": "我的", "iconPath": "static/tab/profile.png", "selectedIconPath": "static/tab/profile-active.png" }
    ]
  },
  "globalStyle": {
    "navigationBarTextStyle": "black",
    "navigationBarTitleText": "物管通",
    "navigationBarBackgroundColor": "#FFFFFF",
    "backgroundColor": "#F5F6FA",
    "backgroundTextStyle": "dark"
  }
}
```

---

## 七、数据流向图

```mermaid
sequenceDiagram
    participant User as 用户操作
    participant Page as 页面视图
    participant Store as Pinia Store
    participant API as API 层
    participant Req as request.js
    participant BE as 后端 Controller
    participant Svc as Service
    participant DB as MySQL

    User->>Page: 触发操作（下拉刷新/点击）
    Page->>Store: dispatch action
    Store->>API: 调用 API 方法
    API->>Req: request({ url, method, data })
    Req->>Req: 注入 JWT Header
    Req->>BE: HTTPS 请求
    BE->>Svc: 业务逻辑
    Svc->>DB: SQL 查询
    DB-->>Svc: 数据
    Svc-->>BE: 处理结果
    BE-->>Req: Result<T> {code, message, data}
    Req-->>API: 解析 data
    API-->>Store: 更新 state
    Store-->>Page: 响应式渲染
    Page-->>User: 界面更新
```

---

## 八、异常处理策略

| 场景 | 触发条件 | 处理方式 |
|------|---------|---------|
| 网络断开 | `uni.request` 失败 `errMsg` 包含 `fail` | `uni.showToast({ title: '网络连接失败', icon: 'none' })`，页面显示重试按钮 |
| 401 未授权 | 响应 `statusCode === 401` | 静默刷新 accessToken；刷新失败则清除 Token 跳转登录页 |
| 403 无权限 | 响应 `data.code === 403` | `uni.showToast({ title: '暂无权限', icon: 'none' })` |
| 500 服务端错误 | 响应 `statusCode === 500` | `uni.showToast({ title: data.message \|\| '服务器异常', icon: 'none' })` |
| 微信登录失败 | `wx.login` 返回错误 | 显示"登录失败，请重试"提示 + 重试按钮 |
| Token 过期 | refreshToken 也过期（30天） | 清除所有缓存，重新走微信登录 → 因 openid 已绑定可自动登录 |
| 接口超时 | 请求 > 15s 无响应 | `uni.showToast({ title: '请求超时', icon: 'none' })` |
| 文件上传失败 | 图片大小超限或格式错误 | 前端校验 ≤10MB + jpg/png，上传失败提示重试 |

---

## 九、设计约束与原则

### 9.1 设计约束

1. **后端 Java 8**：不使用 Java 9+ 特性（`List.of()`、`var`、`switch` 表达式等）
2. **主包 ≤ 2MB**：通过分包策略保证，组件和静态资源按需加载
3. **所有 API 必须 HTTPS**：小程序硬性要求
4. **JWT 复用**：复用现有 `accessToken + refreshToken` 双 Token 机制
5. **零后端业务改动**：只新增微信认证模块，不改动任何现有业务 API

### 9.2 设计原则

1. **最小改动**：后端仅新增 6 个文件 + 修改 5 个文件，不影响现有 Web 前端功能
2. **模式复用**：小程序 `request.js` / `stores` / `api` 模式完全复用 Web 前端成熟模式
3. **分包优先**：非首屏页面全部放入分包，确保首屏加载速度
4. **角色自适应**：工作台 KPI 和快捷入口根据用户角色动态显示
5. **Style D 一致性**：所有页面严格遵循 CONSENSUS 中定义的设计规范（色彩、圆角、阴影、毛玻璃）

---

## 十、核心组件接口定义

### 10.1 KpiCard 组件

```
Props:
  title: String     — 指标名称（如"本月工单"）
  value: Number     — 指标值
  unit: String      — 单位（"单"、"万元"等）
  trend: Number     — 环比变化百分比（正数↑ 负数↓）
  icon: String      — 图标名称
  color: String     — 渐变起始色（默认主色）

样式: 毛玻璃背景 rgba(255,255,255,0.18) + backdrop-filter: blur(12px)
```

### 10.2 StatusTag 组件

```
Props:
  status: String    — 状态值（PENDING/PROCESSING/COMPLETED/CLOSED 等）
  type: String      — 业务类型（workorder/approval/contract/renovation）

自动映射状态到颜色和文案
```

### 10.3 ImageUploader 组件

```
Props:
  maxCount: Number  — 最大图片数（默认 9）
  maxSize: Number   — 单张最大 MB（默认 10）

Events:
  @change(fileList) — 文件列表变更

内部调用: uni.chooseImage → uni.uploadFile → /api/file/upload
```

### 10.4 TodoCard 组件

```
Props:
  title: String     — 待办标题
  desc: String      — 描述
  time: String      — 时间
  type: String      — 类型（approval/workorder/contract/billing）
  status: String    — 状态

Events:
  @click            — 点击跳转对应详情页
```

---

> 📌 **质量门控检查**：
> - ✅ 架构图清晰（Mermaid 可渲染）
> - ✅ 接口定义完整（3 个新增 API + 请求/响应格式）
> - ✅ 与现有系统无冲突（`/public/**` 已放行，无需改 SecurityConfig）
> - ✅ 设计可行性验证（复用现有 API，后端改动极小）
> - ✅ 分层设计明确（5 层架构 + 各层职责）
