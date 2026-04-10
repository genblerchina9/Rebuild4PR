# SSE+HTTP 消息系统改造方案

> 项目：咔咔租赁管理后台 | 改造范围：WebSocket → SSE + Redis Pub/Sub

---

## 一、改造目标

| 目标 | 说明 |
|------|------|
| 替换传输层 | WebSocket → SSE（单向推送，匹配通知业务本质） |
| 支持多实例 | Redis Pub/Sub 跨实例消息广播 |
| 零业务影响 | 21+ 业务 Service 零改动，通知模板/流程不变 |
| 降低维护量 | 削减 ~550 行代码（640行→90行） |
| 保留小程序兼容 | 小程序无原生 SSE，保持 WebSocket 或改用轮询 |

---

## 二、现状清单（全部涉及文件）

### 2.1 后端文件（需改动）

| # | 文件 | 当前职责 | 改造动作 |
|---|------|---------|---------|
| 1 | `websocket/MenuWebSocketHandler.java` | WebSocket会话管理、消息推送 | **删除** → 替换为 `SseEmitterManager` |
| 2 | `websocket/WebSocketAuthInterceptor.java` | WebSocket握手JWT认证 | **删除** → SSE复用标准HTTP认证 |
| 3 | `config/WebSocketConfig.java` | WebSocket端点注册 | **删除** → 替换为 `SseController` |
| 4 | `service/impl/NotificationServiceImpl.java` | 通知CRUD + WebSocket推送 | **改** → `pushToUser()` 改用 SseEmitter |
| 5 | `service/impl/MenuServiceImpl.java` | 菜单变更WebSocket广播 | **改** → `broadcastMenuUpdate()` 改用 SseEmitter |

### 2.2 后端文件（需新增）

| # | 文件 | 职责 |
|---|------|------|
| 6 | `sse/SseController.java` | SSE 端点 `/sse/subscribe`，JWT 认证 |
| 7 | `sse/SseEmitterManager.java` | 管理 userId → SseEmitter 映射 |
| 8 | `sse/SseRedisSubscriber.java` | Redis Pub/Sub 监听，跨实例推送 |

### 2.3 前端文件

| # | 文件 | 当前职责 | 改造动作 |
|---|------|---------|---------|
| 9 | `frontend/src/utils/websocket.js` | WebSocket客户端（310行） | **删除** → 替换为 `sse.js`（~50行） |
| 10 | `frontend/src/App.vue` | WebSocket连接管理 | **改** → 切换为SSE |

### 2.4 小程序文件

| # | 文件 | 当前职责 | 改造动作 |
|---|------|---------|---------|
| 11 | `miniprogram/src/utils/websocket.js` | 小程序WebSocket客户端 | **保留** 不变（小程序无原生SSE） |
| 12 | `miniprogram/src/App.vue` | 小程序WebSocket连接 | **保留** 不变 |

### 2.5 不动的文件（确认零影响）

| 文件 | 原因 |
|------|------|
| 21+ 个业务 ServiceImpl | 只调用 `NotificationHelper.notify()`，不感知底层传输 |
| `NotificationHelper.java` | 仅封装 NotificationCenter 调用 |
| `DefaultNotificationCenter.java` | 仅解析模板+发布事件 |
| `NotificationChannelDispatcher.java` | 仅遍历渠道分发 |
| `InAppNotificationChannel.java` | 委托 INotificationService，不直接碰 WebSocket |
| `NotificationEventListener.java` | 仅监听事件调 Dispatcher |
| `NotificationBell/index.vue` | 通过 HTTP API 拉取数据，不直接用 WebSocket |
| 所有通知模板数据 | 数据库不变 |

---

## 三、架构设计

### 3.1 改造前

```
业务Service → NotificationHelper → NotificationCenter → Spring Event
    → ChannelDispatcher → InAppChannel → NotificationServiceImpl
    → MenuWebSocketHandler.sendToUser()  ← 内存 HashMap，单机
```

### 3.2 改造后

```
业务Service → NotificationHelper → NotificationCenter → Spring Event
    → ChannelDispatcher → InAppChannel → NotificationServiceImpl
    → SseEmitterManager.sendToUser()    ← 本地 SseEmitter
    → Redis Pub/Sub publish             ← 跨实例广播
    → SseRedisSubscriber.onMessage()    ← 其他实例收到后本地推送

前端: EventSource('/api/sse/subscribe') → 浏览器原生自动重连
小程序: 保持 WebSocket 不变（走原有 MenuWebSocketHandler）
```

### 3.3 流程图

```mermaid
flowchart TD
    A[业务Service调用NotificationHelper] --> B[DefaultNotificationCenter]
    B --> C[Spring Event: NotificationEvent]
    C --> D[NotificationEventListener @Async]
    D --> E[ChannelDispatcher]
    E --> F[InAppNotificationChannel]
    F --> G[NotificationServiceImpl.batchSendNotification]
    G --> H[写入sys_notification表]
    G --> I[SseEmitterManager.sendToUser]
    I --> J{用户在本实例?}
    J -->|是| K[SseEmitter推送]
    J -->|否/多实例| L[跳过，由Redis广播处理]
    I --> M[Redis publish sse:notify]
    M --> N[SseRedisSubscriber收到]
    N --> O[查找本实例SseEmitter]
    O --> P[推送至目标用户]

    Q[前端EventSource] -->|订阅| R[/api/sse/subscribe]
    K --> Q
    P --> Q
```

### 3.4 菜单更新流程（改造后）

```
MenuServiceImpl.create/update/delete
    → SseEmitterManager.broadcast("MENU_UPDATE", {menuId, operation})
    → Redis publish sse:broadcast
    → 各实例 SseRedisSubscriber 收到后向本实例所有 SSE 连接推送
```

---

## 四、详细设计

### 4.1 SseEmitterManager（新增）

```java
// 职责：管理 userId → SseEmitter 映射，提供 sendToUser / broadcast 方法
@Component
public class SseEmitterManager {

    // 用户连接映射（一个用户只保留最新连接）
    private final ConcurrentHashMap<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    /** 创建并注册 SseEmitter */
    public SseEmitter createEmitter(Long userId) { ... }

    /** 移除连接 */
    public void removeEmitter(Long userId) { ... }

    /** 向指定用户推送（本地） */
    public boolean sendToUser(Long userId, String type, Map<String, Object> data) { ... }

    /** 向所有在线用户广播（本地） */
    public void broadcast(String type, Map<String, Object> data) { ... }

    /** 在线人数 */
    public int getOnlineCount() { ... }
}
```

### 4.2 SseController（新增）

```java
@Controller
@RequestMapping("/sse")
public class SseController {

    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@AuthenticationPrincipal LoginUser loginUser) {
        // 1. 从 SecurityContext 获取当前用户（标准HTTP认证，复用现有JWT过滤器）
        // 2. 调用 SseEmitterManager.createEmitter(userId)
        // 3. 注册 onCompletion/onTimeout/onError 回调清理
        // 4. 返回 SseEmitter(0L) — 永不超时
    }
}
```

**关键设计**：SSE 复用现有 JWT 认证链路（`JwtAuthenticationFilter`），无需自定义拦截器。

### 4.3 SseRedisSubscriber（新增）

```java
@Component
public class SseRedisSubscriber {

    /** Redis 消息监听 - 点对点通知 */
    public void onNotifyMessage(String message) {
        // 解析 JSON: { userId, type, data }
        // 调用 sseEmitterManager.sendToUser(userId, type, data)
    }

    /** Redis 消息监听 - 广播 */
    public void onBroadcastMessage(String message) {
        // 解析 JSON: { type, data }
        // 调用 sseEmitterManager.broadcast(type, data)
    }
}
```

**Redis 频道设计**：
- `sse:notify` — 点对点通知（所有实例订阅，只有持有目标用户的实例推送）
- `sse:broadcast` — 广播（所有实例订阅，各推送本地所有连接）

### 4.4 NotificationServiceImpl 改造

```java
// 改前：依赖 MenuWebSocketHandler
private final MenuWebSocketHandler webSocketHandler;

// 改后：依赖 SseEmitterManager + StringRedisTemplate
private final SseEmitterManager sseEmitterManager;
private final StringRedisTemplate redisTemplate;

private void pushToUser(Long userId, SysNotification notification) {
    // 1. 本地推送
    Map<String, Object> data = buildNotificationData(notification);
    sseEmitterManager.sendToUser(userId, "NOTIFICATION", data);

    // 2. 跨实例广播（Redis Pub/Sub）
    redisTemplate.convertAndSend("sse:notify", JSON.toJSONString(Map.of(
        "userId", userId, "type", "NOTIFICATION", "data", data
    )));
}
```

**去重处理**：本地推送成功后不再通过 Redis 重推。Redis 消息到达时，只有持有该用户连接的其他实例才实际推送。

### 4.5 MenuServiceImpl 改造

```java
// 改前
private final MenuWebSocketHandler menuWebSocketHandler;
menuWebSocketHandler.broadcastMenuUpdate(menuId, "CREATE");

// 改后
private final SseEmitterManager sseEmitterManager;
private final StringRedisTemplate redisTemplate;
sseEmitterManager.broadcast("MENU_UPDATE", Map.of("menuId", menuId, "operation", "CREATE"));
redisTemplate.convertAndSend("sse:broadcast", ...);
```

### 4.6 前端改造

#### sse.js（新增，替代 websocket.js）

```javascript
export class SseClient {
  connect() {
    // EventSource 自动携带 cookie（如果用 cookie 认证）
    // 但本项目用 Bearer Token，需通过 URL query 或自定义 header
    // EventSource API 不支持自定义 header，方案：
    //   方案A：URL query: new EventSource('/api/sse/subscribe?token=xxx')
    //   方案B：先调 HTTP 接口换取一次性 ticket，再用 ticket 订阅
    // 推荐方案A（简单，与当前 WebSocket 方案一致）
    this.source = new EventSource(`/api/sse/subscribe?token=${token}`)
    this.source.onmessage = (e) => this.handleMessage(JSON.parse(e.data))
    this.source.onerror = () => { /* 浏览器自动重连 */ }
  }

  handleMessage(data) {
    switch (data.type) {
      case 'NOTIFICATION': this.handleNotification(data.data); break
      case 'MENU_UPDATE':  this.handleMenuUpdate(data.data); break
    }
  }
  // ... 复用现有 handleNotification / handleMenuUpdate 逻辑
}
```

**注意**：`EventSource` 浏览器原生自动重连，无需手写重连逻辑。断开后浏览器会自动以 `Last-Event-ID` 重连（如服务端设置 event id）。

---

## 五、小程序处理策略

**结论：小程序端保持 WebSocket 不变。**

| 理由 | 说明 |
|------|------|
| 无原生 SSE | 微信小程序不支持 `EventSource` |
| 改动量最小 | 仅 Web 端切换，小程序零改动 |
| 功能独立 | 小程序 WebSocket 和 Web SSE 走不同端点，互不影响 |

**后端保留**：`MenuWebSocketHandler` + `WebSocketConfig` + `WebSocketAuthInterceptor` 继续服务小程序端。`NotificationServiceImpl.pushToUser()` 同时推送到 SSE 和 WebSocket。

---

## 六、改造步骤与执行顺序

### Phase 1：新增 SSE 层（不删旧代码，新旧并存）

| 步骤 | 动作 | 验证 |
|------|------|------|
| 1.1 | 新建 `sse/SseEmitterManager.java` | 编译通过 |
| 1.2 | 新建 `sse/SseController.java` | curl 验证 SSE 连接 |
| 1.3 | 新建 `sse/SseRedisSubscriber.java` + Redis 监听配置 | 日志确认订阅 |
| 1.4 | 新建 `frontend/src/utils/sse.js` | 浏览器连接测试 |

### Phase 2：切换推送链路（NotificationServiceImpl 双写）

| 步骤 | 动作 | 验证 |
|------|------|------|
| 2.1 | `NotificationServiceImpl` 注入 `SseEmitterManager` + `StringRedisTemplate` | 编译通过 |
| 2.2 | `pushToUser()` 同时推 WebSocket + SSE + Redis | 两种通道都收到 |
| 2.3 | `MenuServiceImpl` 同时广播 WebSocket + SSE | 两种通道都收到 |
| 2.4 | 前端 `App.vue` 切换为 SSE 连接 | SSE 收到通知 |

### Phase 3：验证与切换

| 步骤 | 动作 | 验证 |
|------|------|------|
| 3.1 | 全业务场景测试（审批/工单/合同等） | 通知正常送达 |
| 3.2 | 断线重连测试（断网→恢复） | 浏览器自动重连 |
| 3.3 | 多实例测试（Redis Pub/Sub） | 跨实例推送正常 |
| 3.4 | 小程序通知正常 | 不受影响 |

### Phase 4：清理旧代码

| 步骤 | 动作 |
|------|------|
| 4.1 | 移除 `pushToUser()` 中的 WebSocket 推送逻辑 |
| 4.2 | 移除 `MenuServiceImpl` 中的 WebSocket 广播逻辑 |
| 4.3 | `MenuWebSocketHandler` 保留但仅服务小程序（注释说明） |
| 4.4 | 删除 `frontend/src/utils/websocket.js` |
| 4.5 | 清理 `WebSocketConfig` 和 `WebSocketAuthInterceptor` 中 Web 端不再需要的注释 |

---

## 七、风险与应对

| 风险 | 概率 | 应对 |
|------|------|------|
| SSE 长连接被 Nginx 代理超时断开 | 中 | Nginx 配置 `proxy_read_timeout 3600s`；SseEmitter 心跳机制（每30s发送 `:heartbeat\n\n`） |
| EventSource 不支持自定义 Header | 确定 | 使用 URL query 传 token（与当前 WebSocket 方案一致） |
| Token 过期后 SSE 连接失效 | 低 | 前端监听 `onerror`，刷新 token 后重建连接 |
| 多实例 Redis 消息重复推送 | 低 | `SseEmitterManager.sendToUser()` 只推本地连接，不在线自然跳过 |
| 并发连接数过大 | 极低 | ERP 同时在线 < 200，无压力 |

---

## 八、验收标准

- [ ] Web 端 SSE 连接正常建立，收发通知正常
- [ ] 浏览器断网后自动重连，重连后通知不丢失（DB兜底）
- [ ] 菜单变更后 Web 端自动刷新路由
- [ ] 小程序 WebSocket 通知功能不受影响
- [ ] 21+ 业务模块触发通知正常（审批/工单/合同等）
- [ ] Redis Pub/Sub 跨实例推送正常
- [ ] 前端代码量从 ~640行 降至 ~200行（含小程序保留的 WebSocket）
