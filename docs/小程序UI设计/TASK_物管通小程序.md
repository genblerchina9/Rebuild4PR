# 物管通微信小程序 — 原子化任务文档

> 文档阶段：Atomize（原子化） | 状态：📋 任务拆分完成 | 日期：2026-03-04

---

## 任务依赖图

```mermaid
graph LR
    subgraph "Phase 1 — P0 核心"
        T1["T1 数据库迁移"]
        T2["T2 后端微信认证"]
        T3["T3 pom + yml 配置"]
        T4["T4 小程序脚手架"]
        T5["T5 request + auth + 工具"]
        T6["T6 Pinia Stores"]
        T7["T7 登录页 + 绑定页"]
        T8["T8 TabBar + pages.json"]
        T9["T9 工作台首页"]
        T10["T10 工单列表"]
        T11["T11 创建工单"]
        T12["T12 工单详情"]
        T13["T13 消息中心"]
        T14["T14 个人中心"]
        T15["T15 端到端联调"]
    end

    subgraph "Phase 2 — P1 业务"
        T16["T16 审批列表"]
        T17["T17 审批详情"]
        T18["T18 意向列表"]
        T19["T19 意向详情"]
        T20["T20 合同列表"]
        T21["T21 通用组件优化"]
    end

    subgraph "Phase 3 — P2 扩展"
        T22["T22 筹备列表"]
        T23["T23 筹备详情"]
        T24["T24 收付总览"]
        T25["T25 账单详情"]
        T26["T26 订阅消息推送"]
        T27["T27 离线缓存策略"]
    end

    T1 --> T2
    T3 --> T2
    T4 --> T5
    T4 --> T6
    T4 --> T8
    T5 --> T7
    T2 --> T7
    T6 --> T9
    T8 --> T9
    T8 --> T10
    T5 --> T10
    T5 --> T11
    T10 --> T12
    T8 --> T13
    T8 --> T14
    T7 --> T15
    T9 --> T15
    T10 --> T15
    T11 --> T15
    T12 --> T15
    T13 --> T15
    T14 --> T15

    T15 --> T16
    T15 --> T18
    T15 --> T20
    T16 --> T17
    T18 --> T19
    T16 --> T21

    T15 --> T22
    T22 --> T23
    T15 --> T24
    T24 --> T25
    T15 --> T26
    T15 --> T27
```

---

## Phase 1 — P0 核心（T1 ~ T15）

### T1: 数据库迁移 — SysUser 新增 wx_openid 字段

**输入契约**：
- MySQL 数据库可访问
- `sys_user` 表存在

**输出契约**：
- `sys_user` 表新增 `wx_openid VARCHAR(64)` 字段，带唯一索引
- `SysUser.java` 实体新增 `wxOpenid` 字段
- `SysUserMapper.java` 新增 `selectUserByWxOpenid(String openid)` 方法
- `SysUserMapper.xml` 新增对应 SQL + `Base_Column_List` 补充 `wx_openid`

**实现约束**：
- SQL 脚本：`backend/sql/57_wechat_miniprogram_init.sql`
- Java 8 兼容
- `@TableField("wx_openid")` 注解

**依赖关系**：
- 前置：无
- 后置：T2

**验收标准**：
- [ ] SQL 执行成功，`DESCRIBE sys_user` 包含 `wx_openid`
- [ ] `mvn compile` 通过
- [ ] `selectUserByWxOpenid` 可查询到数据（手动插入测试数据验证）

**预估复杂度**：低

---

### T2: 后端微信认证模块

**输入契约**：
- T1 完成（`wxOpenid` 字段和 Mapper 方法就绪）
- T3 完成（`weixin-java-miniapp` 依赖已添加）
- 微信小程序 AppID / Secret 可用

**输出契约**：
- `WxMaConfig.java` — 配置类，创建 `WxMaService` Bean
- `WxAuthController.java` — `/public/wx/login`、`/public/wx/bind`、`/public/wx/unbind` 3 个端点
- `IWxAuthService.java` — 接口定义
- `WxAuthServiceImpl.java` — 完整实现：code2session → openid 查找 → JWT 生成 / 账号绑定
- `WxLoginRequest.java` — 请求 DTO
- `WxBindRequest.java` — 请求 DTO

**实现约束**：
- Java 8（不用 `List.of()`、`var` 等）
- 使用 `@RequiredArgsConstructor` + `@Slf4j`
- 返回 `Result<T>` 统一响应格式
- `tempToken` 使用 JWT 临时令牌（有效期 10 分钟），payload 包含 openid
- `@Log` 注解：bind 和 unbind 操作需加操作日志
- 密码验证复用现有 `PasswordEncoder`
- JWT 生成复用现有 `JwtTokenProvider`

**依赖关系**：
- 前置：T1, T3
- 后置：T7

**验收标准**：
- [ ] `mvn compile` 通过
- [ ] `curl POST /api/public/wx/login` 返回正确格式（needBind 或 JWT）
- [ ] `curl POST /api/public/wx/bind` 绑定成功并返回 JWT
- [ ] `curl POST /api/public/wx/unbind` 解绑成功
- [ ] 已绑定用户再次 login 直接返回 JWT

**预估复杂度**：中

---

### T3: pom.xml + application.yml 配置

**输入契约**：
- `backend/pom.xml` 可编辑
- `backend/src/main/resources/application.yml` 可编辑

**输出契约**：
- `pom.xml` 新增 `weixin-java-miniapp 4.4.0` 依赖
- `application.yml` 新增微信小程序配置项（从环境变量读取）

**实现约束**：
- 依赖版本 `4.4.0`
- `application.yml` 配置使用环境变量引用：`${WECHAT_MINIAPP_APPID:}`、`${WECHAT_MINIAPP_SECRET:}`
- `.env` 中添加示例配置（但不提交到 git）

**依赖关系**：
- 前置：无
- 后置：T2

**验收标准**：
- [ ] `mvn compile` 通过（依赖下载成功）
- [ ] `WxMaService` 类可 import

**预估复杂度**：低

---

### T4: 小程序脚手架搭建

**输入契约**：
- Node.js 环境就绪
- 项目根目录 `D:/Rebuild4PR/` 可写

**输出契约**：

```
miniprogram/
├── package.json              # 依赖：vue3, pinia, uview-plus
├── vite.config.js            # uni-app Vite 配置
├── index.html
├── src/
│   ├── manifest.json         # 小程序配置（appid、权限声明）
│   ├── pages.json            # 路由配置（暂仅登录页，T8 完善）
│   ├── App.vue               # 全局生命周期
│   ├── main.js               # 入口：注册 Pinia、uView Plus
│   ├── uni.scss              # 全局样式变量（Style D 色彩）
│   └── static/               # 静态资源目录
│       └── tab/              # TabBar 图标（占位文件）
```

**实现约束**：
- 使用 `npx degit dcloudio/uni-preset-vue#vite` 或 `@dcloudio/vite-plugin-uni` 创建
- Vue 3 + Vite + TypeScript 可选（建议先用 JS，与 Web 前端保持一致）
- `uni.scss` 定义 Style D 全部设计变量
- 确认 `npm run dev:mp-weixin` 可正常生成 `dist/dev/mp-weixin`

**依赖关系**：
- 前置：无
- 后置：T5, T6, T8

**验收标准**：
- [ ] `npm install` 成功
- [ ] `npm run dev:mp-weixin` 生成 `dist/dev/mp-weixin` 目录
- [ ] 微信开发者工具导入 dist 目录可预览空白页
- [ ] `uni.scss` 包含所有 Style D 设计变量

**预估复杂度**：中

---

### T5: request.js + auth.js + format.js + image.js 工具层

**输入契约**：
- T4 完成（脚手架就绪）
- 参考 `frontend/src/utils/request.js` 模式

**输出契约**：

```
miniprogram/src/utils/
├── request.js    # uni.request 封装 + JWT 自动注入 + 401 刷新 + 请求队列
├── auth.js       # Token 存取（uni.getStorageSync/setStorageSync）
├── format.js     # formatDate / formatMoney / formatRelativeTime
└── image.js      # resolveImageUrl（处理后端返回的相对路径）
```

**实现约束**：
- `request.js` 必须实现：
  - `baseURL` 从 `manifest.json` 或环境变量读取
  - 请求拦截：自动注入 `Authorization: Bearer {token}`
  - 响应拦截：解析 `Result<T>` 格式，`code !== 200` 统一 toast 提示
  - 401 处理：静默刷新 accessToken，刷新期间请求入队列
  - 刷新失败：清除 Token，`uni.reLaunch` 跳转登录页
  - 超时设置：15 秒
- `auth.js`：`getToken()` / `setToken(token)` / `removeToken()` / `getRefreshToken()` / `setRefreshToken()` / `getUserInfo()` / `setUserInfo(info)` / `clearAll()`
- `image.js`：`resolveImageUrl(url)` — 如果 url 以 `/uploads/` 开头则拼接 baseURL
- `format.js`：`formatDate(date, pattern)` / `formatMoney(amount)` / `formatRelativeTime(date)`

**依赖关系**：
- 前置：T4
- 后置：T7, T10, T11

**验收标准**：
- [ ] `request.js` 可发起 HTTP 请求并正确解析响应
- [ ] `auth.js` Token 存取正常
- [ ] `format.js` 格式化函数输出正确
- [ ] `image.js` URL 拼接正确
- [ ] 401 刷新逻辑单元测试通过（可模拟）

**预估复杂度**：中

---

### T6: Pinia Stores — user.js + app.js

**输入契约**：
- T4 完成（Pinia 已安装注册）
- 参考 `frontend/src/stores/user.js` 和 `frontend/src/stores/dashboard.js` 模式

**输出契约**：

```
miniprogram/src/stores/
├── user.js   # 用户状态：token, refreshToken, userInfo, roles, permissions
└── app.js    # 全局状态：unreadCount, roleCode, isLoggedIn
```

**实现约束**：
- `user.js` actions：`wxLogin(code)` / `wxBind(data)` / `logout()` / `refreshUserInfo()` / `hasRole(role)` / `hasPermission(perm)`
- `app.js` actions：`loadUnreadCount()` / `setRoleCode(code)` / `reset()`
- 登录后自动设置 `app.isLoggedIn = true`
- 退出时清除所有状态 + Storage

**依赖关系**：
- 前置：T4
- 后置：T9

**验收标准**：
- [ ] `useUserStore()` 可调用 `wxLogin` / `wxBind` / `logout`
- [ ] `useAppStore()` 可调用 `loadUnreadCount`
- [ ] 状态持久化到 Storage（刷新后恢复）

**预估复杂度**：中

---

### T7: 登录页 + 绑定页

**输入契约**：
- T2 完成（后端微信认证 API 就绪）
- T5 完成（request.js + auth.js 就绪）
- T6 完成（user store 就绪）

**输出契约**：

```
miniprogram/src/pages/
├── login/index.vue    # 登录页：品牌 Logo + 微信一键登录按钮
└── bind/index.vue     # 绑定页：用户名 + 密码 + 组织选择 + 绑定按钮
```

**实现约束**：
- 登录页：
  - 品牌 Logo + "物管通" 标题 + 副标题
  - "微信一键登录" 按钮（渐变样式，Style D 主色）
  - 点击触发 `wx.login()` → `userStore.wxLogin(code)` → 判断 needBind
  - 已绑定直接跳转工作台；未绑定跳转绑定页
- 绑定页：
  - 用户名输入框 + 密码输入框 + 组织选择器
  - "绑定并登录" 按钮
  - 调用 `userStore.wxBind(data)` → 成功跳转工作台
  - 表单校验（非空）
- 遵循 Style D 设计规范

**依赖关系**：
- 前置：T2, T5, T6
- 后置：T15

**验收标准**：
- [ ] 登录页 UI 与原型一致（Style D 渐变按钮）
- [ ] 点击登录按钮触发 `wx.login()` 并调用后端 API
- [ ] 未绑定用户正确跳转到绑定页
- [ ] 绑定成功后跳转到工作台
- [ ] 已绑定用户登录直接进入工作台

**预估复杂度**：中

---

### T8: TabBar + pages.json 路由配置

**输入契约**：
- T4 完成（脚手架就绪）

**输出契约**：
- `pages.json` 完整路由配置（主包 6 页 + 3 分包）
- `static/tab/` 下 8 个 TabBar 图标文件（4 个默认 + 4 个选中态）
- TabBar 4 个入口：工作台 / 工单 / 消息 / 我的
- 分包预下载配置

**实现约束**：
- TabBar 图标使用 SVG 转 PNG（81×81px）
- 图标颜色：默认 `#8E8EA0`，选中 `#2B5AED`
- 配置 `preloadRule` 预下载分包
- 登录页和绑定页不在 TabBar 中

**依赖关系**：
- 前置：T4
- 后置：T9, T10, T13, T14

**验收标准**：
- [ ] 4 个 TabBar 页面可切换
- [ ] TabBar 图标和颜色正确
- [ ] 分包页面可正常跳转（`uni.navigateTo`）
- [ ] 分包预下载配置无报错

**预估复杂度**：低

---

### T9: 工作台首页

**输入契约**：
- T6 完成（Pinia stores 就绪）
- T8 完成（pages.json 路由就绪）
- 后端 API 就绪：`GET /dashboard/overview`、`GET /dashboard/todos`、`GET /notification/unread-count`

**输出契约**：
- `pages/home/index.vue` — 工作台首页

**实现约束**：
- 页面结构（从上到下）：
  1. **顶部渐变头部**：用户头像 + 欢迎语 + 角色标签 + 通知铃铛（带未读红点）
  2. **KPI 区域**：4 个 `KpiCard` 组件（毛玻璃效果），根据角色动态显示
  3. **快捷入口**：6-8 个圆形图标入口（创建工单/审批/筹备/合同/意向/账单）
  4. **待办列表**：`TodoCard` 列表，按时间倒序，最多显示 10 条，底部"查看全部"
- 下拉刷新 + 骨架屏加载态
- KPI 角色映射：
  - 物业/营运：工单数、完成率、筹备进度、设备报修
  - 招商：意向数、签约率、空置率、到期合同
  - 财务：应收金额、已收金额、逾期金额、收缴率
- 使用 `KpiCard` / `TodoCard` 组件

**依赖关系**：
- 前置：T6, T8
- 后置：T15

**验收标准**：
- [ ] KPI 卡片毛玻璃效果与 Style D 原型一致
- [ ] KPI 数据从 `/dashboard/overview` 正确加载
- [ ] 待办列表从 `/dashboard/todos` 正确加载
- [ ] 通知红点从 `/notification/unread-count` 正确加载
- [ ] 下拉刷新功能正常
- [ ] 不同角色显示不同 KPI

**预估复杂度**：高

---

### T10: 工单列表页

**输入契约**：
- T5 完成（request.js 就绪）
- T8 完成（pages.json 路由就绪）
- 后端 API 就绪：`GET /mobile/wo/my-todo`、`/mobile/wo/my-created`、`/mobile/wo/pool`

**输出契约**：
- `pages/workorder/list.vue` — 工单列表页

**实现约束**：
- 顶部 3 个 Tab：待办 / 我创建的 / 工单池
- 每个 Tab 对应不同 API
- 工单卡片显示：标题、类型标签、状态标签（`StatusTag`）、时间、位置
- 下拉刷新 + 上拉加载更多（分页）
- 空列表显示 `EmptyState` 组件
- 点击卡片跳转工单详情 `pagesWorkorder/workorder/detail?id=xxx`
- 右下角浮动"+" 按钮跳转创建工单

**依赖关系**：
- 前置：T5, T8
- 后置：T12, T15

**验收标准**：
- [ ] 3 个 Tab 切换正常
- [ ] 工单列表分页加载正常
- [ ] 状态标签颜色正确
- [ ] 空列表占位符显示
- [ ] 点击卡片跳转详情页
- [ ] 浮动按钮跳转创建页

**预估复杂度**：中

---

### T11: 创建工单页

**输入契约**：
- T5 完成（request.js 就绪）
- 后端 API 就绪：`POST /mobile/wo/create`、`POST /file/upload`

**输出契约**：
- `pagesWorkorder/workorder/create.vue` — 创建工单页

**实现约束**：
- 表单字段：
  - 工单标题（必填，文本）
  - 工单类型（必填，选择器：维修/保洁/安保/投诉/其他）
  - 紧急程度（必填，选择器：普通/紧急/非常紧急）
  - 位置描述（必填，文本）
  - 详细描述（必填，多行文本）
  - 图片上传（可选，`ImageUploader` 组件，最多 9 张）
- 底部提交按钮（渐变样式）
- 提交后跳转工单列表 + `uni.showToast` 成功提示
- 图片使用 `uni.uploadFile` 调用 `/api/file/upload`

**依赖关系**：
- 前置：T5
- 后置：T15

**验收标准**：
- [ ] 表单校验正常（必填项提示）
- [ ] 图片拍照 + 相册选择正常
- [ ] 图片上传到后端返回 URL
- [ ] 提交成功跳转列表页
- [ ] 表单数据正确传递到后端

**预估复杂度**：中

---

### T12: 工单详情页

**输入契约**：
- T10 完成（工单列表页可跳转）
- 后端 API 就绪：`GET /mobile/wo/{id}`、`POST /mobile/wo/{id}/accept,process,complete,claim`

**输出契约**：
- `pagesWorkorder/workorder/detail.vue` — 工单详情页

**实现约束**：
- 页面结构：
  1. **顶部状态卡片**：工单号 + 状态标签 + 创建时间
  2. **步骤条**：已创建 → 已接单 → 处理中 → 已完成
  3. **工单信息**：类型、位置、描述、图片（可预览大图）
  4. **处理时间线**：`TimelineItem` 列表（操作人 + 时间 + 内容）
  5. **底部操作栏**：根据工单状态和当前用户角色显示不同按钮
    - 待接单：接单 / 认领
    - 处理中：添加处理记录（可上传图片）/ 完成
- 操作后刷新页面数据
- 图片点击 `uni.previewImage` 预览大图

**依赖关系**：
- 前置：T10
- 后置：T15

**验收标准**：
- [ ] 工单信息正确显示
- [ ] 步骤条根据状态高亮
- [ ] 时间线按时间倒序显示
- [ ] 操作按钮根据状态动态显示
- [ ] 接单/完成操作成功并刷新页面
- [ ] 添加处理记录（含图片）正常

**预估复杂度**：高

---

### T13: 消息中心页

**输入契约**：
- T8 完成（pages.json 路由就绪）
- 后端 API 就绪：`GET /notification/list`、`PUT /notification/{id}/read`、`PUT /notification/read-all`

**输出契约**：
- `pages/message/index.vue` — 消息中心页

**实现约束**：
- 消息列表：标题 + 摘要 + 时间 + 未读红点
- 顶部"全部已读"按钮
- 点击消息标记已读 + 根据 `bizType` / `link` 跳转对应详情
- 下拉刷新 + 上拉加载更多
- 空列表占位符

**依赖关系**：
- 前置：T8
- 后置：T15

**验收标准**：
- [ ] 消息列表分页加载正常
- [ ] 未读消息红点显示
- [ ] 点击消息标记已读
- [ ] 全部已读功能正常
- [ ] 点击消息跳转对应详情页

**预估复杂度**：中

---

### T14: 个人中心页

**输入契约**：
- T8 完成（pages.json 路由就绪）
- 后端 API 就绪：`GET /auth/user-info`

**输出契约**：
- `pages/profile/index.vue` — 个人中心页

**实现约束**：
- 页面结构：
  1. **顶部用户卡片**：头像 + 姓名 + 角色 + 组织
  2. **功能菜单**：
    - 修改密码
    - 关于我们（版本号）
    - 退出登录
    - 解绑微信
- 退出登录：清除 Token + Storage → 跳转登录页
- 解绑微信：确认弹窗 → `POST /public/wx/unbind` → 清除 Token → 跳转登录页

**依赖关系**：
- 前置：T8
- 后置：T15

**验收标准**：
- [ ] 用户信息正确显示
- [ ] 退出登录正常
- [ ] 解绑微信正常
- [ ] 版本号从 `manifest.json` 读取

**预估复杂度**：低

---

### T15: 端到端联调测试

**输入契约**：
- T7 ~ T14 全部完成

**输出契约**：
- `ACCEPTANCE_物管通小程序.md` 初版（Phase 1 完成情况记录）
- 所有 Bug 修复

**实现约束**：
- 测试用例清单：
  1. 微信登录 → 首次 needBind → 绑定 → 进入工作台
  2. 微信登录 → 已绑定 → 直接进入工作台
  3. 工作台 KPI 数据加载 + 下拉刷新
  4. 待办列表加载 + 点击跳转
  5. 工单列表 3 Tab 切换 + 分页加载
  6. 创建工单 + 拍照上传 + 提交
  7. 工单详情 → 接单 → 添加记录 → 完成
  8. 消息列表加载 + 标记已读
  9. 个人中心 → 退出登录
  10. Token 过期自动刷新
  11. 网络断开提示
- 在微信开发者工具中完成全部测试

**依赖关系**：
- 前置：T7, T9, T10, T11, T12, T13, T14
- 后置：Phase 2

**验收标准**：
- [ ] 所有 10 个测试用例通过
- [ ] 主包大小 ≤ 2MB
- [ ] 无 console.error 报错
- [ ] 页面切换流畅无白屏

**预估复杂度**：高

---

## Phase 2 — P1 业务（T16 ~ T21）

### T16: 审批列表页

**输入契约**：
- Phase 1 完成
- 后端 API 就绪：`GET /workflow/task/todo`、`GET /workflow/task/done`

**输出契约**：
- `pagesApproval/approval/list.vue`

**实现约束**：
- 顶部 2 Tab：待审批 / 已审批
- 审批卡片：业务类型标签 + 标题 + 申请人 + 时间 + 状态
- 分页加载 + 空列表占位

**依赖关系**：前置 T15 | 后置 T17, T21

**验收标准**：
- [ ] 待审批列表正确加载
- [ ] 已审批列表正确加载
- [ ] Tab 切换和分页正常

**预估复杂度**：中

---

### T17: 审批详情页

**输入契约**：
- T16 完成
- 后端 API 就绪：`GET /workflow/task/{id}`、`POST /workflow/task/{id}/complete`

**输出契约**：
- `pagesApproval/approval/detail.vue`

**实现约束**：
- 业务信息展示（根据 businessType 显示合同/其他信息）
- 审批历史时间线
- 底部操作栏：通过 / 驳回（含意见输入框）
- 已审批状态只展示不操作

**依赖关系**：前置 T16 | 后置 无

**验收标准**：
- [ ] 审批信息正确显示
- [ ] 通过/驳回操作成功
- [ ] 审批历史时间线正确

**预估复杂度**：高

---

### T18: 意向列表页

**输入契约**：
- Phase 1 完成
- 后端 API 就绪：`GET /merchant/intention/page`

**输出契约**：
- `pagesBusiness/intention/list.vue`

**实现约束**：
- 意向卡片：品牌名 + Logo + 状态标签 + 业态 + 面积需求 + 创建时间
- 状态筛选下拉框
- 分页加载

**依赖关系**：前置 T15 | 后置 T19

**验收标准**：
- [ ] 意向列表正确加载
- [ ] 状态筛选功能正常
- [ ] 卡片信息完整

**预估复杂度**：中

---

### T19: 意向详情页

**输入契约**：
- T18 完成
- 后端 API 就绪：`GET /merchant/intention/{id}`

**输出契约**：
- `pagesBusiness/intention/detail.vue`

**实现约束**：
- 品牌信息卡片
- 洽谈记录时间线
- 意向金信息（如有）
- 只读展示，不做编辑

**依赖关系**：前置 T18 | 后置 无

**验收标准**：
- [ ] 详情信息正确显示
- [ ] 洽谈记录时间线正确

**预估复杂度**：中

---

### T20: 合同列表页

**输入契约**：
- Phase 1 完成
- 后端 API 就绪：`GET /merchant/contract/page`

**输出契约**：
- `pagesBusiness/contract/list.vue`

**实现约束**：
- 合同卡片：合同号 + 商户名 + 状态标签 + 签约日期 + 到期日期
- 状态筛选
- 分页加载
- 只读列表，点击可查看基本信息（无需跳转详情页，Phase 1 不做详情）

**依赖关系**：前置 T15 | 后置 无

**验收标准**：
- [ ] 合同列表正确加载
- [ ] 状态筛选功能正常
- [ ] 合同信息完整

**预估复杂度**：中

---

### T21: 通用组件抽取优化

**输入契约**：
- T16 ~ T20 完成

**输出契约**：
- 优化后的通用组件：`KpiCard` / `StatusTag` / `TimelineItem` / `TodoCard` / `EmptyState`
- 组件文档注释

**实现约束**：
- 统一 Props 定义和默认值
- 抽取重复样式到 `uni.scss`
- 确保所有页面组件引用路径一致

**依赖关系**：前置 T16 | 后置 Phase 3

**验收标准**：
- [ ] 所有组件 Props 定义完整
- [ ] 组件在所有页面使用正常
- [ ] 无重复代码

**预估复杂度**：低

---

## Phase 3 — P2 扩展（T22 ~ T27）

### T22: 筹备列表页

**输入契约**：Phase 2 完成 | 后端 API：`GET /operation/renovation/page`

**输出契约**：`pagesBusiness/renovation/list.vue`

**实现约束**：进度条卡片 + 状态筛选 + 分页

**依赖关系**：前置 T15 | 后置 T23

**验收标准**：
- [ ] 筹备列表正确加载
- [ ] 进度条显示正确

**预估复杂度**：中

---

### T23: 筹备详情页

**输入契约**：T22 完成 | 后端 API：`GET /operation/renovation/{id}`

**输出契约**：`pagesBusiness/renovation/detail.vue`

**实现约束**：验收检查项 + 进度时间线 + 只读展示

**依赖关系**：前置 T22 | 后置 无

**验收标准**：
- [ ] 详情信息正确显示
- [ ] 进度时间线正确

**预估复杂度**：中

---

### T24: 收付总览页

**输入契约**：Phase 2 完成 | 后端 API：`GET /dashboard/overview`、`GET /merchant/payment-plan/page`

**输出契约**：`pagesBusiness/finance/overview.vue`

**实现约束**：
- KPI 区域：应收/已收/逾期/收缴率
- 趋势图（uCharts 折线图）
- 最近账单列表

**依赖关系**：前置 T15 | 后置 T25

**验收标准**：
- [ ] KPI 数据正确
- [ ] 图表渲染正常
- [ ] 账单列表正确加载

**预估复杂度**：高

---

### T25: 账单详情页

**输入契约**：T24 完成 | 后端 API：`GET /merchant/payment-plan/{id}`

**输出契约**：`pagesBusiness/finance/payment.vue`

**实现约束**：账单信息 + 费项明细 + 收款记录 + 只读展示

**依赖关系**：前置 T24 | 后置 无

**验收标准**：
- [ ] 账单信息正确显示
- [ ] 费项明细正确

**预估复杂度**：中

---

### T26: 微信订阅消息推送

**输入契约**：Phase 2 完成

**输出契约**：
- 小程序端订阅消息授权逻辑
- 后端 `SubscribeMessageService` 调用微信推送 API

**实现约束**：
- 微信后台申请消息模板（审批通知、工单派单）
- 小程序调用 `wx.requestSubscribeMessage` 获取用户授权
- 后端在业务触发点调用推送 API

**依赖关系**：前置 T15 | 后置 无

**验收标准**：
- [ ] 用户授权弹窗正常
- [ ] 触发业务后用户收到微信消息

**预估复杂度**：高

---

### T27: 离线缓存策略

**输入契约**：Phase 2 完成

**输出契约**：
- 首页数据本地缓存逻辑（5 分钟过期）
- 网络恢复后自动刷新

**实现约束**：
- `uni.getStorageSync` / `uni.setStorageSync` 缓存首页 KPI + 待办
- 缓存 key 带时间戳，过期后重新请求
- 无网络时显示缓存数据 + "数据已缓存" 提示

**依赖关系**：前置 T15 | 后置 无

**验收标准**：
- [ ] 有缓存时秒开首页
- [ ] 过期后自动刷新
- [ ] 无网络时显示缓存数据

**预估复杂度**：中

---

## 任务统计

| 阶段 | 任务数 | 复杂度分布 | 预估范围 |
|------|--------|-----------|---------|
| Phase 1 | 15 | 低×4 中×8 高×3 | 后端 3 + 小程序 11 + 测试 1 |
| Phase 2 | 6 | 低×1 中×4 高×1 | 小程序 6 |
| Phase 3 | 6 | 中×4 高×2 | 小程序 4 + 后端 1 + 混合 1 |
| **合计** | **27** | | |

---

## 并行化建议

Phase 1 中可并行的任务组：

| 并行组 | 任务 | 说明 |
|--------|------|------|
| 组A（后端） | T1 → T3 → T2 | 后端微信认证链路 |
| 组B（小程序基础） | T4 → T5 / T6 / T8 | 脚手架完成后三路并行 |
| 组C（小程序页面） | T9 / T10 / T13 / T14 | 基础层就绪后页面并行 |
| 组D（工单分包） | T11 / T12 | 与组C 可并行 |

**最优执行路径**：组A 和组B 并行 → 组C 和组D 并行 → T15 集成测试

---

> 📌 **质量门控检查**：
> - ✅ 27 个任务覆盖全部 17 页面 + 后端 + 测试
> - ✅ 依赖关系无循环（DAG 图验证）
> - ✅ 每个任务可独立验证（验收标准明确）
> - ✅ 复杂度评估合理（高复杂度集中在首页和详情页）
> - ✅ 与 DESIGN 文档接口定义一致
