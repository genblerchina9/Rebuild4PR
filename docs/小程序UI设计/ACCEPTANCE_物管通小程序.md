# ACCEPTANCE — 物管通微信小程序 Phase 1

> Phase 1 (P0 核心功能) 验收记录

## 验收总览

| 维度 | 状态 | 备注 |
|------|------|------|
| 后端编译 | ✅ 通过 | `mvn compile -q` 无错误 |
| 前端编译 | ✅ 通过 | `npm run build:mp-weixin` 输出 360KB |
| 主包大小 | ✅ 达标 | 360KB << 2MB 限制 |
| 分包策略 | ✅ 正常 | 主包118KB + 3个分包(38KB/12KB/48KB) |
| 页面完整性 | ✅ 8/8 | 所有Phase 1页面已实现 |
| 组件完整性 | ✅ 3/3 | KpiCard/StatusTag/TodoCard |
| 后端新增 | ✅ 完成 | WxAuth模块 + SQL迁移 |

## 任务完成清单

### T1: 数据库迁移 ✅
- 文件: `backend/sql/57_wechat_miniprogram_init.sql`
- 内容: `sys_user` 表新增 `wx_openid` 字段
- 验证: SQL 语法正确, `ALTER TABLE` + `CREATE INDEX`

### T2: 后端微信认证模块 ✅
- `config/WxMaConfig.java` — WxJava SDK Bean 配置
- `controller/WxAuthController.java` — 3个端点: login/bind/unbind
- `service/IWxAuthService.java` + `impl/WxAuthServiceImpl.java`
- `dto/WxLoginRequest.java`, `WxBindRequest.java`, `WxLoginResponse.java`
- 验证: `mvn compile` 通过

### T3: SecurityConfig 放行 ✅
- `SecurityConfig.java` 添加 `/public/wx/**` 到 permitAll
- `application.yml` 添加 `wechat.miniapp.appid/secret` 配置
- `pom.xml` 添加 `weixin-java-miniapp 4.4.0` 依赖

### T4: 小程序脚手架 ✅
- uni-app Vue3 + Vite 项目结构
- `package.json` 配置 HBuilderX CLI + uView Plus 3.x
- `vite.config.js`, `manifest.json`, `App.vue`, `main.js`
- `uni.scss` — Style D 完整设计变量体系

### T5: 基础工具层 ✅
- `utils/request.js` — uni.request 封装, JWT 注入, 401 刷新队列
- `utils/auth.js` — Token 存取 (uni.getStorageSync)
- `utils/format.js` — 日期/金额格式化
- `utils/image.js` — 图片 URL 处理

### T6: Pinia 状态管理 ✅
- `stores/user.js` — wxLogin/wxBind/logout/refreshUserInfo
- `stores/app.js` — unreadCount/statusBarHeight

### T7: 登录页 + 绑定页 ✅
- `pages/login/index.vue` — 品牌渐变头部 + 微信一键登录
- `pages/bind/index.vue` — 账号绑定表单 (用户名/密码/组织)

### T8: pages.json + TabBar + 分包 ✅
- 主包 6 页面: login, bind, home, workorder/list, message, profile
- 分包 A: pagesWorkorder (create, detail)
- 分包 B: pagesApproval (placeholder)
- 分包 C: pagesBusiness (placeholder)
- TabBar: 工作台 / 工单 / 消息 / 我的

### T9: 工作台首页 ✅
- `pages/home/index.vue` — 品牌渐变头部 + 问候语 + 通知铃铛
- KPI 面板 (2x2 毛玻璃卡片, 按角色动态显示)
- 快捷操作入口 (4列网格)
- 待办事项列表 (tab 筛选 + TodoCard)
- 门店概况 (CSS conic-gradient 环形图)
- 下拉刷新 + 动态状态栏适配

### T10: 工单列表 ✅
- `pages/workorder/list.vue` — Segment 切换 (工单/审批)
- 筛选标签 (待办/我创建的/工单池)
- 工单卡片 (状态Badge + 优先级指示器 + 类型图标)
- 下拉刷新 + 上拉加载更多 (分页)
- 浮动新建按钮 (FAB)

### T11: 创建工单 ✅
- `pagesWorkorder/workorder/create.vue`
- 表单: 标题/类型选择器/优先级选择器/位置/描述
- 拍照/相册上传 (最多9张, uni.chooseImage)
- 顺序上传图片 → 提交工单

### T12: 工单详情 ✅
- `pagesWorkorder/workorder/detail.vue`
- 步骤条 (创建→派单→处理中→完成→验收)
- 信息区 (编号/类型/优先级/位置/创建人/时间)
- 描述卡片 + 时间线 (含照片点击预览)
- 底部操作按钮 (根据状态动态显示: 接单/开始处理/完成/转派/认领)

### T13: 消息中心 ✅
- `pages/message/index.vue` — 全部已读按钮
- 按日期分组的通知列表
- 类型图标/颜色映射 (业务/审批/逾期/装修)
- 未读红点标记 + 点击标记已读并跳转

### T14: 个人中心 ✅
- `pages/profile/index.vue` — 渐变头像 (首字母)
- 信息卡 (用户名/角色/部门)
- 菜单项 (通知设置/解绑微信/关于)
- 退出登录 (确认弹窗) + 解绑微信

### T15: 端到端联调测试 ⏳ 待执行
- 需要实际运行后端服务
- 需要微信开发者工具导入 `dist/build/mp-weixin`
- 需要配置真实的微信小程序 AppID/Secret

## 组件交付清单

| 组件 | 文件 | 功能 |
|------|------|------|
| KpiCard | `components/KpiCard.vue` | 毛玻璃 KPI 指标卡 (图标+数值+标签) |
| StatusTag | `components/StatusTag.vue` | 颜色编码状态标签 |
| TodoCard | `components/TodoCard.vue` | 待办事项卡片 (左侧色条+标题+副标题+时间) |

## API 层交付清单

| 模块 | 文件 | 端点数 |
|------|------|--------|
| 认证 | `api/auth.js` | 3 (wxLogin/wxBind/wxUnbind) |
| 工作台 | `api/dashboard.js` | 2 (getOverview/getTodos) |
| 工单 | `api/workOrder.js` | 7 (CRUD + 状态操作) |
| 通知 | `api/notification.js` | 4 (列表/标记已读/全部已读/未读数) |
| 文件 | `api/file.js` | 1 (uploadFile) |

## 构建产物

```
dist/build/mp-weixin/          360KB (总计)
├── pages/                     118KB (主包页面)
│   ├── login/                  登录页
│   ├── bind/                   绑定页
│   ├── home/                   工作台
│   ├── workorder/              工单列表
│   ├── message/                消息中心
│   └── profile/                个人中心
├── pagesWorkorder/             38KB  (分包A)
│   └── workorder/
│       ├── create              创建工单
│       └── detail              工单详情
├── pagesApproval/              12KB  (分包B, Phase 2)
├── pagesBusiness/              48KB  (分包C, Phase 2)
├── components/                 KpiCard, StatusTag, TodoCard
├── api/                        5个API模块
├── common/                     vendor.js 公共依赖
├── stores/                     user + app stores
└── utils/                      request, auth, format, image
```

## 遗留事项

### T15 联调测试前置条件
1. 执行 `backend/sql/57_wechat_miniprogram_init.sql` 迁移数据库
2. 在 `application.yml` 配置真实的微信小程序 `appid` 和 `secret`
3. 启动后端服务 (`mvn spring-boot:run`)
4. 用微信开发者工具导入 `miniprogram/dist/build/mp-weixin` 目录
5. 在微信开发者工具中配置 AppID
6. 测试登录 → 绑定 → 工作台 → 工单CRUD → 消息 → 个人中心 完整流程

### Phase 2 待开发 (T16-T21)
- 审批列表/详情页 (pagesApproval 分包)
- 意向列表/详情页 (pagesBusiness 分包)
- 合同列表页 (pagesBusiness 分包)
- 组件优化与性能调优

### Phase 3 待开发 (T22-T27)
- 装修列表/详情页
- 财务概览/付款页
- 微信订阅消息
- 离线缓存机制
