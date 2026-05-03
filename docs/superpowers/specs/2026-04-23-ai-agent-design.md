# AI 智能体集成设计文档

> 商场管理系统 AI Agent Integration Design

**日期**: 2026-04-23
**状态**: 已确认
**作者**: AI Architect + Team Lead

---

## 1. 概述

### 1.1 目标

为商场管理系统引入 AI 智能体能力，通过**侧边栏对话式**交互，让用户用自然语言完成数据分析、业务查询等任务。

### 1.2 需求总结

| 维度 | 决策 |
|------|------|
| 目标用户 | 短期：内部运营人员 + 商户；未来预留消费者端 |
| AI 能力路线 | 数据分析(MVP) → 招商辅助 → 预警建议 → 自然语言操作 |
| LLM 接入 | 调用外部大模型 API（OpenAI/Claude/通义千问） |
| 交互形式 | 侧边栏对话式（右下角常驻气泡） |
| 实现策略 | MVP 优先，先做智能数据分析 |

### 1.3 技术选型

- **核心架构**: Function Calling（LLM 自动选择并调用预定义函数）
- **LLM SDK**: OpenAI 兼容 API（支持多模型切换）
- **流式输出**: SSE (Server-Sent Events)
- **会话存储**: Redis + MySQL 持久化
- **前端组件**: Vue 3 + Element Plus

---

## 2. 整体架构

### 2.1 系统分层

```
┌─────────────────────────────────────────────────────────┐
│                    前端 (Vue 3)                          │
│  ┌────────────────────────────────────────────────────┐  │
│  │              AI 侧边栏组件 (AiSidebar)              │  │
│  │  ┌──────────┐ ┌──────────┐ ┌──────────────────┐   │  │
│  │  │ 对话列表  │ │ 消息区域  │ │ 快捷指令面板      │   │  │
│  │  └──────────┘ └──────────┘ └──────────────────┘   │  │
│  └────────────────────────────────────────────────────┘  │
│           │ SSE 流式接收          │ POST /api/ai/chat     │
└───────────┼──────────────────────┼───────────────────────┘
            │                      │
┌───────────┼──────────────────────┼───────────────────────┐
│           ▼                      ▼    后端 (Spring Boot)  │
│  ┌────────────────────────────────────────────────────┐  │
│  │              AI Gateway 层                          │  │
│  │  AiChatController → AiChatService → AiSessionMgr   │  │
│  └──────────────┬─────────────────────────────────────┘  │
│                 │                                         │
│  ┌──────────────▼─────────────────────────────────────┐  │
│  │            LLM 编排层                               │  │
│  │  LlmClient → PromptBuilder → FunctionRegistry      │  │
│  │  → FunctionExecutor → ResponseParser               │  │
│  └──────────────┬─────────────────────────────────────┘  │
│                 │                                         │
│  ┌──────────────▼─────────────────────────────────────┐  │
│  │          现有 Service 层（零修改）                    │  │
│  │  ReportService / ContractService / MerchantService  │  │
│  └────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
```

### 2.2 核心设计原则

1. **零侵入**: AI 层只调用现有 Service 接口，不修改任何业务代码
2. **权限复用**: AI 请求携带用户 token，Function 执行时复用 `@DataPermission` 和 `@PreAuthorize`
3. **会话管理**: 每个用户独立的对话上下文，支持多轮对话
4. **流式输出**: SSE 推送 LLM 响应，用户看到逐字输出效果
5. **Function 注册制**: 每个业务能力注册为一个 Function，LLM 自动选择调用

### 2.3 新增包结构

```
com.mallmanagesystem.ai/
├── config/           # AI配置（LLM API Key、模型参数）
├── controller/       # AiChatController
├── service/          # AiChatService, AiSessionService
├── llm/              # LLM客户端封装
│   ├── LlmClient.java
│   ├── LlmRequest.java
│   └── LlmResponse.java
├── function/         # Function注册与执行
│   ├── AiFunction.java          # Function接口定义
│   ├── FunctionRegistry.java    # 注册中心
│   ├── FunctionExecutor.java    # 执行器
│   └── impl/                    # 具体Function实现
│       ├── GetOccupancyRateFunction.java
│       ├── GetRentCollectionRateFunction.java
│       ├── GetMerchantListFunction.java
│       └── ...
├── prompt/           # Prompt工程
│   ├── SystemPromptBuilder.java
│   └── FunctionPromptBuilder.java
├── session/          # 会话管理
│   └── AiSessionManager.java
└── dto/              # AI相关DTO
    ├── AiChatRequest.java
    ├── AiChatResponse.java
    └── AiFunctionCall.java
```

---

## 3. MVP Function 定义

### 3.1 Function 接口

```java
public interface AiFunction {
    /** Function名称，如 "get_occupancy_rate" */
    String getName();

    /** 自然语言描述，供LLM理解何时调用 */
    String getDescription();

    /** JSON Schema格式的参数定义 */
    JsonObject getParameterSchema();

    /** 执行逻辑 - 内部调用现有Service */
    AiFunctionResult execute(Map<String, Object> params, Long userId);

    /** 所需权限（复用现有权限体系） */
    String getRequiredPermission();
}
```

### 3.2 Function 清单（MVP 约 15-20 个）

#### 资产运营类

| Function | 描述 | 调用 Service | 示例提问 |
|----------|------|-------------|---------|
| `get_occupancy_rate` | 查询铺位出租率 | ReportService | "当前出租率多少？" |
| `get_floor_occupancy` | 各楼层出租率 | ReportService | "各楼层出租情况" |
| `get_shop_list` | 查询空铺/在租铺位 | AssetShopService | "有哪些空铺位？" |
| `get_rent_statistics` | 租金收入统计 | PaymentService | "本月收了多少租金？" |

#### 招商管理类

| Function | 描述 | 调用 Service | 示例提问 |
|----------|------|-------------|---------|
| `get_intention_list` | 查询意向商户 | MerchantIntentionService | "最近有哪些新意向？" |
| `get_negotiation_progress` | 谈判进度汇总 | MerchantNegotiationService | "谈判中的商户有哪些？" |
| `get_brand_distribution` | 品牌分布分析 | MerchantBrandService | "目前有哪些品牌？" |

#### 合同财务类

| Function | 描述 | 调用 Service | 示例提问 |
|----------|------|-------------|---------|
| `get_expiring_contracts` | 即将到期合同 | MerchantContractService | "下月有哪些合同到期？" |
| `get_overdue_bills` | 逾期账单查询 | BillService | "有哪些逾期未付的？" |
| `get_payment_plan` | 收付计划查询 | ContractPaymentPlanService | "这个月应收多少？" |
| `get_rent_collection_rate` | 收租率 | ReportService | "本月收租率多少？" |

#### 销售运营类

| Function | 描述 | 调用 Service | 示例提问 |
|----------|------|-------------|---------|
| `get_sales_report` | 销售额查询 | SalesReportService | "上月总销售额多少？" |
| `get_sales_ranking` | 销售排行 | SalesReportService | "销售TOP10商户" |
| `get_work_order_stats` | 工单统计 | WorkOrderService | "本月处理了多少工单？" |

### 3.3 执行流程（以"本月收租率多少？"为例）

```
用户: "本月收租率多少？"
  → LLM 判断需要调用 get_rent_collection_rate
  → 参数: { "period": "2026-04" }
  → FunctionExecutor 检查用户权限
  → 调用 ReportService.getRentCollectionRate("2026-04")
  → 返回: { "rate": 0.875, "collected": 3500000, "total": 4000000 }
  → LLM 生成自然语言: "本月收租率为87.5%，已收350万/应收400万"
```

---

## 4. LLM 编排与 Prompt 工程

### 4.1 LLM 客户端抽象

```java
public interface LlmClient {
    /** 发送对话请求（支持Function Calling） */
    LlmResponse chat(LlmRequest request);

    /** 流式对话（SSE） */
    Flux<String> chatStream(LlmRequest request);
}
```

MVP 实现 OpenAI 兼容接口，支持 OpenAI / Claude / 通义千问等。后续通过配置切换。

### 4.2 System Prompt 结构

```
你是「XX商场管理系统」的AI助手。你的职责是基于系统数据回答用户问题。

## 当前用户信息
- 角色: {userRoles}
- 部门: {userDept}
- 权限范围: {dataScope}

## 可用工具
你可以通过以下工具获取数据来回答问题：
{functionDescriptions}

## 回答规则
1. 使用中文回答
2. 数据回答要精确，带单位（元、%、个等）
3. 如果数据异常，主动提示用户关注
4. 不确定的数据不要编造，明确告知用户
5. 涉及敏感操作（删除、修改）时提醒用户到对应页面操作
```

### 4.3 Function Calling 流程

```
用户消息 → 拼装Prompt（System + History + Functions）
  → 调用LLM API
  → LLM响应:
    ├── 直接回答（无需查询数据）→ 返回给用户
    └── 调用Function → 执行 → 结果拼回Prompt → 再次调用LLM → 自然语言回答
```

最多 3 轮 Function Calling，防止无限循环。

### 4.4 会话管理

- 存储方式: Redis 缓存 + MySQL 持久化
- 活跃会话: 每用户最多 10 个
- 上下文长度: 每会话保留最近 20 条消息
- 过期时间: 24 小时
- 操作: 支持创建/删除/切换会话

### 4.5 响应格式

```json
{
  "type": "message",
  "content": "本月收租率为87.5%，已收350万/应收400万。",
  "dataCard": {
    "type": "metric",
    "title": "收租率概览",
    "metrics": [
      { "label": "收租率", "value": "87.5%", "trend": "up" },
      { "label": "已收金额", "value": "3,500,000元" },
      { "label": "应收金额", "value": "4,000,000元" }
    ]
  }
}
```

---

## 5. 前端 AI 侧边栏

### 5.1 UI 布局

```
┌──────────────────────────────────────────────────────┐
│                                                    ║  │
│            系统主内容区域                            ║  │
│                                                    ║  │
│                                                    ║──│
│                                                    ║AI│ ← 可折叠
│                                                    ║对│
│                                                    ║话│
│                                                    ║侧│
│                                                    ║边│
│                                                    ║栏│
│                                                    ║  │
└──────────────────────────────────────────────────────┘
```

### 5.2 侧边栏内部结构

- 标题栏: AI 助手名称 + 折叠按钮
- 会话管理: 新建对话、历史会话切换
- 消息区域: 支持文本、Markdown、数据卡片、表格渲染
- 快捷指令: 预设常用查询按钮（出租率、到期合同、收租率、销售排行等）
- 输入区域: 文本输入框 + 发送按钮

### 5.3 技术要点

1. 组件位置: `frontend/src/components/AiSidebar/`
2. 全局挂载: `MainLayout.vue` 中引入
3. SSE 流式: `EventSource` 或 `fetch + ReadableStream`
4. Markdown 渲染: `marked` + `highlight.js`
5. 数据卡片: 自定义 Vue 组件，按 `dataCard.type` 渲染
6. 响应式: 默认 380px 宽，可折叠，移动端适配

### 5.4 API 端点

```
POST /api/ai/chat              # 发送消息（SSE流式响应）
GET  /api/ai/sessions           # 获取会话列表
POST /api/ai/sessions           # 新建会话
DELETE /api/ai/sessions/{id}    # 删除会话
GET  /api/ai/sessions/{id}/history  # 获取会话历史
GET  /api/ai/quick-commands     # 获取快捷指令列表
```

---

## 6. 安全与成本控制

### 6.1 安全机制

| 层面 | 措施 |
|------|------|
| 认证 | 复用 JWT token，未登录不可访问 |
| 授权 | Function 执行前检查 `@PreAuthorize` |
| 数据权限 | 复用 `@DataPermission`，AI 只查权限范围内数据 |
| 输入过滤 | 敏感词过滤 + Prompt 注入检测 |
| 输出过滤 | 后处理过滤敏感数据泄露 |
| 审计日志 | 所有对话记录到 `ai_chat_log` 表 |
| 速率限制 | 每用户每天 100 次，每分钟 10 次 |

### 6.2 成本控制

| 措施 | 说明 |
|------|------|
| 模型选择 | 简单查询用 GPT-4o-mini / Claude Haiku，复杂分析用 GPT-4o / Claude Sonnet |
| Token 优化 | System Prompt 精简、历史只保留 10 条、Function 描述精炼 |
| 缓存 | 相同问题 5 分钟内缓存 |
| 预算告警 | 日/月 Token 消耗统计，超预算自动降级 |
| 配置化 | 所有参数放 `application.yml` |

### 6.3 配置

```yaml
ai:
  enabled: true
  llm:
    provider: openai
    api-key: ${AI_API_KEY}
    model: gpt-4o-mini
    model-complex: gpt-4o
    max-tokens: 2048
    temperature: 0.3
  rate-limit:
    daily-per-user: 100
    minute-per-user: 10
  session:
    max-per-user: 10
    max-history: 20
    expire-hours: 24
  cache:
    enabled: true
    ttl-minutes: 5
```

---

## 7. 数据库设计

### 7.1 新增表

```sql
-- AI对话会话表
CREATE TABLE ai_chat_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(100) COMMENT '会话标题（自动从首条消息生成）',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_updated_at (updated_at)
) COMMENT 'AI对话会话';

-- AI对话消息表
CREATE TABLE ai_chat_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL COMMENT 'user/assistant/system',
    content TEXT NOT NULL COMMENT '消息内容',
    function_calls JSON COMMENT '记录调用的Function列表',
    tokens_used INT COMMENT '消耗的Token数',
    model VARCHAR(50) COMMENT '使用的模型',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_session_id (session_id),
    INDEX idx_created_at (created_at)
) COMMENT 'AI对话消息';
```

---

## 8. 未来扩展路线图

```
Phase 1 (MVP)                Phase 2                    Phase 3
─────────────                ─────────                  ─────────
智能数据分析                  智能招商辅助                 自然语言操作
├── 15-20个查询Function      ├── 招商推荐Function         ├── 业务操作Function
├── 侧边栏对话               ├── 商户画像分析              ├── 审批流程触发
├── SSE流式输出              ├── 流失风险预测              ├── 表单自动填充
└── 数据卡片渲染             └── 品牌匹配建议              └── 工单创建/派发

                             Phase 4                    Phase 5
                             ─────────                  ─────────
                             智能预警/建议               消费者端
                             ├── 定时分析任务            ├── 微信小程序接入
                             ├── 异常检测引擎            ├── 智能导购
                             ├── 主动推送通知            ├── 停车指引
                             └── 复用通知系统            └── 优惠券推荐
```

### 架构扩展支持

| 扩展方向 | 需要做的 | 不需要改的 |
|---------|---------|-----------|
| 新增 Function | 注册新 `AiFunction` 实现类 | Service 层、Controller、前端 |
| 切换 LLM | 实现 `LlmClient` 新实现 | Function、Prompt、前端 |
| 添加数据卡片类型 | 新增 Vue 卡片组件 | 后端、API |
| 预警推送 | 新增定时任务 + 调用 AI | 通知系统、会话管理 |
| 小程序接入 | 复用后端 API，新前端 | 后端全复用 |

---

## 9. 技术依赖（新增）

| 依赖 | 用途 | 版本建议 |
|------|------|---------|
| OkHttp / HttpClient | 调用 LLM API | 已有 |
| Jackson | JSON 处理 | 已有 |
| Redis | 会话缓存 | 已有 |
| marked.js | 前端 Markdown 渲染 | ^9.0 |
| highlight.js | 代码高亮 | ^11.0 |

**注意**: 不引入额外重型框架（如 LangChain4j），保持轻量。LLM 交互直接用 HTTP 客户端调用 OpenAI 兼容 API，降低复杂度和依赖风险。
