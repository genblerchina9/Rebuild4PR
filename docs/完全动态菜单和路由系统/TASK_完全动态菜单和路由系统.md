# TASK - 完全动态菜单和路由系统任务拆分

## 任务依赖关系图

```mermaid
graph TD
    T1[Task-1: 创建基础工具类] --> T2[Task-2: 重构permission store]
    T1 --> T3[Task-3: 重构router配置]

    T2 --> T4[Task-4: 创建错误组件]
    T3 --> T4

    T4 --> T5[Task-5: 前端集成测试]

    T6[Task-6: 后端WebSocket配置] --> T7[Task-7: MenuService集成推送]

    T7 --> T8[Task-8: 前端WebSocket客户端]

    T8 --> T9[Task-9: 实时更新集成测试]

    T5 --> T10[Task-10: 全面测试和文档]
    T9 --> T10

    style T1 fill:#e3f2fd
    style T6 fill:#e3f2fd
    style T5 fill:#fff3e0
    style T9 fill:#fff3e0
    style T10 fill:#c8e6c9
```

---

## Task-1: 创建基础工具类

### 📋 任务概述
创建RouteBuilder和componentLoader两个核心工具类，实现菜单树到路由配置的转换和约定式组件加载。

### 📥 输入契约

**前置依赖:**
- ✅ 无前置依赖（独立任务）

**输入数据:**
- sys_menu表结构定义（已存在）
- Vue Router 4.x API文档
- Vite动态import语法规范

**环境依赖:**
- Node.js 16+
- Vite 4.x
- Vue Router 4.x

### 📤 输出契约

**输出文件:**
1. `frontend/src/router/RouteBuilder.js`
2. `frontend/src/router/componentLoader.js`
3. `frontend/src/utils/errorLogger.js`

**交付物:**
- RouteBuilder类，包含buildRoutes和transformMenuItem方法
- componentLoader函数，支持约定式路由和错误降级
- errorLogger工具函数，用于记录错误日志

**验收标准:**
- [ ] RouteBuilder能正确转换菜单树为路由配置
- [ ] 支持目录(M)、菜单(C)、按钮(F)三种类型
- [ ] componentLoader能正确加载组件
- [ ] 特殊组件(Layout、Empty)处理正确
- [ ] 组件加载失败能降级到错误组件
- [ ] 错误日志记录到localStorage
- [ ] 代码通过ESLint检查
- [ ] 包含JSDoc注释

### 🔧 实现约束

**技术栈:**
- ES6+ JavaScript
- Vue Router 4.x API
- Vite动态import

**接口规范:**
```javascript
// RouteBuilder.js
export class RouteBuilder {
  buildRoutes(menuTree: SysMenu[]): RouteRecordRaw[]
  transformMenuItem(menu: SysMenu): RouteRecordRaw | null
  generateRouteName(menu: SysMenu): string
}

// componentLoader.js
export function componentLoader(componentPath: string): Component | (() => Promise<Component>)

// errorLogger.js
export function logError(log: ErrorLog): void
```

**质量要求:**
- 代码覆盖率 > 80%（单元测试）
- 通过ESLint检查（无警告）
- 性能：transformMenuItem单次执行 < 5ms

### 🔗 依赖关系

**后置任务:**
- Task-2: 重构permission store（依赖RouteBuilder）
- Task-3: 重构router配置（依赖componentLoader）

**并行任务:**
- Task-6: 后端WebSocket配置（可并行）

---

## Task-2: 重构permission store

### 📋 任务概述
增强permission.js store，移除componentMap硬编码，实现动态路由生成和重载功能。

### 📥 输入契约

**前置依赖:**
- ✅ Task-1完成（需要RouteBuilder和componentLoader）

**输入数据:**
- 现有permission.js代码
- GET /menu/user/:userId API响应格式
- RouteBuilder和componentLoader API

**环境依赖:**
- Pinia状态管理库
- Axios HTTP客户端

### 📤 输出契约

**输出文件:**
1. `frontend/src/stores/permission.js`（修改）

**交付物:**
- 移除componentMap映射表（164-233行）
- 移除componentAliasMap映射表
- 移除loadView方法
- 实现generateRoutes方法（使用RouteBuilder）
- 实现reloadRoutes方法
- 增加menuVersion状态
- 增加路由缓存逻辑

**验收标准:**
- [ ] componentMap完全移除
- [ ] generateRoutes调用RouteBuilder生成路由
- [ ] 路由配置缓存到localStorage
- [ ] reloadRoutes能正确移除旧路由并添加新路由
- [ ] 支持菜单版本号管理
- [ ] 代码通过ESLint检查
- [ ] 现有功能不受影响（向后兼容）

### 🔧 实现约束

**技术栈:**
- Pinia composition API
- Vue 3 Composition API
- LocalStorage API

**接口规范:**
```javascript
export const usePermissionStore = defineStore('permission', () => {
  // 状态
  const routes = ref([])
  const menuTree = ref([])
  const isRoutesGenerated = ref(false)
  const menuVersion = ref(0)

  // 方法
  async function generateRoutes(): Promise<RouteRecordRaw[]>
  async function reloadRoutes(): Promise<void>
  function resetPermission(): void
  function hasBtnPermission(permission: string): boolean

  return {
    routes,
    menuTree,
    isRoutesGenerated,
    menuVersion,
    generateRoutes,
    reloadRoutes,
    resetPermission,
    hasBtnPermission
  }
})
```

**质量要求:**
- 性能：generateRoutes执行时间 < 300ms
- 内存：路由缓存大小 < 1MB
- 通过ESLint检查

### 🔗 依赖关系

**前置任务:**
- Task-1: 创建基础工具类

**后置任务:**
- Task-4: 创建错误组件
- Task-5: 前端集成测试

**并行任务:**
- Task-3: 重构router配置（可并行）

---

## Task-3: 重构router配置

### 📋 任务概述
简化router/index.js，移除asyncRoutes硬编码，实现动态路由注册逻辑。

### 📥 输入契约

**前置依赖:**
- ✅ Task-1完成（需要componentLoader）

**输入数据:**
- 现有router/index.js代码
- constantRoutes定义（保留）
- permission store API

**环境依赖:**
- Vue Router 4.x
- NProgress进度条库

### 📤 输出契约

**输出文件:**
1. `frontend/src/router/index.js`（修改）

**交付物:**
- 移除asyncRoutes硬编码（48-353行）
- 保留constantRoutes（登录、404等）
- 重构beforeEach守卫实现动态路由注册
- 实现路由生成失败降级逻辑
- 实现路由缓存降级逻辑

**验收标准:**
- [ ] asyncRoutes完全移除
- [ ] constantRoutes保留且正常工作
- [ ] beforeEach守卫能正确生成和注册路由
- [ ] 未登录用户正确跳转登录页
- [ ] 路由生成失败能降级到缓存或登录页
- [ ] NProgress进度条正常显示
- [ ] 页面标题正确设置
- [ ] 代码通过ESLint检查

### 🔧 实现约束

**技术栈:**
- Vue Router 4.x
- NProgress
- LocalStorage API

**路由守卫逻辑:**
```javascript
router.beforeEach(async (to, from, next) => {
  NProgress.start()

  // 1. 白名单放行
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

  // 4. 生成动态路由
  try {
    const accessRoutes = await permissionStore.generateRoutes()
    accessRoutes.forEach(route => router.addRoute(route))
    next({ ...to, replace: true })
  } catch (error) {
    // 降级处理
    const cachedRoutes = localStorage.getItem('cached_routes')
    if (cachedRoutes) {
      // 使用缓存
      const routes = JSON.parse(cachedRoutes)
      routes.forEach(route => router.addRoute(route))
      return next({ ...to, replace: true })
    }
    // 跳转登录
    userStore.logout()
    next({ path: '/login', query: { redirect: to.fullPath } })
  }
})
```

**质量要求:**
- 路由注册性能 < 200ms
- 首屏加载时间 < 2秒
- 通过ESLint检查

### 🔗 依赖关系

**前置任务:**
- Task-1: 创建基础工具类

**后置任务:**
- Task-4: 创建错误组件
- Task-5: 前端集成测试

**并行任务:**
- Task-2: 重构permission store（可并行）

---

## Task-4: 创建错误组件

### 📋 任务概述
创建ComponentLoadError组件，用于组件加载失败时的友好错误提示。

### 📥 输入契约

**前置依赖:**
- ✅ Task-2完成（permission store）
- ✅ Task-3完成（router配置）

**输入数据:**
- Element Plus UI组件库
- 错误日志格式定义

**环境依赖:**
- Vue 3
- Element Plus

### 📤 输出契约

**输出文件:**
1. `frontend/src/views/error/ComponentLoadError.vue`

**交付物:**
- ComponentLoadError组件
- 显示友好的错误信息
- 显示组件路径
- 提供重试按钮
- 记录错误日志

**验收标准:**
- [ ] 组件能正确显示错误信息
- [ ] UI美观，符合Element Plus风格
- [ ] 重试按钮能触发页面刷新
- [ ] 错误信息记录到localStorage
- [ ] 响应式布局，支持移动端
- [ ] 代码通过ESLint检查

### 🔧 实现约束

**技术栈:**
- Vue 3 Composition API
- Element Plus
- CSS Grid/Flexbox

**组件设计:**
```vue
<template>
  <div class="component-load-error">
    <el-result
      icon="error"
      title="页面加载失败"
      sub-title="组件文件不存在或加载失败，请联系管理员"
    >
      <template #extra>
        <el-button type="primary" @click="handleRetry">
          重新加载
        </el-button>
        <el-button @click="handleGoHome">
          返回首页
        </el-button>
      </template>
    </el-result>

    <el-divider />

    <el-descriptions title="错误详情" :column="1" border>
      <el-descriptions-item label="组件路径">
        {{ errorInfo.path }}
      </el-descriptions-item>
      <el-descriptions-item label="错误信息">
        {{ errorInfo.message }}
      </el-descriptions-item>
      <el-descriptions-item label="时间">
        {{ errorInfo.timestamp }}
      </el-descriptions-item>
    </el-descriptions>
  </div>
</template>
```

**质量要求:**
- 组件大小 < 50KB
- 首次渲染时间 < 100ms
- 通过ESLint检查

### 🔗 依赖关系

**前置任务:**
- Task-2: 重构permission store
- Task-3: 重构router配置

**后置任务:**
- Task-5: 前端集成测试

**并行任务:**
- Task-6: 后端WebSocket配置（可并行）

---

## Task-5: 前端集成测试

### 📋 任务概述
测试前端动态路由生成、权限过滤、组件加载等核心功能。

### 📥 输入契约

**前置依赖:**
- ✅ Task-1完成（基础工具类）
- ✅ Task-2完成（permission store）
- ✅ Task-3完成（router配置）
- ✅ Task-4完成（错误组件）

**输入数据:**
- 测试用菜单数据（Mock数据）
- 测试用户权限配置

**环境依赖:**
- Vitest测试框架
- Vue Test Utils
- MSW（Mock Service Worker）

### 📤 输出契约

**输出文件:**
1. `frontend/tests/unit/RouteBuilder.spec.js`
2. `frontend/tests/unit/componentLoader.spec.js`
3. `frontend/tests/unit/permission.spec.js`
4. `frontend/tests/integration/dynamicRoute.spec.js`

**交付物:**
- 单元测试用例（RouteBuilder、componentLoader）
- Store测试用例（permission store）
- 集成测试用例（完整路由生成流程）
- 测试覆盖率报告

**验收标准:**
- [ ] 单元测试覆盖率 > 80%
- [ ] 所有测试用例通过
- [ ] 测试场景覆盖：
  - [x] 路由生成（正常流程）
  - [x] 权限过滤（不同角色）
  - [x] 组件加载失败降级
  - [x] 路由生成失败降级
  - [x] 缓存机制
- [ ] 性能测试通过（generateRoutes < 300ms）

### 🔧 实现约束

**技术栈:**
- Vitest
- Vue Test Utils
- MSW（API Mock）

**测试用例示例:**
```javascript
// RouteBuilder.spec.js
describe('RouteBuilder', () => {
  it('应该正确转换菜单树为路由配置', () => {
    const menuTree = [
      {
        id: 1,
        menuName: '系统管理',
        menuType: 'M',
        path: 'system',
        children: [
          {
            id: 2,
            menuName: '用户管理',
            menuType: 'C',
            path: 'user',
            component: 'system/user/index'
          }
        ]
      }
    ]

    const builder = new RouteBuilder()
    const routes = builder.buildRoutes(menuTree)

    expect(routes).toHaveLength(1)
    expect(routes[0].path).toBe('/system')
    expect(routes[0].children).toHaveLength(1)
    expect(routes[0].children[0].path).toBe('user')
  })

  it('应该过滤按钮类型菜单', () => {
    const menuTree = [
      { id: 1, menuType: 'F', menuName: '新增按钮' }
    ]

    const builder = new RouteBuilder()
    const routes = builder.buildRoutes(menuTree)

    expect(routes).toHaveLength(0)
  })
})
```

**质量要求:**
- 测试覆盖率 > 80%
- 所有测试执行时间 < 10秒
- 测试代码通过ESLint检查

### 🔗 依赖关系

**前置任务:**
- Task-1, Task-2, Task-3, Task-4

**后置任务:**
- Task-10: 全面测试和文档

**并行任务:**
- Task-7: MenuService集成推送（可并行）

---

## Task-6: 后端WebSocket配置

### 📋 任务概述
实现Spring WebSocket配置，包括端点注册、Token认证拦截器、消息处理器。

### 📥 输入契约

**前置依赖:**
- ✅ 无前置依赖（独立任务）

**输入数据:**
- Spring Security配置
- JwtUtil工具类
- 现有项目依赖（pom.xml）

**环境依赖:**
- Spring Boot 2.x
- Spring WebSocket
- Spring Security

### 📤 输出契约

**输出文件:**
1. `backend/src/main/java/com/mallmanagesystem/config/WebSocketConfig.java`
2. `backend/src/main/java/com/mallmanagesystem/websocket/MenuWebSocketHandler.java`
3. `backend/src/main/java/com/mallmanagesystem/websocket/WebSocketAuthInterceptor.java`

**交付物:**
- WebSocketConfig配置类
- MenuWebSocketHandler消息处理器
- WebSocketAuthInterceptor认证拦截器
- WebSocket端点：ws://host:port/ws/menu

**验收标准:**
- [ ] WebSocket端点正确注册
- [ ] Token认证拦截器正常工作
- [ ] 会话管理（存储和移除）正常
- [ ] 心跳消息处理正常（PING/PONG）
- [ ] 广播消息功能正常
- [ ] 支持CORS配置
- [ ] 代码通过Checkstyle检查
- [ ] 包含完整的JavaDoc注释

### 🔧 实现约束

**技术栈:**
- Spring WebSocket
- Spring Security
- ConcurrentHashMap（会话管理）

**接口规范:**
```java
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    void registerWebSocketHandlers(WebSocketHandlerRegistry registry)
}

@Component
public class MenuWebSocketHandler extends TextWebSocketHandler {
    void afterConnectionEstablished(WebSocketSession session)
    void afterConnectionClosed(WebSocketSession session, CloseStatus status)
    void handleTextMessage(WebSocketSession session, TextMessage message)
    void broadcastMenuUpdate(Long menuId, String operationType)
}

@Component
public class WebSocketAuthInterceptor implements HandshakeInterceptor {
    boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, ...)
    void afterHandshake(...)
}
```

**质量要求:**
- 性能：支持1000+并发连接
- 消息处理延迟 < 100ms
- 通过Checkstyle检查
- 单元测试覆盖率 > 70%

### 🔗 依赖关系

**后置任务:**
- Task-7: MenuService集成推送

**并行任务:**
- Task-1, Task-2, Task-3, Task-4（可并行）

---

## Task-7: MenuService集成推送

### 📋 任务概述
在MenuService的CRUD方法中集成WebSocket推送逻辑。

### 📥 输入契约

**前置依赖:**
- ✅ Task-6完成（WebSocket配置和处理器）

**输入数据:**
- 现有MenuServiceImpl代码
- MenuWebSocketHandler API

**环境依赖:**
- Spring Boot
- MyBatis Plus

### 📤 输出契约

**输出文件:**
1. `backend/src/main/java/com/mallmanagesystem/service/impl/MenuServiceImpl.java`（修改）

**交付物:**
- createMenu方法增加推送逻辑
- updateMenu方法增加推送逻辑
- deleteMenu方法增加推送逻辑
- deleteMenus方法增加推送逻辑（批量）

**验收标准:**
- [ ] 菜单创建成功后推送CREATE消息
- [ ] 菜单更新成功后推送UPDATE消息
- [ ] 菜单删除成功后推送DELETE消息
- [ ] 批量删除推送多条DELETE消息
- [ ] 操作失败不推送消息
- [ ] 事务回滚时不推送消息
- [ ] 代码通过Checkstyle检查
- [ ] 单元测试覆盖率 > 80%

### 🔧 实现约束

**技术栈:**
- Spring @Transactional
- @Autowired依赖注入

**实现示例:**
```java
@Service
@Slf4j
public class MenuServiceImpl extends ServiceImpl<MenuMapper, SysMenu> implements IMenuService {

    @Autowired
    private MenuWebSocketHandler menuWebSocketHandler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean createMenu(SysMenu menu) {
        boolean result = save(menu);
        if (result) {
            log.info("菜单创建成功: id={}, name={}", menu.getId(), menu.getMenuName());
            // 触发WebSocket推送（只在成功时）
            menuWebSocketHandler.broadcastMenuUpdate(menu.getId(), "CREATE");
        }
        return result;
    }

    // ... 其他方法类似
}
```

**质量要求:**
- 推送逻辑不影响原有事务
- 推送失败不影响业务操作
- 异步推送（可选优化）
- 通过Checkstyle检查

### 🔗 依赖关系

**前置任务:**
- Task-6: 后端WebSocket配置

**后置任务:**
- Task-8: 前端WebSocket客户端

**并行任务:**
- Task-5: 前端集成测试（可并行）

---

## Task-8: 前端WebSocket客户端

### 📋 任务概述
实现前端WebSocket管理器，连接后端WebSocket端点，处理菜单更新消息。

### 📥 输入契约

**前置依赖:**
- ✅ Task-7完成（后端推送逻辑）

**输入数据:**
- WebSocket端点URL
- Token获取方式（userStore）
- permission store API

**环境依赖:**
- WebSocket API（浏览器原生）
- Element Plus通知组件

### 📤 输出契约

**输出文件:**
1. `frontend/src/utils/websocket.js`
2. `frontend/src/App.vue`（修改）

**交付物:**
- MenuWebSocket类
- connect/disconnect方法
- handleMessage方法
- 心跳检测机制
- 自动重连机制
- App.vue集成WebSocket连接管理

**验收标准:**
- [ ] WebSocket能成功连接后端
- [ ] Token正确传递到后端
- [ ] 接收到菜单更新消息
- [ ] 触发permissionStore.reloadRoutes()
- [ ] 显示友好的通知提示
- [ ] 心跳检测正常（30秒）
- [ ] 断连后5秒自动重连
- [ ] 组件卸载时正确断开连接
- [ ] 代码通过ESLint检查

### 🔧 实现约束

**技术栈:**
- WebSocket API
- Vue 3 lifecycle hooks
- Element Plus ElNotification

**实现示例:**
```javascript
// utils/websocket.js
export class MenuWebSocket {
  constructor() {
    this.ws = null
    this.reconnectTimer = null
    this.heartbeatTimer = null
  }

  connect() {
    const token = useUserStore().token
    const wsUrl = `ws://localhost:8092/ws/menu?token=${token}`

    this.ws = new WebSocket(wsUrl)

    this.ws.onopen = () => {
      console.log('菜单WebSocket连接成功')
      this.startHeartbeat()
    }

    this.ws.onmessage = (event) => {
      const data = JSON.parse(event.data)
      this.handleMessage(data)
    }

    this.ws.onclose = () => {
      console.log('WebSocket连接关闭')
      this.stopHeartbeat()
      this.reconnectTimer = setTimeout(() => this.connect(), 5000)
    }
  }

  handleMessage(data) {
    if (data.type === 'MENU_UPDATE') {
      ElNotification({
        title: '菜单更新',
        message: '系统菜单已更新，正在重新加载...',
        type: 'info'
      })

      setTimeout(async () => {
        await usePermissionStore().reloadRoutes()
        ElNotification({
          title: '更新完成',
          message: '菜单已更新',
          type: 'success'
        })
      }, 1000)
    }
  }

  startHeartbeat() {
    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(JSON.stringify({ type: 'PING' }))
      }
    }, 30000)
  }

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
    }
  }

  disconnect() {
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
    }
    if (this.ws) {
      this.ws.close()
    }
  }
}

export const menuWebSocket = new MenuWebSocket()
```

```vue
<!-- App.vue -->
<script setup>
import { onMounted, onUnmounted } from 'vue'
import { menuWebSocket } from '@/utils/websocket'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

onMounted(() => {
  if (userStore.token) {
    menuWebSocket.connect()
  }
})

onUnmounted(() => {
  menuWebSocket.disconnect()
})
</script>
```

**质量要求:**
- 连接建立时间 < 1秒
- 心跳检测稳定（30秒±2秒）
- 重连延迟准确（5秒±0.5秒）
- 通过ESLint检查

### 🔗 依赖关系

**前置任务:**
- Task-7: MenuService集成推送

**后置任务:**
- Task-9: 实时更新集成测试

**并行任务:**
- 无

---

## Task-9: 实时更新集成测试

### 📋 任务概述
测试WebSocket实时推送功能，包括连接、推送、重载路由等完整流程。

### 📥 输入契约

**前置依赖:**
- ✅ Task-8完成（前端WebSocket客户端）

**输入数据:**
- 测试用菜单数据
- WebSocket测试工具

**环境依赖:**
- Spring Boot Test
- WebSocket Client
- Vue Test Utils

### 📤 输出契约

**输出文件:**
1. `backend/src/test/java/com/mallmanagesystem/websocket/MenuWebSocketHandlerTest.java`
2. `frontend/tests/integration/websocket.spec.js`

**交付物:**
- 后端WebSocket单元测试
- 前端WebSocket集成测试
- 端到端测试（菜单CRUD → 推送 → 路由更新）

**验收标准:**
- [ ] 测试场景覆盖：
  - [x] WebSocket连接建立
  - [x] Token认证（有效/无效）
  - [x] 心跳消息处理
  - [x] 菜单更新推送（CREATE/UPDATE/DELETE）
  - [x] 前端接收消息并刷新路由
  - [x] 断连后自动重连
- [ ] 所有测试用例通过
- [ ] 测试覆盖率 > 70%

### 🔧 实现约束

**技术栈:**
- JUnit 5（后端）
- Vitest（前端）
- Spring WebSocket Test

**测试用例示例:**
```java
@SpringBootTest
@AutoConfigureWebSocket
class MenuWebSocketHandlerTest {

    @Test
    void shouldBroadcastMenuUpdateWhenMenuCreated() {
        // Arrange
        TestWebSocketClient client = new TestWebSocketClient(wsUrl + "?token=" + validToken);
        client.connect();

        // Act
        menuService.createMenu(newMenu);

        // Assert
        String message = client.waitForMessage(2000);
        assertNotNull(message);
        JSONObject data = JSON.parseObject(message);
        assertEquals("MENU_UPDATE", data.getString("type"));
        assertEquals("CREATE", data.getString("operation"));
    }
}
```

**质量要求:**
- 测试覆盖率 > 70%
- 所有测试执行时间 < 30秒
- 无测试失败

### 🔗 依赖关系

**前置任务:**
- Task-8: 前端WebSocket客户端

**后置任务:**
- Task-10: 全面测试和文档

**并行任务:**
- 无

---

## Task-10: 全面测试和文档

### 📋 任务概述
执行全面的功能测试、性能测试、兼容性测试，编写用户文档和开发文档。

### 📥 输入契约

**前置依赖:**
- ✅ Task-5完成（前端集成测试）
- ✅ Task-9完成（实时更新集成测试）

**输入数据:**
- 所有已完成的功能模块
- 测试场景清单
- 性能指标要求

**环境依赖:**
- 完整的开发环境
- 生产模拟环境
- 性能测试工具

### 📤 输出契约

**输出文件:**
1. `docs/完全动态菜单和路由系统/ACCEPTANCE_完全动态菜单和路由系统.md`
2. `docs/完全动态菜单和路由系统/FINAL_完全动态菜单和路由系统.md`
3. `docs/完全动态菜单和路由系统/TODO_完全动态菜单和路由系统.md`
4. `docs/完全动态菜单和路由系统/USER_GUIDE.md`（用户指南）
5. `docs/完全动态菜单和路由系统/DEVELOPER_GUIDE.md`（开发指南）

**交付物:**
- 功能测试报告
- 性能测试报告
- 兼容性测试报告
- 用户使用指南
- 开发者指南
- TODO清单（待办事项）
- 最终交付报告

**验收标准:**
- [ ] 功能测试场景：
  - [x] 动态路由生成
  - [x] 权限过滤
  - [x] 组件懒加载
  - [x] 实时更新
  - [x] 错误降级
- [ ] 性能测试指标：
  - [x] 首屏加载时间 < 2秒
  - [x] 路由切换 < 300ms
  - [x] 懒加载组件 < 500ms
  - [x] WebSocket连接 < 1秒
- [ ] 兼容性测试：
  - [x] Chrome/Edge/Firefox/Safari
  - [x] Windows/macOS/Linux
- [ ] 文档完整性：
  - [x] 用户指南清晰易懂
  - [x] 开发指南包含完整示例
  - [x] TODO清单明确具体

### 🔧 实现约束

**测试方法:**
- 手动测试 + 自动化测试
- Lighthouse性能测试
- BrowserStack兼容性测试

**文档规范:**
- Markdown格式
- 包含代码示例
- 包含截图和流程图
- 清晰的目录结构

**质量要求:**
- 所有验收标准通过
- 所有性能指标达标
- 文档无拼写和语法错误

### 🔗 依赖关系

**前置任务:**
- Task-5: 前端集成测试
- Task-9: 实时更新集成测试

**后置任务:**
- 无（最终任务）

---

## 任务执行计划

### 第1天（基础建设）
- ✅ Task-1: 创建基础工具类（4小时）
- ✅ Task-6: 后端WebSocket配置（4小时）

### 第2天（核心功能）
- ✅ Task-2: 重构permission store（3小时）
- ✅ Task-3: 重构router配置（3小时）
- ✅ Task-4: 创建错误组件（2小时）

### 第3天（集成和测试）
- ✅ Task-5: 前端集成测试（4小时）
- ✅ Task-7: MenuService集成推送（2小时）
- ✅ Task-8: 前端WebSocket客户端（2小时）

### 第4天（实时更新）
- ✅ Task-9: 实时更新集成测试（4小时）
- ✅ 调试和优化（4小时）

### 第5天（测试和文档）
- ✅ Task-10: 全面测试和文档（8小时）

**总计：5个工作日（40小时）**

---

## 风险和注意事项

### 关键风险点

1. **Vite动态import问题**
   - 风险：@vite-ignore可能导致类型推断失效
   - 缓解：使用try-catch包裹，完善错误处理

2. **路由缓存版本不一致**
   - 风险：用户使用旧缓存导致功能异常
   - 缓解：添加版本号校验，缓存失效时自动刷新

3. **WebSocket连接稳定性**
   - 风险：网络波动导致频繁断连
   - 缓解：心跳检测 + 自动重连

4. **性能问题**
   - 风险：大量路由导致内存占用过高
   - 缓解：懒加载 + 路由按需注册

### 注意事项

- ✅ 保持向后兼容，不影响现有功能
- ✅ 充分测试各种边界情况
- ✅ 完善错误日志，便于问题排查
- ✅ 文档及时更新，保持与代码同步

---

**文档版本:** v1.0
**创建时间:** 2026-02-02
**状态:** ✅ 任务拆分完成，等待审批执行
