# AI 可调用函数清单（Function Calling Tools）

> 记录当前 AI 助手具备的全部查询能力、覆盖范围与扩展方向。
> 当 AI 对用户的问题给出"不知道"或"无此能力"时，可对照本清单判断是否需要补 Function。

**最后更新**：2026-04-24
**总数**：14 个（全部为只读查询，无写操作）
**架构**：OpenAI Function Calling，`AiFunction` 接口 + Spring `@Component` 自动注册

---

## 架构简述

```
用户自由提问
     ↓
System Prompt（自动注入所有已注册 function 的 name + description）
     ↓
LLM 判断 → 选择 function + 组装参数
     ↓
FunctionExecutor：权限校验 → 执行 → 返回结果
     ↓
LLM 整理结果为自然语言
     ↓
SSE 流式返回前端
```

- 最多连续调用 3 轮（`MAX_FUNCTION_ROUNDS = 3`）
- 每个 function 声明 `getRequiredPermission()`，按当前用户权限过滤
- 全部实现位于 `backend/src/main/java/com/mallmanagesystem/ai/function/impl/`

---

## 🏢 招商（Recruitment / Leasing）— 3 个

### 1. `get_intention_list`
- **能力**：查询招商意向商户列表 + 统计信息
- **参数**：
  - `status`（可选）：`active` 有效 / `following` 跟进中 / `negotiating` 洽谈中 / `confirmed` 已确认 / `all` 全部
- **权限**：`merchant:intention:list`
- **示例问法**：
  - "当前有多少个招商意向？"
  - "正在洽谈中的意向商户有哪些？"

### 2. `get_negotiation_progress`
- **能力**：招商谈判进度汇总：洽谈次数、结果分布、方式分布、跟进情况
- **参数**：
  - `intentionId`（可选）：传了只看该意向的记录
- **权限**：`merchant:negotiation:list`
- **示例问法**：
  - "本月谈判进展如何？"
  - "意向 ID 123 的谈判情况"

### 3. `get_brand_distribution`
- **能力**：品牌分布分析：等级分布、类型分布、合作状态分布
- **参数**：无
- **权限**：`merchant:brand:list`
- **示例问法**：
  - "商场的品牌构成怎么样？"
  - "高端品牌占比多少？"

---

## 📝 合同（Contract）— 1 个

### 4. `get_expiring_contracts`
- **能力**：即将到期合同列表 + 分桶统计
- **参数**：
  - `months`（默认 3）：查询未来 N 个月内到期
- **权限**：`merchant:contract:list`
- **示例问法**：
  - "未来 3 个月有哪些合同到期？"
  - "今年年底前要到期的合同有多少？"

---

## 🏬 资产 / 铺位（Asset）— 3 个

### 5. `get_occupancy_rate`
- **能力**：商场整体出租率：总铺位数、已租数、出租率百分比
- **参数**：
  - `period`（可选）：月份 YYYY-MM
- **权限**：`report:asset:ledger`
- **示例问法**：
  - "当前出租率是多少？"
  - "4 月份的整体出租率"

### 6. `get_floor_occupancy`
- **能力**：各楼层出租率明细：每楼层的总铺位数、已租铺位数、出租率
- **参数**：无
- **权限**：`report:asset:ledger`
- **示例问法**：
  - "各楼层的出租情况怎么样？"
  - "哪一层出租率最低？"

### 7. `get_shop_list`
- **能力**：铺位列表（带状态筛选）
- **参数**：
  - `status`：`vacant` 空铺 / `rented` 已租 / `all` 全部（默认 all）
- **权限**：`asset:shop:list`
- **示例问法**：
  - "有哪些空铺？"
  - "列出所有已租铺位"

---

## 💰 财务（Finance）— 4 个

### 8. `get_overdue_bills`
- **能力**：逾期未付账单列表 + 总金额汇总
- **参数**：
  - `days`（默认 30）：查询逾期 N 天以上的账单
- **权限**：`finance:bill:list`
- **示例问法**：
  - "有哪些账单逾期了？"
  - "逾期超过 60 天的账单有多少？"

### 9. `get_payment_plan`
- **能力**：指定月份应收应付计划汇总 + 账单明细 + 合计金额
- **参数**：
  - `period`（可选）：月份 YYYY-MM，默认当月
- **权限**：`finance:payment:list`
- **示例问法**：
  - "本月应收账单有多少？"
  - "5 月的收款计划"

### 10. `get_rent_collection_rate`
- **能力**：收租率 + 欠租预警 + 逾期分布
- **参数**：
  - `period`（可选）：月份 YYYY-MM
- **权限**：`report:finance:collection`
- **示例问法**：
  - "本月收租率是多少？"
  - "逾期租金分布情况"

### 11. `get_rent_statistics`
- **能力**：租金收入统计：应收总额、已收总额、收缴率、逾期金额
- **参数**：
  - `period`（可选）：月份 YYYY-MM
- **权限**：`report:finance:collection`
- **示例问法**：
  - "本月租金收入情况"
  - "4 月的应收和实收对比"

---

## 📊 运营 / 销售（Operation）— 3 个

### 12. `get_sales_ranking`
- **能力**：商户销售额排行榜，按已审核销售额降序
- **参数**：
  - `period`（可选）：月份 YYYY-MM，默认当月
  - `topN`（默认 10）：排名数量上限（1-100）
- **权限**：`sales:report:list`
- **示例问法**：
  - "本月销售额 TOP 10 商户"
  - "3 月份卖得最好的前 5 家"

### 13. `get_sales_report`
- **能力**：销售额统计数据：各状态上报数量、未上报商户数
- **参数**：
  - `period`（可选）：月份 YYYY-MM
- **权限**：`sales:report:list`
- **示例问法**：
  - "本月销售上报情况"
  - "还有多少商户未上报销售额？"

### 14. `get_work_order_stats`
- **能力**：工单统计：各状态数量、今日新建/完成、超时工单、紧急工单
- **参数**：无
- **权限**：`work:order:list`
- **示例问法**：
  - "当前工单情况"
  - "今天处理了多少工单？"

---

## 📦 覆盖矩阵

| 业务域 | 覆盖程度 | 当前能做 | 当前做不到 |
|-------|---------|---------|-----------|
| **招商** | ✅ 充分 | 意向、谈判、品牌 | — |
| **合同** | ⚠️ 局部 | 到期合同查询 | 续约率、变更统计、终止统计 |
| **资产** | ⚠️ 局部 | 出租率（整体 + 楼层）、铺位列表 | 按业态/分区分组、面积维度、趋势 |
| **财务** | ✅ 充分 | 账单、计划、收租率、租金收入 | 凭证、发票、对账 |
| **运营** | ⚠️ 局部 | 销售、工单 | 能耗、广告、活动、会员、客流 |
| **其他** | ❌ 缺失 | — | KPI 考核、装修/筹备、水电表、任务流、审批流 |

## 三类典型盲区

1. **多维度筛选/分组** — 没有"按业态看出租率"、"按楼宇看空铺"这类灵活切片
2. **趋势 / 对比分析** — 没有"环比/同比"、"过去 N 个月趋势"这类时序对比
3. **写入 / 触发动作** — 全部只读，不能"发送催收"、"生成报表导出"、"下发通知"

---

## 扩展方式速查

### 方式 1：加 Java function（当前主路径）
- 新建 `@Component` 实现 `AiFunction` 接口
- Spring 自动注册，LLM 自动感知
- 需要：写代码 + 编译 + 重启后端

### 方式 2：调系统提示词（不加能力，只调风格）
- 改 `SystemPromptBuilder.java`
- 影响 LLM 回答风格、术语、分段方式

### 方式 3：快捷指令 UI
- 在 `AiQuickCommandService` 里预设 prompt
- 前端 UI 显示为圆角按钮，用户一键发送

### 方式 4：换模型
- 改 `.env` 三个变量：`AI_API_KEY` / `AI_BASE_URL` / `AI_MODEL`
- 代码不动

### 方式 5（规划中）：UI 配置化 SQL Function
- 管理后台配置 name/description/SQL 模板/参数 schema/所需权限
- 动态注册为 `AiFunction`
- 非开发人员可自助扩展
- 适用场景：业务分析师懂 SQL、扩展需求密度高

---

## 关键文件位置

| 文件 | 职责 |
|------|------|
| `backend/src/main/java/com/mallmanagesystem/ai/function/AiFunction.java` | 接口定义 |
| `backend/src/main/java/com/mallmanagesystem/ai/function/FunctionRegistry.java` | 自动注册中心 |
| `backend/src/main/java/com/mallmanagesystem/ai/function/FunctionExecutor.java` | 执行器（含权限校验） |
| `backend/src/main/java/com/mallmanagesystem/ai/function/impl/` | 14 个 function 的实现 |
| `backend/src/main/java/com/mallmanagesystem/ai/prompt/SystemPromptBuilder.java` | System Prompt 构建 |
| `backend/src/main/java/com/mallmanagesystem/ai/service/impl/AiChatServiceImpl.java` | 对话编排 |

---

## 相关配置

```yaml
# backend/src/main/resources/application.yml
ai:
  enabled: true
  llm:
    provider: openai          # OpenAI 兼容协议
    model: ${AI_MODEL}         # 环境变量
    base-url: ${AI_BASE_URL}   # 环境变量
    api-key: ${AI_API_KEY}     # 环境变量
    max-tokens: 2048
    temperature: 0.3
  rate-limit:
    daily-per-user: 100        # 每用户每天最多调用
    minute-per-user: 10
  session:
    max-per-user: 10           # 每用户最多保留 10 个会话
    max-history: 20            # 对话历史窗口
```
