# AI 智能体集成 - 原子化任务清单

> 基于 `docs/superpowers/specs/2026-04-23-ai-agent-design.md` 设计文档拆分

**日期**: 2026-04-23
**状态**: 待审批
**MVP 范围**: Phase 1 智能数据分析（15 个 Function + 侧边栏对话）

---

## 任务依赖图

```mermaid
graph TD
    T01[T01 数据库表+Entity] --> T06[T06 会话管理]
    T02[T02 AI配置类] --> T04[T04 LLM客户端]
    T03[T03 DTO定义] --> T04
    T03 --> T05[T05 Function框架]
    T03 --> T09[T09 AiChatController]

    T04 --> T07[T07 Prompt工程]
    T05 --> T07
    T05 --> T08[T08 AiChatService]
    T06 --> T08
    T07 --> T08

    T08 --> T09
    T09 --> T10[T10 安全控制层]

    T05 --> T11[T11 资产运营Function]
    T05 --> T12[T12 招商管理Function]
    T05 --> T13[T13 合同财务Function]
    T05 --> T14[T14 销售运营Function]

    T10 --> T15[T15 前端侧边栏组件]
    T09 --> T15
    T15 --> T16[T16 SSE流式+API对接]
    T16 --> T17[T17 消息渲染+数据卡片]
    T15 --> T18[T18 会话管理+快捷指令]

    T11 --> T19[T19 端到端集成测试]
    T12 --> T19
    T13 --> T19
    T14 --> T19
    T17 --> T19
    T18 --> T19
    T10 --> T19

    T19 --> T20[T20 安全测试+性能调优]
```

---

## 阶段一：基础设施（T01-T03，可并行）

### T01: 数据库建表 + Entity/Mapper

**输入契约**:
- 设计文档第 7 节数据库设计
- 现有 MyBatis-Plus 配置（`IdType.ASSIGN_ID`，`Long` 类型 ID）

**输出契约**:
- SQL 脚本：`ai_chat_session`、`ai_chat_message` 两张表
- Entity 类：`AiChatSession.java`、`AiChatMessage.java`
- Mapper 接口：`AiChatSessionMapper.java`、`AiChatMessageMapper.java`
- Mapper XML（如需自定义查询）

**实现约束**:
- 表名前缀不加（设计文档已定义）
- 遵循现有 Entity 规范：`@TableName`、`@TableId(type = IdType.ASSIGN_ID)`、Lombok
- `ai_chat_message.function_calls` 字段用 `String` 类型存储 JSON（MySQL 5.7 JSON 类型兼容）
- `ai_chat_message.tokens_used`、`ai_chat_message.model` 用于 Token 监控

**依赖**: 无

---

### T02: AI 配置类

**输入契约**:
- 设计文档第 6.3 节 YAML 配置
- 现有配置模式：`@ConfigurationProperties` 或 `@Value`

**输出契约**:
- `application.yml` 新增 `ai:` 配置节
- `AiProperties.java` 配置绑定类（嵌套 `LlmConfig`、`RateLimitConfig`、`SessionConfig`、`CacheConfig`）
- `.env` 新增 `AI_API_KEY`（不提交 Git）

**实现约束**:
- `AiProperties` 使用 `@ConfigurationProperties(prefix = "ai")` + `@Component`
- API Key 通过 `${AI_API_KEY}` 环境变量注入，不放配置文件
- 所有超时、限制参数可配置化

**依赖**: 无

---

### T03: DTO 定义

**输入契约**:
- 设计文档第 2.3 节包结构、第 4.5 节响应格式、第 5.4 节 API 端点

**输出契约**:
- `AiChatRequest.java` — 用户发送消息请求（sessionId, content）
- `AiChatResponse.java` — AI 响应（type, content, dataCard）
- `AiFunctionCall.java` — Function 调用记录（name, arguments, result）
- `AiSessionVO.java` — 会话列表视图（id, title, createdAt, updatedAt）
- `AiQuickCommand.java` — 快捷指令（label, prompt, icon）

**实现约束**:
- 使用 Lombok `@Data` + `@Builder`
- `AiChatResponse.dataCard` 用 `Map<String, Object>` 或内嵌类（保持灵活）
- 序列化兼容现有 Jackson 配置

**依赖**: 无

---

## 阶段二：核心框架（T04-T06，T01 完成后可并行）

### T04: LLM 客户端

**输入契约**:
- `AiProperties`（T02）
- DTO（T03）
- 现有 `RestTemplate` 使用模式（参考 `NcConnector`）

**输出契约**:
- `LlmClient.java` — 接口（`chat()`、`chatStream()`）
- `OpenAiCompatibleClient.java` — OpenAI 兼容实现
- `LlmRequest.java` — 请求封装（messages, functions, model, temperature）
- `LlmResponse.java` — 响应解析（content, functionCalls, usage）
- SSE 流式响应解析器（`StreamEventParser`）

**实现约束**:
- 使用 `RestTemplate` + `SimpleClientHttpRequestFactory`（与项目一致）
- SSE 流式：`RestTemplate.execute()` + `BufferedReader` 逐行读取 `data:` 前缀行
- Function Calling 格式严格遵循 OpenAI API 规范
- 超时配置：连接 10s，读取 60s（流式需更长）
- 异常处理：网络超时、API 限流、JSON 解析失败均抛出明确 RuntimeException
- **Java 8 兼容**：不用 `var`、`List.of()`、`Map.of()`

**依赖**: T02, T03

---

### T05: Function 框架（接口 + 注册中心 + 执行器）

**输入契约**:
- 设计文档第 3.1 节 Function 接口定义
- 现有 Service 层接口清单（ReportService、ContractService 等）

**输出契约**:
- `AiFunction.java` — Function 接口（getName, getDescription, getParameterSchema, execute, getRequiredPermission）
- `FunctionRegistry.java` — 注册中心（Spring 启动时自动扫描所有 `AiFunction` Bean）
- `FunctionExecutor.java` — 执行器（权限校验 → 执行 → 结果封装）
- `AiFunctionResult.java` — Function 执行结果（success, data, error）

**实现约束**:
- `FunctionRegistry` 使用 `@Autowired List<AiFunction>` 自动注入所有实现
- `getParameterSchema()` 返回 JSON 字符串（OpenAI Function Calling 的 parameters 格式）
- `FunctionExecutor` 执行前通过 `SecurityUtils` 获取当前用户并校验权限
- 权限校验：检查用户是否拥有 `getRequiredPermission()` 对应的 authority
- 最大执行时间：单个 Function 10 秒

**依赖**: T03

---

### T06: 会话管理

**输入契约**:
- 数据库表（T01）
- `AiProperties.SessionConfig`（T02）

**输出契约**:
- `AiSessionService.java` — 会话 CRUD + 消息持久化
- `AiSessionManager.java` — Redis 缓存层（活跃会话管理）
- 实现：创建/删除/切换会话、消息追加、历史加载
- 限制：每用户最多 10 个会话、每会话保留最近 20 条消息、24 小时过期

**实现约束**:
- Redis 缓存 key 格式：`ai:session:{userId}:{sessionId}`
- 写入时双写（Redis + MySQL），读取优先 Redis
- 使用现有 `RedisTemplate<String, Object>` + JSON 序列化
- 会话标题从用户首条消息自动生成（截取前 20 字符）

**依赖**: T01, T02

---

## 阶段三：编排层（T07-T08，依赖阶段二）

### T07: Prompt 工程

**输入契约**:
- `FunctionRegistry`（T05）获取所有已注册 Function 描述
- 设计文档第 4.2 节 System Prompt 结构

**输出契约**:
- `SystemPromptBuilder.java` — 构建 System Prompt（注入用户角色、权限、可用 Function 列表）
- `FunctionPromptBuilder.java` — 将 Function 结果回填到 Prompt

**实现约束**:
- System Prompt 精简到 500 token 以内（成本控制）
- Function 描述从 `FunctionRegistry` 动态获取，不硬编码
- 用户信息通过 `SecurityUtils` 获取当前登录用户
- 多轮对话历史从 `AiSessionManager` 获取，截取最近 N 条

**依赖**: T04, T05

---

### T08: AiChatService（核心编排）

**输入契约**:
- `LlmClient`（T04）
- `FunctionRegistry` + `FunctionExecutor`（T05）
- `AiSessionManager`（T06）
- `SystemPromptBuilder`（T07）

**输出契约**:
- `AiChatService.java` — 核心对话编排服务
  - `chat(sessionId, content, userId)` → 同步对话
  - `chatStream(sessionId, content, userId)` → SSE 流式对话
- 实现 Function Calling 循环：
  1. 构建 Prompt（System + History + User Message + Functions）
  2. 调用 LLM
  3. 解析响应：直接回答 or Function Call
  4. 若 Function Call → 执行 → 结果回填 → 再次调用 LLM
  5. 最多 3 轮循环，防止无限调用
- 会话消息自动持久化（用户消息 + AI 回复 + Function 调用记录）

**实现约束**:
- Function Calling 最大循环 3 次
- 每次对话记录 `tokensUsed` 和 `model`
- 异常降级：LLM 调用失败时返回友好错误而非堆栈
- SSE 流式：逐 token 推送，Function 执行阶段推送 `[正在查询...]` 状态

**依赖**: T04, T05, T06, T07

---

## 阶段四：API 与安全（T09-T10）

### T09: AiChatController + SSE 端点

**输入契约**:
- `AiChatService`（T08）
- DTO（T03）
- 设计文档第 5.4 节 API 端点

**输出契约**:
- `AiChatController.java` — REST 控制器
  - `POST /api/ai/chat` — SSE 流式对话（`produces = MediaType.TEXT_EVENT_STREAM_VALUE`）
  - `GET /api/ai/sessions` — 获取会话列表
  - `POST /api/ai/sessions` — 新建会话
  - `DELETE /api/ai/sessions/{id}` — 删除会话
  - `GET /api/ai/sessions/{id}/history` — 获取会话历史
  - `GET /api/ai/quick-commands` — 获取快捷指令列表

**实现约束**:
- SSE 端点使用 `SseEmitter`（Spring MVC 内置）
- 所有端点需要 JWT 认证（`@PreAuthorize("isAuthenticated()")`）
- 使用 `@Log` 注解记录操作日志（模块名："AI助手"）
- 统一响应格式 `Result<T>`（非 SSE 端点）

**依赖**: T03, T08

---

### T10: 安全控制层

**输入契约**:
- `AiProperties.RateLimitConfig`（T02）
- `AiChatController`（T09）

**输出契约**:
- `AiRateLimiter.java` — 基于 Redis 的速率限制（每日/每分钟）
- `AiInputFilter.java` — 输入过滤（敏感词、Prompt 注入检测）
- `AiSecurityInterceptor.java` — 统一拦截器
- 审计日志：对话记录已由 T01 表结构支持，此处确保写入

**实现约束**:
- 速率限制使用 Redis `INCR` + `EXPIRE`（原子操作）
- Redis key：`ai:rate:daily:{userId}:{date}`、`ai:rate:minute:{userId}:{minute}`
- Prompt 注入检测：正则匹配常见注入模式（忽略系统指令、角色扮演等）
- 敏感词：基础关键词列表（可配置扩展）
- 超限返回 HTTP 429 + 友好提示

**依赖**: T09

---

## 阶段五：Function 实现（T11-T14，依赖 T05，可并行）

### T11: 资产运营 Function（4 个）

| Function | 调用 Service | 权限 |
|----------|-------------|------|
| `get_occupancy_rate` | `IReportService.getLeaseRateAnalysis()` | `report:asset:ledger` |
| `get_floor_occupancy` | `IReportService.getLeaseRateAnalysis()` + 楼层筛选 | `report:asset:ledger` |
| `get_shop_list` | `IAssetshopService.page()` + 状态筛选 | `asset:shop:list` |
| `get_rent_statistics` | `IReportService.getCollectionAlert()` | `report:finance:collection` |

**输出契约**:
- 4 个 `AiFunction` 实现类，每个包含完整的参数 Schema 和执行逻辑
- 参数支持时间范围、楼层筛选等常见过滤

**依赖**: T05

---

### T12: 招商管理 Function（3 个）

| Function | 调用 Service | 权限 |
|----------|-------------|------|
| `get_intention_list` | `IMerchantIntentionService.getIntentionPage()` | `merchant:intention:list` |
| `get_negotiation_progress` | `IMerchantNegotiationService.getNegotiationStatistics()` | `merchant:negotiation:list` |
| `get_brand_distribution` | `IMerchantBrandService` 相关方法 | `merchant:brand:list` |

**输出契约**:
- 3 个 `AiFunction` 实现类

**依赖**: T05

---

### T13: 合同财务 Function（4 个）

| Function | 调用 Service | 权限 |
|----------|-------------|------|
| `get_expiring_contracts` | `IMerchantContractService` + 到期筛选 | `merchant:contract:list` |
| `get_overdue_bills` | `IBillConfirmService` + 逾期筛选 | `finance:bill:list` |
| `get_payment_plan` | `IContractMonthlyFeeService` + 时间筛选 | `finance:payment:list` |
| `get_rent_collection_rate` | `IReportService.getCollectionAlert()` | `report:finance:collection` |

**输出契约**:
- 4 个 `AiFunction` 实现类

**依赖**: T05

---

### T14: 销售运营 Function（3 个）

| Function | 调用 Service | 权限 |
|----------|-------------|------|
| `get_sales_report` | `ISalesReportService.getStatistics()` | `sales:report:list` |
| `get_sales_ranking` | `ISalesReportService.getStatistics()` + 排序 | `sales:report:list` |
| `get_work_order_stats` | `IWorkOrderService.getStatistics()` | `work:order:list` |

**输出契约**:
- 3 个 `AiFunction` 实现类

**依赖**: T05

---

## 阶段六：前端（T15-T18，后端 T09 完成后开始）

### T15: AI 侧边栏组件 + 布局集成

**输入契约**:
- 前端布局 `layouts/index.vue`（CSS Grid 结构）
- 参考 `MenuSearch` 组件的 Teleport + fixed 定位模式
- 设计文档第 5.1-5.2 节 UI 规范

**输出契约**:
- `frontend/src/components/AiSidebar/index.vue` — 侧边栏容器组件
- `frontend/src/components/AiSidebar/ChatPanel.vue` — 对话面板
- `frontend/src/components/AiSidebar/MessageList.vue` — 消息列表
- `frontend/src/components/AiSidebar/ChatInput.vue` — 输入区域
- `layouts/index.vue` 集成：右下角常驻气泡按钮 + 点击展开侧边栏
- 默认宽度 380px，可折叠，动画过渡

**实现约束**:
- 使用 `<teleport to="body">` 挂载（避免布局影响）
- `position: fixed`，`z-index` 高于主内容但低于 dialog（参考 MenuSearch）
- 使用 SCSS 变量保持与系统主题一致
- 移动端响应式：全屏覆盖

**依赖**: T09（需要 API 端点就绪）

---

### T16: SSE 流式 + API 对接

**输入契约**:
- 后端 SSE 端点 `POST /api/ai/chat`
- 其他 REST 端点（会话 CRUD）

**输出契约**:
- `frontend/src/api/ai.js` — API 封装（会话管理 + 快捷指令）
- SSE 流式接收：`fetch + ReadableStream`（不用 EventSource，因为需要 POST +自定义 header）
- 消息状态管理：发送中 → 流式接收 → 完成

**实现约束**:
- SSE 使用 `fetch` 实现（`EventSource` 不支持 POST + 自定义 Header）
- 请求头带 `Authorization: Bearer {token}`
- 流式解析：逐行读取 `data:` 前缀的 SSE 事件
- 错误处理：网络断开、超时、服务端错误

**依赖**: T15

---

### T17: 消息渲染 + 数据卡片

**输入契约**:
- 设计文档第 4.5 节响应格式（message + dataCard）
- 需新增 `marked` + `highlight.js` 依赖

**输出契约**:
- `frontend/src/components/AiSidebar/MarkdownRenderer.vue` — Markdown 渲染组件
- `frontend/src/components/AiSidebar/DataCard.vue` — 数据卡片组件（metric 类型）
- `frontend/src/components/AiSidebar/DataTable.vue` — 数据表格组件
- 安装依赖：`marked`、`highlight.js`

**实现约束**:
- Markdown 渲染使用 `marked` 库
- 代码块高亮使用 `highlight.js`
- 数据卡片按 `dataCard.type` 动态渲染（metric / table / chart）
- XSS 防护：`marked` 配置 `sanitize: true`

**依赖**: T16

---

### T18: 会话管理 + 快捷指令 UI

**输入契约**:
- 会话管理 API（T16）
- 快捷指令 API

**输出契约**:
- 会话列表下拉（新建、切换、删除）
- 快捷指令面板（预设常用查询按钮）
- 会话标题自动生成展示

**实现约束**:
- 快捷指令从后端 `GET /api/ai/quick-commands` 获取（可配置化）
- 会话删除需要二次确认
- 空会话状态展示引导文案

**依赖**: T15

---

## 阶段七：集成与测试（T19-T20）

### T19: 端到端集成测试

**输入契约**:
- 所有前后端组件已完成
- 测试环境 LLM API Key 已配置

**输出契约**:
- 后端单元测试：`AiChatServiceTest`、`FunctionExecutorTest`、`OpenAiCompatibleClientTest`
- API 接口测试：使用 curl 测试所有端点
- 前端功能测试：对话流程、SSE 流式、数据卡片渲染
- 测试报告

**实现约束**:
- Service 层测试可 Mock LLM Client
- API 测试使用 curl + 真实服务
- 覆盖正常流程 + 边界条件（空消息、超长消息、网络超时）

**依赖**: T11, T12, T13, T14, T17, T18, T10

---

### T20: 安全测试 + 性能调优

**输入契约**:
- 安全控制层（T10）已实现
- 集成测试通过（T19）

**输出契约**:
- 安全测试报告：速率限制验证、Prompt 注入测试、权限隔离验证
- 性能调优：SSE 延迟优化、Redis 缓存命中率、LLM 响应时间
- 最终交付文档

**依赖**: T19

---

## 并行策略

```
时间轴 →

T01 ───┐
T02 ───┼──→ T04 ──┐
T03 ───┘    T05 ──┼──→ T07 ──┐
            T06 ──┘         ↓
                      T08 ──→ T09 → T10
                       ↑
            T11 ────────┤
            T12 ────────┤  (Function 实现可与编排层并行)
            T13 ────────┤
            T14 ────────┘

            T15 → T16 → T17  (前端流水线)
            T15 → T18         (前端可并行)

            T19 → T20         (收尾)
```

## 工作量估算

| 任务 | 预估工时 | 复杂度 |
|------|---------|--------|
| T01 数据库+Entity | 30min | 低 |
| T02 AI配置类 | 20min | 低 |
| T03 DTO定义 | 30min | 低 |
| T04 LLM客户端 | 2h | 高 |
| T05 Function框架 | 1.5h | 高 |
| T06 会话管理 | 1h | 中 |
| T07 Prompt工程 | 1h | 中 |
| T08 AiChatService | 2h | 高 |
| T09 Controller | 1h | 中 |
| T10 安全控制 | 1.5h | 中 |
| T11 资产Function×4 | 1.5h | 中 |
| T12 招商Function×3 | 1h | 中 |
| T13 合同财务Function×4 | 1.5h | 中 |
| T14 销售Function×3 | 1h | 中 |
| T15 侧边栏组件 | 2h | 高 |
| T16 SSE+API对接 | 1.5h | 高 |
| T17 消息渲染 | 1.5h | 中 |
| T18 会话+快捷指令 | 1h | 中 |
| T19 集成测试 | 2h | 中 |
| T20 安全+调优 | 1.5h | 中 |
| **总计** | **~23h** | |

## 关键风险

| 风险 | 影响 | 应对 |
|------|------|------|
| LLM API 不稳定 | SSE 断流 | 重试机制 + 超时降级 |
| Function Calling 格式不一致 | 解析失败 | 严格按 OpenAI 规范 + 兜底解析 |
| Token 消耗超预期 | 成本失控 | 速率限制 + 缓存 + 预算告警 |
| SSE 跨环境兼容性 | 部分浏览器不支持 | fetch ReadableStream 兜底 |
