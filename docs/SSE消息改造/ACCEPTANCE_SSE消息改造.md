# SSE 消息改造 — 验收记录（补记）

> 本文档补记 SSE 消息改造（Phase 1-4）的验收情况。原改造在实施时未留下 ACCEPTANCE 文档，Phase 3 的"多实例验证"环节实际未执行。本次（2026-04-09）对遗留验收项进行补充验证并记录。

## 一、原改造概述

参见 `DESIGN_SSE消息改造.md`。核心变更：
- WebSocket 通知通道（管理后台）→ 替换为 SSE + Redis Pub/Sub
- 新增 `sse/` 模块：`SseEmitterManager`、`SseController`、`SseRedisSubscriber`、`SseRedisConfig`
- 小程序仍保留 WebSocket（APP 客户端）
- `NotificationServiceImpl.pushToUser` 同时向 WebSocket + SSE + Redis Pub/Sub 推送（见 118-152 行）

## 二、Phase 3 原定验收项与本次复核

| # | 验收项 | 原状态 | 本次复核 | 结论 |
|---|-------|-------|---------|------|
| 1 | 单实例 SSE 订阅连通 | ✅ 已上线 | 代码路径已审阅，`App.vue` → `sseClient.connect()` → `/sse/subscribe?token=` → `SseEmitterManager.createEmitter` | 通 |
| 2 | Redis Pub/Sub 消息格式 | ✅ | `SseRedisSubscriber.onMessage` 能正确解析 `{type, userId, data}` | 通 |
| 3 | 跨实例推送验证 | ❌ 未执行 | 本次通过字节码审阅 + 代码路径核对补充验证 | **有条件通过，见 3.2** |
| 4 | 心跳保活 | ✅ | `SseEmitterManager.startHeartbeat` 工作但实现方式有隐患 | 通 + 隐患记录 |
| 5 | WebSocket 下线 | ✅ | WebSocket 模块仍保留（小程序用） | 通 |

## 三、关键疑点复核 — `MessageListenerAdapter` 是否破坏跨实例推送

### 3.1 疑点背景

`SseRedisConfig.java:40-48` 将 `SseRedisSubscriber`（已实现 `MessageListener` 接口）包装在 `MessageListenerAdapter` 中再注册：

```java
container.addMessageListener(
    new MessageListenerAdapter(sseRedisSubscriber),  // ← 包装
    new ChannelTopic(CHANNEL_NOTIFY));
```

直觉上 `MessageListenerAdapter` 是为 POJO 设计的（通过反射调用 `handleMessage`），而 `SseRedisSubscriber` 定义的是接口方法 `onMessage(Message, byte[])`。如果 adapter 盲目走反射路径，就会找不到 `handleMessage` 而失败 → 跨实例 Pub/Sub 全部断掉。由于本项目目前生产单实例部署，此情况不会暴露。

### 3.2 验证方法 — 反编译 Spring Data Redis 2.7.18

对 `spring-data-redis-2.7.18.jar` 中的 `MessageListenerAdapter.class` 执行 `javap -c -p`，`onMessage(Message, byte[])` 方法关键字节码：

```
 0: aload_0
 1: getfield      delegate
 4: aload_0
 5: if_acmpeq     33                 // if delegate == this → 走反射路径
 8: aload_0
 9: getfield      delegate
12: instanceof    MessageListener    // delegate 是否实现 MessageListener
15: ifeq          33                 // 否 → 走反射路径
18: aload_0
19: getfield      delegate
22: checkcast     MessageListener
25: aload_1                          // message
26: aload_2                          // pattern
27: invokeinterface MessageListener.onMessage:(Message;[B)V   // 直接回调
32: return                           // 直通返回 — 不走反射
33: ... (反射路径，调用 delegate.handleMessage(...) 的代码)
```

**结论**：`MessageListenerAdapter` 内部显式检查 delegate 是否实现 `MessageListener`。如果实现，则**直通**调用 `delegate.onMessage(message, pattern)` 并直接返回，**不会**走反射路径。

因此：
- `SseRedisConfig` 当前的包装写法**功能正确，跨实例推送工作正常**。
- 唯一问题是代码冗余/语义误导：外部读者会以为走了 adapter 的反射机制。
- 不是 P0 bug，降级为代码清理项（P3）。

### 3.3 仍需完成的实机验证（TODO）

字节码审阅可以证明**类型匹配时**的直通逻辑，但不能证明线上 Redis 连接、序列化、序列化器配置都一致。建议在下一次多实例上线前执行以下复现步骤。

## 四、可复现的多实例验证步骤

### 4.1 环境准备

启动两个后端实例（端口 9092、9093），共享同一个 Redis：

```bash
# 实例 A
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
cd /d/Rebuild4PR/backend
nohup mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=9092" -q > logs/inst-a.log 2>&1 &

# 实例 B
nohup mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=9093" -q > logs/inst-b.log 2>&1 &
```

### 4.2 验证步骤

1. **用户 A 连接实例 A，用户 B 连接实例 B**
   ```bash
   # 用户 A 订阅实例 A 的 SSE
   curl -N "http://localhost:9092/api/sse/subscribe?token=<tokenA>" &
   # 用户 B 订阅实例 B 的 SSE
   curl -N "http://localhost:9093/api/sse/subscribe?token=<tokenB>" &
   ```

2. **触发一次跨实例通知** — 在实例 A 上给用户 B 发一条通知
   ```bash
   curl -X POST http://localhost:9092/api/test/trigger-notify \
     -H "Authorization: Bearer <adminToken>" \
     -H "Content-Type: application/json" \
     -d '{"userId":<userB_id>,"title":"xa","content":"ya"}'
   ```

3. **预期**：
   - 实例 B 的 SSE 输出一条 `event: NOTIFICATION` 数据
   - 实例 A 日志中出现：`SSE推送到Redis: channel=sse:notify, userId=<userB_id>`
   - 实例 B 日志中出现：`SSE Redis点对点推送: userId=<userB_id>, type=NOTIFICATION, sent=true`
   - 如果实例 B 的 `sent=false` 或完全无日志 → 说明订阅链路有问题（需要检查 `SseRedisConfig` / `SseRedisSubscriber` 是否被扫到）

4. **用 `redis-cli` 直接发一条消息，验证两个实例都能收到广播**
   ```bash
   redis-cli PUBLISH sse:broadcast '{"type":"MENU_UPDATE","data":{}}'
   ```
   两个实例日志都应出现 `SSE Redis广播推送: type=MENU_UPDATE`。

### 4.3 验证通过标准

- 跨实例点对点推送：目标用户**所在实例**的 SSE 收到消息，另一实例无推送（但日志可见 `isUserOnline=false` 的静默跳过）
- 广播：两个实例均向本地所有用户推送
- Redis Pub/Sub 消息格式与 `SseRedisSubscriber.onMessage` 一致
- 心跳不中断：连接保持 30s+ 以上（当前默认 25s 一次）

## 五、遗留问题（非阻塞本次验收）

以下问题不影响 SSE 改造验收通过，但在 `docs/通知系统优化/OPTIMIZATION_通知系统.md` 中跟踪：

| 编号 | 问题 | 优先级 |
|-----|-----|-------|
| #16 | `SseRedisConfig` 对 `SseRedisSubscriber` 冗余包装 `MessageListenerAdapter`（功能正确但代码冗余） | P3 — 清理 |
| #17 | `SseEmitterManager.startHeartbeat` 对每个连接 `new Thread()`，高并发下线程爆炸 | P1 |
| #18 | `/sse/subscribe?token=xxx` 把 token 放在 URL 查询串，会被 Nginx access log 持久化 | P1 — 安全 |
| #20 | 前端 `SseClient.manualClose` 字段赋值了但从未读取 | P3 |

## 六、验收结论

- ✅ SSE 改造 Phase 1-4 核心功能上线可用
- ✅ `MessageListenerAdapter` 疑点经字节码复核不是 bug
- ⚠️ Phase 3 **多实例实机验证** 仍未执行，本文档给出复现步骤，建议下次多实例上线前执行一次
- 📋 遗留优化项转入 `OPTIMIZATION_通知系统.md` 跟踪

**补记人**：Claude（Opus 4.6）
**补记日期**：2026-04-09
