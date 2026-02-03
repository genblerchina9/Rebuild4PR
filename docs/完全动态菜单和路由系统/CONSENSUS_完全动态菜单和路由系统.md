# CONSENSUS - 完全动态菜单和路由系统

## 1. 最终需求确认

### 1.1 核心目标

实现**完全从数据库驱动的动态菜单和路由系统**，实现以下目标：

✅ **完全动态化**
- 移除router/index.js中的asyncRoutes硬编码（48-353行）
- 移除permission.js中的componentMap映射表（164-233行）
- 100%从数据库加载菜单和路由配置

✅ **约定式路由**
- 数据库存储相对路径（如：`system/user/index`）
- 前端自动拼接为完整路径（`@/views/system/user/index.vue`）
- 特殊组件（Layout、Empty）单独处理

✅ **懒加载优化**
- 使用Vite动态import实现按需加载
- 首屏只加载基础路由和当前页面
- 路由切换时按需加载对应组件

✅ **实时更新**
- 通过WebSocket推送菜单变更通知
- 客户端自动刷新路由和菜单
- 无需手动刷新页面

### 1.2 技术实现方案（已确认）

**前端架构：**
- RouteBuilder类：将菜单树转换为Vue Router配置
- componentLoader函数：约定式路由组件加载器
- 增强permission store：支持动态路由注册和重载
- MenuWebSocket类：管理WebSocket连接和消息处理

**后端架构：**
- WebSocketConfig：Spring WebSocket配置
- MenuWebSocketHandler：WebSocket消息处理器
- MenuService增强：集成WebSocket推送逻辑

**关键决策（Q6-Q9确认）：**

✅ **Q6: WebSocket Token认证**
- 使用Query参数传递Token（`ws://host/ws/menu?token=xxx`）
- Token过期时断开连接，客户端自动重连
- 重连时重新获取最新Token

✅ **Q7: 菜单更新推送策略**
- 全量推送所有在线用户
- 客户端根据用户权限判断是否需要刷新
- 使用菜单版本号避免重复刷新

✅ **Q8: 权限动态更新范围**
- 本期只实现菜单结构的实时更新（增删改）
- 用户权限变更需要重新登录才能生效
- 避免复杂度过高，保证系统稳定性

✅ **Q9: 组件加载失败处理**
- 不实现自动重试机制（避免死循环）
- 显示友好的错误占位组件
- 记录错误日志供开发者排查
- 用户可手动刷新页面重试

## 2. 技术方案细节

### 2.1 约定式路由规则

**路径映射规则：**

| 数据库component字段 | 前端组件路径 | 说明 |
|-------------------|-------------|------|
| `system/user/index` | `@/views/system/user/index.vue` | 业务组件 |
| `merchant/brand/index` | `@/views/merchant/brand/index.vue` | 业务组件 |
| `Layout` | `@/layouts/index.vue` | 布局组件 |
| `Empty` / `null` | `{ template: '<router-view />' }` | 占位组件 |
| 其他无效路径 | `@/views/error/ComponentLoadError.vue` | 错误降级 |

**组件加载器实现：**
```javascript
// componentLoader.js
export const componentLoader = (componentPath) => {
  // 特殊组件
  if (componentPath === 'Layout') {
    return () => import('@/layouts/index.vue')
  }
  if (!componentPath || componentPath === 'Empty') {
    return { template: '<router-view />' }
  }

  // 约定式路由：自动添加views前缀和.vue后缀
  const fullPath = `/views/${componentPath}.vue`

  // 懒加载
  return () => import(/* @vite-ignore */ `@${fullPath}`)
    .catch(err => {
      console.error(`组件加载失败: ${fullPath}`, err)
      return import('@/views/error/ComponentLoadError.vue')
    })
}
```

### 2.2 动态路由生成流程

**流程图：**
```
用户登录
  ↓
路由守卫 beforeEach
  ↓
检查Token → 无Token → 跳转登录页
  ↓ 有Token
检查是否已生成路由
  ↓ 未生成
permissionStore.generateRoutes()
  ↓
调用后端 GET /menu/user/{userId}
  ↓
获取用户菜单树（已按权限过滤）
  ↓
RouteBuilder.buildRoutes(menuTree)
  ↓
遍历菜单树，转换为路由配置
  - 目录(M) → 使用Layout包装
  - 菜单(C) → 使用componentLoader加载
  - 按钮(F) → 过滤不处理
  ↓
router.addRoute() 动态注册路由
  ↓
缓存路由配置到localStorage
  ↓
next({ ...to, replace: true })
  ↓
路由导航完成
```

**核心代码逻辑：**
```javascript
// router/index.js
router.beforeEach(async (to, from, next) => {
  // 1. 白名单直接放行
  const whiteList = ['/login', '/404', '/401']
  if (whiteList.includes(to.path)) {
    return next()
  }

  // 2. 检查Token
  if (!userStore.token) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }

  // 3. 已生成路由，直接放行
  if (permissionStore.isRoutesGenerated) {
    return next()
  }

  // 4. 首次进入，生成动态路由
  try {
    const accessRoutes = await permissionStore.generateRoutes()
    accessRoutes.forEach(route => router.addRoute(route))
    next({ ...to, replace: true })
  } catch (error) {
    console.error('路由生成失败:', error)
    // 尝试使用缓存或跳转登录
    userStore.logout()
    next({ path: '/login', query: { redirect: to.fullPath } })
  }
})
```

### 2.3 WebSocket实时推送

**连接建立：**
```javascript
// App.vue
onMounted(() => {
  if (userStore.token) {
    menuWebSocket.connect()
  }
})

// utils/websocket.js
connect() {
  const token = useUserStore().token
  const wsUrl = `ws://localhost:8092/ws/menu?token=${token}`
  this.ws = new WebSocket(wsUrl)

  this.ws.onopen = () => {
    console.log('菜单WebSocket连接成功')
    this.startHeartbeat() // 30秒心跳
  }

  this.ws.onmessage = (event) => {
    const data = JSON.parse(event.data)
    this.handleMessage(data)
  }

  this.ws.onclose = () => {
    console.log('WebSocket连接关闭')
    this.stopHeartbeat()
    setTimeout(() => this.connect(), 5000) // 5秒后重连
  }
}
```

**消息处理：**
```javascript
handleMessage(data) {
  if (data.type === 'MENU_UPDATE') {
    ElNotification({
      title: '菜单更新',
      message: '系统菜单已更新，正在重新加载...',
      type: 'info'
    })

    setTimeout(async () => {
      await permissionStore.reloadRoutes()
      ElNotification({
        title: '更新完成',
        message: '菜单已更新',
        type: 'success'
      })
    }, 1000)
  }
}
```

**后端推送：**
```java
// MenuServiceImpl.java
@Override
@Transactional
public boolean createMenu(SysMenu menu) {
    boolean result = menuMapper.insert(menu) > 0;
    if (result) {
        // 触发WebSocket推送
        menuWebSocketHandler.broadcastMenuUpdate(menu.getId(), "CREATE");
    }
    return result;
}
```

### 2.4 错误处理和降级

**组件加载失败：**
```javascript
componentLoader(path)
  .catch(() => import('@/views/error/ComponentLoadError.vue'))
```

**路由生成失败：**
```javascript
try {
  await generateRoutes()
} catch (error) {
  // 1. 尝试localStorage缓存
  const cachedRoutes = localStorage.getItem('cached_routes')
  if (cachedRoutes) {
    const routes = JSON.parse(cachedRoutes)
    routes.forEach(route => router.addRoute(route))
    return next({ ...to, replace: true })
  }

  // 2. 缓存不存在则重定向登录
  userStore.logout()
  next({ path: '/login' })
}
```

**WebSocket断连：**
```javascript
ws.onclose = () => {
  clearInterval(this.heartbeatTimer)
  setTimeout(() => this.connect(), 5000) // 5秒后重连
}
```

## 3. 验收标准

### 3.1 功能验收标准

| 验收项 | 标准 | 验证方法 |
|-------|------|---------|
| 移除硬编码路由 | router/index.js不包含asyncRoutes | 代码审查 |
| 移除组件映射表 | permission.js不包含componentMap | 代码审查 |
| 动态路由生成 | 所有路由从数据库加载 | 功能测试 |
| 约定式路由 | 组件路径自动映射 | 功能测试 |
| 懒加载生效 | Network面板显示按需加载 | 浏览器DevTools |
| 权限过滤 | 不同角色看到不同菜单 | 功能测试 |
| 实时更新 | 菜单变更1秒内推送 | 功能测试 |
| 组件加载失败降级 | 显示错误组件 | 错误模拟测试 |
| 路由生成失败降级 | 使用缓存或跳转登录 | 错误模拟测试 |
| WebSocket断连重连 | 5秒内自动重连 | 功能测试 |

### 3.2 性能验收标准

| 指标 | 目标值 | 测量工具 |
|------|-------|---------|
| 首屏加载时间（FCP） | < 2秒 | Lighthouse |
| 路由切换响应时间 | < 300ms | Performance API |
| 懒加载组件首次加载 | < 500ms | Network面板 |
| WebSocket连接建立 | < 1秒 | Network面板 |
| 菜单更新推送延迟 | < 1秒 | 时间戳对比 |

### 3.3 兼容性验收标准

- ✅ 现有数据库菜单配置无需修改
- ✅ 现有组件文件路径无需调整
- ✅ 现有权限控制逻辑正常工作
- ✅ 基础路由（登录、404）正常访问
- ✅ 不影响其他功能模块

## 4. 技术约束和集成方案

### 4.1 必须遵守的约束

**前端：**
- ✅ 使用Vue Router 4.x的addRoute API
- ✅ 使用Vite动态import（需要@vite-ignore注释）
- ✅ 使用Pinia composition API风格
- ✅ 遵循项目ESLint规则
- ✅ 使用Element Plus UI组件

**后端：**
- ✅ 使用Spring WebSocket标准
- ✅ 使用Spring Security进行Token验证
- ✅ 保持RESTful API规范
- ✅ 事务管理使用@Transactional

### 4.2 与现有系统集成

**前端集成点：**
- router/index.js：替换静态路由为动态生成
- stores/permission.js：增强路由生成和重载功能
- App.vue：集成WebSocket连接管理
- layouts/index.vue：无需修改，保持原有功能

**后端集成点：**
- MenuController：无需修改，已有完整接口
- MenuService：增加WebSocket推送逻辑
- SecurityConfig：添加WebSocket端点的安全配置
- WebSocketConfig：新增WebSocket配置类

**数据流：**
```
数据库 sys_menu表
  ↓
MenuService.getMenuTreeByUserId()
  ↓
MenuController.getUserMenuTree()
  ↓
前端 permissionStore.generateRoutes()
  ↓
RouteBuilder.buildRoutes()
  ↓
router.addRoute()
  ↓
用户界面显示菜单和路由
```

## 5. 任务边界确认

### 5.1 本次实现范围

**必须完成：**
- ✅ 创建RouteBuilder.js和componentLoader.js
- ✅ 重构router/index.js（移除asyncRoutes）
- ✅ 重构permission.js（移除componentMap，增强功能）
- ✅ 创建WebSocket配置和处理器（后端）
- ✅ 创建MenuWebSocket类（前端）
- ✅ 创建ComponentLoadError.vue错误组件
- ✅ 集成WebSocket到App.vue
- ✅ MenuService增加推送逻辑
- ✅ 编写单元测试和集成测试
- ✅ 编写用户文档和开发文档

**不在范围内：**
- ❌ 数据库表结构调整
- ❌ 现有组件文件重命名或移动
- ❌ 权限控制逻辑修改
- ❌ 用户认证流程调整
- ❌ 其他功能模块改造

### 5.2 向后兼容保证

- ✅ 保留constantRoutes（登录、404、首页等基础路由）
- ✅ 保留现有API接口签名
- ✅ 保留现有组件路径规范
- ✅ 保留现有权限标识格式
- ✅ 保留现有菜单数据格式

## 6. 风险和缓解措施

### 6.1 技术风险

| 风险 | 等级 | 缓解措施 |
|------|------|---------|
| Vite动态import类型推断失效 | 高 | 使用@vite-ignore + try-catch |
| WebSocket连接数过多 | 中 | 心跳检测 + 自动断连清理 |
| 路由缓存版本不一致 | 中 | 添加版本号校验 |
| 组件路径约定被误用 | 低 | 详细文档 + 错误提示 |

### 6.2 业务风险

| 风险 | 等级 | 缓解措施 |
|------|------|---------|
| 菜单更新导致当前页面失效 | 中 | 检测路由存在性 + 友好提示 |
| 实时更新影响用户操作 | 低 | 延迟1秒执行 + 通知提示 |
| 权限缓存不一致 | 低 | 版本号校验 + 重新登录 |

## 7. 实施计划

### 阶段1: 基础重构（预计2天）
- [ ] 创建RouteBuilder和componentLoader
- [ ] 重构permission.js store
- [ ] 简化router/index.js
- [ ] 测试基本的动态路由生成

### 阶段2: WebSocket集成（预计1天）
- [ ] 后端实现WebSocket端点
- [ ] 前端实现WebSocket管理器
- [ ] MenuService集成推送逻辑
- [ ] 测试实时更新功能

### 阶段3: 错误处理和优化（预计1天）
- [ ] 实现组件加载失败降级
- [ ] 实现路由生成失败降级
- [ ] 添加本地缓存机制
- [ ] 性能优化和测试

### 阶段4: 全面测试（预计1天）
- [ ] 功能测试（5个场景）
- [ ] 性能测试
- [ ] 兼容性测试
- [ ] 压力测试

**总计：5个工作日**

## 8. 最终共识确认

✅ **需求边界清晰**：明确了实现范围和边界
✅ **技术方案可行**：与现有架构完全对齐
✅ **验收标准明确**：功能、性能、兼容性标准具体可测
✅ **风险可控**：识别风险并制定了缓解措施
✅ **不确定性已解决**：Q6-Q9已确认方案

---

**文档版本:** v1.0
**创建时间:** 2026-02-02
**状态:** ✅ 共识达成，进入架构设计阶段
