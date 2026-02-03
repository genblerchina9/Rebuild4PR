# DESIGN - 完全动态菜单和路由系统

## 1. 整体架构设计

### 1.1 系统架构图

```mermaid
graph TB
    subgraph "前端应用"
        A[用户访问] --> B[路由守卫 beforeEach]
        B --> C{已生成路由?}
        C -->|否| D[permissionStore.generateRoutes]
        C -->|是| E[直接放行]

        D --> F[调用 GET /menu/user/:userId]
        F --> G[RouteBuilder.buildRoutes]
        G --> H[componentLoader 加载组件]
        H --> I[router.addRoute 动态注册]
        I --> E

        subgraph "状态管理 - Pinia"
            J[permissionStore]
            K[userStore]
            J --> D
            K --> F
        end

        subgraph "WebSocket实时更新"
            L[MenuWebSocket]
            M[监听消息]
            N[reloadRoutes]
            L --> M
            M --> N
            N --> D
        end

        subgraph "错误处理"
            O[ComponentLoadError]
            P[404组件]
            Q[localStorage缓存]
            H -.加载失败.-> O
            D -.生成失败.-> Q
            Q -.缓存失效.-> P
        end
    end

    subgraph "后端服务"
        R[MenuController]
        S[MenuService]
        T[sys_menu表]
        U[WebSocketHandler]

        F --> R
        R --> S
        S --> T

        S -.菜单CRUD.-> U
        U -.推送消息.-> L
    end

    style D fill:#e1f5fe
    style G fill:#e1f5fe
    style H fill:#e1f5fe
    style L fill:#fff3e0
    style U fill:#fff3e0
```

### 1.2 分层架构

```mermaid
graph TD
    subgraph "表现层 Presentation Layer"
        A1[Vue组件]
        A2[路由视图]
        A3[侧边栏菜单]
    end

    subgraph "路由层 Router Layer"
        B1[router/index.js]
        B2[RouteBuilder]
        B3[componentLoader]
        B4[路由守卫]
    end

    subgraph "状态管理层 State Layer"
        C1[permissionStore]
        C2[userStore]
        C3[menuWebSocket]
    end

    subgraph "API层 API Layer"
        D1[menu API]
        D2[user API]
    end

    subgraph "服务层 Service Layer"
        E1[MenuService]
        E2[WebSocketHandler]
    end

    subgraph "数据层 Data Layer"
        F1[sys_menu表]
        F2[sys_user表]
        F3[sys_role表]
    end

    A1 --> B1
    A2 --> B1
    A3 --> C1

    B1 --> B4
    B4 --> C1
    B2 --> B3
    B4 --> B2

    C1 --> D1
    C2 --> D2
    C3 --> C1

    D1 --> E1
    D2 --> E1

    E1 --> F1
    E1 --> F2
    E1 --> F3
    E2 --> C3
    E1 -.推送.-> E2
```

## 2. 核心组件设计

### 2.1 前端核心组件

#### 2.1.1 RouteBuilder（路由构建器）

**职责：**
- 将后端菜单树转换为Vue Router路由配置
- 处理菜单类型（目录M、菜单C、按钮F）
- 生成路由name和meta信息

**接口定义：**
```typescript
class RouteBuilder {
  /**
   * 构建路由配置
   * @param menuTree 后端菜单树
   * @returns Vue Router路由配置数组
   */
  buildRoutes(menuTree: SysMenu[]): RouteRecordRaw[]

  /**
   * 转换单个菜单项
   * @param menu 菜单项
   * @returns 路由配置
   */
  private transformMenuItem(menu: SysMenu): RouteRecordRaw | null

  /**
   * 生成路由名称
   * @param menu 菜单项
   * @returns 唯一路由名称
   */
  private generateRouteName(menu: SysMenu): string
}
```

**核心逻辑：**
```javascript
transformMenuItem(menu) {
  // 目录类型（M）
  if (menu.menuType === 'M') {
    return {
      path: `/${menu.path}`,
      name: this.generateRouteName(menu),
      component: componentLoader('Layout'),
      meta: {
        title: menu.menuName,
        icon: menu.icon,
        hidden: menu.visible === 1,
        perms: menu.perms ? menu.perms.split(',') : []
      },
      children: menu.children ? this.buildRoutes(menu.children) : []
    }
  }

  // 菜单类型（C）
  if (menu.menuType === 'C') {
    return {
      path: menu.path,
      name: this.generateRouteName(menu),
      component: componentLoader(menu.component),
      meta: {
        title: menu.menuName,
        icon: menu.icon,
        hidden: menu.visible === 1,
        perms: menu.perms ? menu.perms.split(',') : [],
        keepAlive: true
      }
    }
  }

  // 按钮类型（F）- 过滤不处理
  return null
}
```

#### 2.1.2 componentLoader（组件加载器）

**职责：**
- 实现约定式路由规则
- 动态加载组件（懒加载）
- 组件加载失败降级处理

**接口定义：**
```typescript
/**
 * 组件加载器
 * @param componentPath 组件路径
 * @returns Vue组件或组件工厂函数
 */
function componentLoader(componentPath: string): Component | (() => Promise<Component>)
```

**实现逻辑：**
```javascript
export const componentLoader = (componentPath) => {
  // 特殊组件：Layout
  if (componentPath === 'Layout') {
    return () => import('@/layouts/index.vue')
  }

  // 特殊组件：Empty（占位组件）
  if (!componentPath || componentPath === 'Empty') {
    return { template: '<router-view />' }
  }

  // 约定式路由：拼接完整路径
  const fullPath = `/views/${componentPath}.vue`

  // 懒加载 + 错误降级
  return () => import(/* @vite-ignore */ `@${fullPath}`)
    .catch(err => {
      console.error(`组件加载失败: ${fullPath}`, err)
      // 记录错误日志
      logError({
        type: 'COMPONENT_LOAD_ERROR',
        path: fullPath,
        error: err.message,
        timestamp: Date.now()
      })
      // 降级到错误组件
      return import('@/views/error/ComponentLoadError.vue')
    })
}
```

#### 2.1.3 Permission Store（权限状态管理）

**职责：**
- 管理路由和菜单状态
- 生成动态路由
- 重载路由（菜单更新时）
- 权限检查

**状态定义：**
```typescript
interface PermissionState {
  routes: RouteRecordRaw[]        // 当前路由列表
  menuTree: SysMenu[]             // 菜单树
  isRoutesGenerated: boolean      // 路由是否已生成
  menuVersion: number             // 菜单版本号
}
```

**方法定义：**
```typescript
interface PermissionStore {
  /**
   * 生成用户路由
   */
  generateRoutes(): Promise<RouteRecordRaw[]>

  /**
   * 重新加载路由（菜单更新后）
   */
  reloadRoutes(): Promise<void>

  /**
   * 重置权限
   */
  resetPermission(): void

  /**
   * 检查按钮权限
   */
  hasBtnPermission(permission: string): boolean
}
```

**核心方法实现：**
```javascript
// 生成路由
async generateRoutes() {
  try {
    // 1. 从后端获取用户菜单树
    const { data } = await getUserMenuTree(userStore.userId)

    // 2. 保存菜单树
    this.menuTree = data

    // 3. 转换为路由配置
    const routeBuilder = new RouteBuilder()
    const dynamicRoutes = routeBuilder.buildRoutes(data)

    // 4. 保存路由列表
    this.routes = dynamicRoutes
    this.isRoutesGenerated = true

    // 5. 缓存到localStorage
    localStorage.setItem('cached_routes', JSON.stringify(dynamicRoutes))
    localStorage.setItem('menu_version', String(++this.menuVersion))

    return dynamicRoutes
  } catch (error) {
    console.error('生成路由失败:', error)
    throw error
  }
}

// 重载路由
async reloadRoutes() {
  const router = useRouter()

  // 1. 移除旧路由
  this.routes.forEach(route => {
    if (router.hasRoute(route.name)) {
      router.removeRoute(route.name)
    }
  })

  // 2. 重置状态
  this.isRoutesGenerated = false
  this.routes = []

  // 3. 重新生成路由
  const newRoutes = await this.generateRoutes()

  // 4. 添加新路由
  newRoutes.forEach(route => {
    router.addRoute(route)
  })

  // 5. 检查当前页面是否仍存在
  const currentRoute = router.currentRoute.value
  if (!router.hasRoute(currentRoute.name)) {
    router.push('/404')
  }
}
```

#### 2.1.4 MenuWebSocket（WebSocket管理器）

**职责：**
- 建立和管理WebSocket连接
- 处理菜单更新消息
- 心跳检测和自动重连

**类定义：**
```typescript
class MenuWebSocket {
  private ws: WebSocket | null
  private reconnectTimer: NodeJS.Timeout | null
  private heartbeatTimer: NodeJS.Timeout | null

  /**
   * 建立WebSocket连接
   */
  connect(): void

  /**
   * 处理消息
   */
  private handleMessage(data: any): void

  /**
   * 心跳检测
   */
  private startHeartbeat(): void
  private stopHeartbeat(): void

  /**
   * 断开连接
   */
  disconnect(): void
}
```

**实现逻辑：**
```javascript
class MenuWebSocket {
  connect() {
    const token = useUserStore().token
    const wsUrl = `${WS_BASE_URL}/ws/menu?token=${token}`

    this.ws = new WebSocket(wsUrl)

    this.ws.onopen = () => {
      console.log('菜单WebSocket连接成功')
      this.startHeartbeat()
    }

    this.ws.onmessage = (event) => {
      const data = JSON.parse(event.data)
      this.handleMessage(data)
    }

    this.ws.onerror = (error) => {
      console.error('WebSocket错误:', error)
    }

    this.ws.onclose = () => {
      console.log('WebSocket连接关闭')
      this.stopHeartbeat()
      // 5秒后重连
      this.reconnectTimer = setTimeout(() => this.connect(), 5000)
    }
  }

  handleMessage(data) {
    if (data.type === 'MENU_UPDATE') {
      ElNotification({
        title: '菜单更新',
        message: '系统菜单已更新，正在重新加载...',
        type: 'info',
        duration: 2000
      })

      // 延迟1秒后重新加载路由
      setTimeout(async () => {
        const permissionStore = usePermissionStore()
        await permissionStore.reloadRoutes()

        ElNotification({
          title: '更新完成',
          message: '菜单已更新',
          type: 'success'
        })
      }, 1000)
    }

    if (data.type === 'PONG') {
      // 心跳响应
      console.debug('收到心跳响应')
    }
  }

  startHeartbeat() {
    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(JSON.stringify({ type: 'PING' }))
      }
    }, 30000) // 30秒心跳
  }

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  disconnect() {
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
    }
    if (this.ws) {
      this.ws.close()
      this.ws = null
    }
  }
}
```

### 2.2 后端核心组件

#### 2.2.1 WebSocketConfig（WebSocket配置）

**职责：**
- 配置WebSocket端点
- 配置消息处理器
- 配置拦截器（Token验证）

**实现：**
```java
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private MenuWebSocketHandler menuWebSocketHandler;

    @Autowired
    private WebSocketAuthInterceptor authInterceptor;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(menuWebSocketHandler, "/ws/menu")
                .addInterceptors(authInterceptor)
                .setAllowedOrigins("*"); // 生产环境需配置具体域名
    }
}
```

#### 2.2.2 WebSocketAuthInterceptor（认证拦截器）

**职责：**
- 从Query参数提取Token
- 验证Token有效性
- 将用户信息存入Session

**实现：**
```java
@Component
@Slf4j
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request,
                                  ServerHttpResponse response,
                                  WebSocketHandler wsHandler,
                                  Map<String, Object> attributes) {
        try {
            // 从query参数提取token
            String query = request.getURI().getQuery();
            String token = extractToken(query);

            if (token == null) {
                log.warn("WebSocket握手失败: 缺少token");
                return false;
            }

            // 验证token
            if (!jwtUtil.validateToken(token)) {
                log.warn("WebSocket握手失败: token无效");
                return false;
            }

            // 提取用户信息
            Long userId = jwtUtil.getUserIdFromToken(token);
            String username = jwtUtil.getUsernameFromToken(token);

            // 存入session
            attributes.put("userId", userId);
            attributes.put("username", username);

            log.info("WebSocket握手成功: userId={}, username={}", userId, username);
            return true;

        } catch (Exception e) {
            log.error("WebSocket握手异常", e);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request,
                              ServerHttpResponse response,
                              WebSocketHandler wsHandler,
                              Exception exception) {
        // 握手后处理
    }

    private String extractToken(String query) {
        if (query == null || !query.contains("token=")) {
            return null;
        }
        String[] params = query.split("&");
        for (String param : params) {
            if (param.startsWith("token=")) {
                return param.substring(6);
            }
        }
        return null;
    }
}
```

#### 2.2.3 MenuWebSocketHandler（消息处理器）

**职责：**
- 管理WebSocket会话
- 处理客户端消息（心跳）
- 广播菜单更新通知

**实现：**
```java
@Component
@Slf4j
public class MenuWebSocketHandler extends TextWebSocketHandler {

    // 存储所有WebSocket会话
    private static final ConcurrentHashMap<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String userId = getUserIdFromSession(session);
        sessions.put(userId, session);
        log.info("WebSocket连接建立: userId={}", userId);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String userId = getUserIdFromSession(session);
        sessions.remove(userId);
        log.info("WebSocket连接关闭: userId={}, status={}", userId, status);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            String payload = message.getPayload();
            JSONObject data = JSON.parseObject(payload);

            // 处理心跳
            if ("PING".equals(data.getString("type"))) {
                session.sendMessage(new TextMessage(JSON.toJSONString(Map.of("type", "PONG"))));
            }

        } catch (Exception e) {
            log.error("处理WebSocket消息失败", e);
        }
    }

    /**
     * 广播菜单更新通知
     */
    public void broadcastMenuUpdate(Long menuId, String operationType) {
        String message = JSON.toJSONString(Map.of(
            "type", "MENU_UPDATE",
            "menuId", menuId,
            "operation", operationType,
            "timestamp", System.currentTimeMillis()
        ));

        sessions.values().forEach(session -> {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(message));
                }
            } catch (Exception e) {
                log.error("发送WebSocket消息失败", e);
            }
        });

        log.info("菜单更新广播完成: menuId={}, operation={}, 在线用户数={}",
                 menuId, operationType, sessions.size());
    }

    private String getUserIdFromSession(WebSocketSession session) {
        return session.getAttributes().get("userId").toString();
    }
}
```

#### 2.2.4 MenuService增强

**修改点：**
- 在菜单CRUD操作后触发WebSocket推送

**实现：**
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
            // 触发WebSocket推送
            menuWebSocketHandler.broadcastMenuUpdate(menu.getId(), "CREATE");
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMenu(SysMenu menu) {
        boolean result = updateById(menu);
        if (result) {
            log.info("菜单更新成功: id={}, name={}", menu.getId(), menu.getMenuName());
            // 触发WebSocket推送
            menuWebSocketHandler.broadcastMenuUpdate(menu.getId(), "UPDATE");
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMenu(Long menuId) {
        boolean result = removeById(menuId);
        if (result) {
            log.info("菜单删除成功: id={}", menuId);
            // 触发WebSocket推送
            menuWebSocketHandler.broadcastMenuUpdate(menuId, "DELETE");
        }
        return result;
    }

    // ... 其他方法保持不变
}
```

## 3. 数据流向设计

### 3.1 路由生成流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant RG as 路由守卫
    participant PS as permissionStore
    participant API as MenuController
    participant DB as sys_menu表
    participant RB as RouteBuilder
    participant CL as componentLoader
    participant R as Vue Router

    U->>RG: 访问页面
    RG->>PS: 检查isRoutesGenerated
    alt 未生成
        PS->>API: GET /menu/user/:userId
        API->>DB: 查询用户菜单
        DB-->>API: 返回菜单树
        API-->>PS: 返回菜单树JSON
        PS->>RB: buildRoutes(menuTree)
        RB->>RB: 遍历菜单树
        RB->>CL: componentLoader(component)
        CL-->>RB: 返回组件工厂函数
        RB-->>PS: 返回路由配置数组
        PS->>R: router.addRoute(route)
        PS->>PS: 缓存到localStorage
        PS-->>RG: 返回成功
        RG->>U: 重新导航到目标页面
    else 已生成
        RG->>U: 直接放行
    end
```

### 3.2 WebSocket实时更新流程

```mermaid
sequenceDiagram
    participant A as 管理员
    participant MC as MenuController
    participant MS as MenuService
    participant WH as WebSocketHandler
    participant WS as WebSocket
    participant CL as 客户端
    participant PS as permissionStore
    participant R as Vue Router

    A->>MC: POST /menu (创建菜单)
    MC->>MS: createMenu(menu)
    MS->>MS: 保存到数据库
    MS->>WH: broadcastMenuUpdate(id, "CREATE")
    WH->>WS: 广播消息
    WS->>CL: 推送消息
    CL->>CL: 显示通知
    CL->>PS: reloadRoutes()
    PS->>R: removeRoute(旧路由)
    PS->>PS: 重新generateRoutes()
    PS->>R: addRoute(新路由)
    CL->>CL: 显示更新完成
```

### 3.3 组件加载流程

```mermaid
sequenceDiagram
    participant R as Vue Router
    participant CL as componentLoader
    participant V as Vite
    participant C as Vue组件
    participant E as 错误组件

    R->>CL: 请求加载组件(path)
    alt 特殊组件
        CL-->>R: 返回Layout/Empty组件
    else 普通组件
        CL->>V: import('@/views/${path}.vue')
        alt 组件存在
            V->>C: 加载组件
            C-->>CL: 返回组件
            CL-->>R: 返回组件
        else 组件不存在
            V->>CL: 抛出错误
            CL->>E: 加载错误组件
            E-->>CL: 返回错误组件
            CL-->>R: 返回错误组件（降级）
        end
    end
```

## 4. 接口契约定义

### 4.1 前端接口

#### 4.1.1 RouteBuilder接口

```typescript
interface RouteBuilder {
  /**
   * 构建路由配置
   * @param menuTree 菜单树数组
   * @returns 路由配置数组
   */
  buildRoutes(menuTree: SysMenu[]): RouteRecordRaw[]
}

interface SysMenu {
  id: number
  menuName: string
  parentId: number
  orderNum: number
  path: string
  component: string
  menuType: 'M' | 'C' | 'F'
  visible: 0 | 1
  perms: string
  icon: string
  children?: SysMenu[]
}

interface RouteRecordRaw {
  path: string
  name: string
  component: Component | (() => Promise<Component>)
  meta: RouteMeta
  children?: RouteRecordRaw[]
  redirect?: string
}

interface RouteMeta {
  title: string
  icon: string
  hidden: boolean
  perms: string[]
  keepAlive?: boolean
}
```

#### 4.1.2 componentLoader接口

```typescript
/**
 * 组件加载器
 * @param componentPath 组件相对路径（如: system/user/index）
 * @returns Vue组件或组件加载函数
 */
function componentLoader(
  componentPath: string
): Component | (() => Promise<Component>)
```

#### 4.1.3 Permission Store接口

```typescript
interface PermissionStore {
  // 状态
  routes: Ref<RouteRecordRaw[]>
  menuTree: Ref<SysMenu[]>
  isRoutesGenerated: Ref<boolean>
  menuVersion: Ref<number>

  // 方法
  generateRoutes(): Promise<RouteRecordRaw[]>
  reloadRoutes(): Promise<void>
  resetPermission(): void
  hasBtnPermission(permission: string): boolean
}
```

#### 4.1.4 MenuWebSocket接口

```typescript
interface MenuWebSocket {
  /**
   * 建立连接
   */
  connect(): void

  /**
   * 断开连接
   */
  disconnect(): void

  /**
   * 连接状态
   */
  readonly isConnected: boolean
}

interface MenuUpdateMessage {
  type: 'MENU_UPDATE'
  menuId: number
  operation: 'CREATE' | 'UPDATE' | 'DELETE'
  timestamp: number
}
```

### 4.2 后端接口

#### 4.2.1 MenuController接口

```java
/**
 * 获取用户菜单树（已有接口，无需修改）
 */
@GetMapping("/user/{userId}")
Result<List<SysMenu>> getUserMenuTree(@PathVariable Long userId)
```

#### 4.2.2 WebSocket端点

```java
/**
 * WebSocket端点
 * URL: ws://host:port/ws/menu?token={jwt_token}
 *
 * 消息格式:
 * 客户端 -> 服务端: { "type": "PING" }
 * 服务端 -> 客户端: { "type": "PONG" }
 *
 * 服务端 -> 客户端: {
 *   "type": "MENU_UPDATE",
 *   "menuId": 123,
 *   "operation": "CREATE|UPDATE|DELETE",
 *   "timestamp": 1234567890
 * }
 */
```

## 5. 异常处理策略

### 5.1 前端异常处理

```mermaid
graph TD
    A[异常发生] --> B{异常类型}

    B -->|组件加载失败| C[显示ComponentLoadError]
    B -->|路由生成失败| D{有缓存?}
    B -->|WebSocket断连| E[5秒后自动重连]
    B -->|API请求失败| F[显示错误提示]

    D -->|有| G[使用localStorage缓存]
    D -->|无| H[跳转登录页]

    C --> I[记录错误日志]
    F --> I
    G --> I
    H --> I

    I --> J[继续运行其他功能]
```

### 5.2 错误降级机制

| 错误场景 | 降级方案 | 用户体验 |
|---------|---------|---------|
| 组件加载失败 | 显示ComponentLoadError组件 | 显示友好错误提示 |
| 路由生成失败（有缓存） | 使用localStorage缓存 | 正常使用（显示警告） |
| 路由生成失败（无缓存） | 跳转登录页 | 需要重新登录 |
| WebSocket连接失败 | 5秒后自动重连 | 不影响现有功能 |
| WebSocket断连 | 自动重连 | 可能丢失部分更新通知 |
| 菜单更新推送失败 | 静默失败，下次刷新时更新 | 延迟看到最新菜单 |

### 5.3 日志记录策略

```javascript
// 错误日志结构
interface ErrorLog {
  type: 'COMPONENT_LOAD_ERROR' | 'ROUTE_GENERATE_ERROR' | 'WEBSOCKET_ERROR'
  path?: string
  error: string
  stack?: string
  timestamp: number
  userId?: number
  username?: string
}

// 日志记录函数
function logError(log: ErrorLog) {
  // 1. 记录到控制台
  console.error('[Error]', log)

  // 2. 发送到后端（可选）
  if (import.meta.env.PROD) {
    sendErrorLog(log)
  }

  // 3. 存储到localStorage（最近10条）
  const logs = JSON.parse(localStorage.getItem('error_logs') || '[]')
  logs.unshift(log)
  localStorage.setItem('error_logs', JSON.stringify(logs.slice(0, 10)))
}
```

## 6. 性能优化设计

### 6.1 懒加载优化

```javascript
// 路由懒加载（Vite动态import）
component: () => import(`@/views/${path}.vue`)

// 组件预加载（可选优化）
router.afterEach((to, from) => {
  // 预加载即将访问的路由组件
  const nextRoute = getNextPossibleRoute(to)
  if (nextRoute) {
    import(`@/views/${nextRoute.component}.vue`)
  }
})
```

### 6.2 缓存策略

```javascript
// 路由配置缓存（localStorage）
localStorage.setItem('cached_routes', JSON.stringify(routes))
localStorage.setItem('menu_version', String(version))

// 缓存失效策略
const cachedVersion = localStorage.getItem('menu_version')
const serverVersion = await getMenuVersion()
if (cachedVersion !== serverVersion) {
  // 缓存失效，重新加载
  await generateRoutes()
}
```

### 6.3 WebSocket优化

```javascript
// 心跳检测（30秒）
setInterval(() => {
  if (ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify({ type: 'PING' }))
  }
}, 30000)

// 断连重连（5秒延迟）
ws.onclose = () => {
  setTimeout(() => this.connect(), 5000)
}

// 消息防抖（避免频繁刷新）
const debouncedReload = debounce(() => {
  permissionStore.reloadRoutes()
}, 1000)
```

## 7. 安全设计

### 7.1 WebSocket安全

```java
// Token验证
@Component
public class WebSocketAuthInterceptor implements HandshakeInterceptor {
    @Override
    public boolean beforeHandshake(...) {
        String token = extractToken(request.getURI().getQuery());
        if (!jwtUtil.validateToken(token)) {
            return false; // 拒绝握手
        }
        return true;
    }
}

// 消息来源验证
@Override
protected void handleTextMessage(WebSocketSession session, TextMessage message) {
    String userId = getUserIdFromSession(session);
    // 验证消息合法性
    if (!isValidMessage(message, userId)) {
        session.close();
    }
}
```

### 7.2 路由权限验证

```javascript
// 前端权限检查
router.beforeEach((to, from, next) => {
  // 检查路由权限
  const hasPermission = permissionStore.hasBtnPermission(to.meta.perms)
  if (!hasPermission) {
    next('/401')
    return
  }
  next()
})
```

### 7.3 组件路径白名单

```javascript
// 防止加载任意路径组件
const ALLOWED_COMPONENT_DIRS = [
  'views',
  'layouts'
]

function validateComponentPath(path) {
  const normalized = path.replace(/^\//, '')
  const firstDir = normalized.split('/')[0]
  return ALLOWED_COMPONENT_DIRS.includes(firstDir)
}
```

## 8. 关键文件清单

### 8.1 前端文件

| 文件路径 | 类型 | 说明 |
|---------|------|------|
| `frontend/src/router/index.js` | 修改 | 简化为基础路由+动态生成逻辑 |
| `frontend/src/router/RouteBuilder.js` | 新建 | 路由构建器类 |
| `frontend/src/router/componentLoader.js` | 新建 | 组件加载器（约定式路由） |
| `frontend/src/stores/permission.js` | 修改 | 增强路由生成和重载功能 |
| `frontend/src/utils/websocket.js` | 新建 | WebSocket管理器 |
| `frontend/src/utils/errorLogger.js` | 新建 | 错误日志记录器 |
| `frontend/src/App.vue` | 修改 | 集成WebSocket连接 |
| `frontend/src/views/error/ComponentLoadError.vue` | 新建 | 组件加载失败页面 |
| `frontend/src/api/menu.js` | 确认 | 确保有getUserMenuTree接口 |

### 8.2 后端文件

| 文件路径 | 类型 | 说明 |
|---------|------|------|
| `backend/src/main/java/com/mallmanagesystem/config/WebSocketConfig.java` | 新建 | WebSocket配置 |
| `backend/src/main/java/com/mallmanagesystem/websocket/MenuWebSocketHandler.java` | 新建 | 菜单WebSocket处理器 |
| `backend/src/main/java/com/mallmanagesystem/websocket/WebSocketAuthInterceptor.java` | 新建 | WebSocket认证拦截器 |
| `backend/src/main/java/com/mallmanagesystem/service/impl/MenuServiceImpl.java` | 修改 | 集成WebSocket推送 |
| `backend/src/main/java/com/mallmanagesystem/controller/MenuController.java` | 确认 | 确保接口完整 |

---

**文档版本:** v1.0
**创建时间:** 2026-02-02
**状态:** ✅ 架构设计完成，进入任务拆分阶段
