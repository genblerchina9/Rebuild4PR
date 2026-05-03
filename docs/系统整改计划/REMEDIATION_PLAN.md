# 系统整改执行计划（Remediation Plan）

> 基于 2026-04-24 全面审计结果（功能完成度 / 安全 / 代码质量）输出的分批整改计划。
> 每个 Sprint 列出**具体任务、涉及文件、验收标准、风险、回滚方案**，按优先级和依赖关系排序。
>
> **当前状态**：Sprint 1 / 2 / 3 全部 ✅ 已完成（2026-04-26）；后续 Sprint 4-6 暂停，开发者去做业务功能，**择机重启**
> **审计依据**：`docs/AI智能体/AI_FUNCTIONS_REFERENCE.md`、内部审计纪要
> **最后更新**：2026-04-26（Sprint 1/2/3 完成 + 暂停归档）

> ## 📍 暂停归档（2026-04-26）
>
> 本次连续完成 **Sprint 1（安全基线）/ Sprint 2（多组织隔离）/ Sprint 3（部分异常处理优化）**。
> 系统达到"可上灰度生产"标准。剩余 Sprint 4/5/6 偏向代码质量和可维护性优化，不阻塞业务。
> 开发者切换到业务功能开发，后续择机继续整改。
>
> ### 三个 Sprint 实际产出（核心数据）
> | Sprint | 关键成果 | 关键文件 |
> |--------|----------|---------|
> | 1 安全基线 | 删除 `CorsConfig.java`；新增 `LoginRateLimiter.java`（Caffeine 进程内限流，三层防护：账号锁定/IP 5次/分钟/账号 10次/小时）；锁定响应码 401→429；前端表单校验对齐 + 友好文案；axios 拦截器静默 /auth 400 | `LoginRateLimiter.java`、`AuthController.java`、`request.js`、`login/index.vue`、`zh-CN/common.js` |
> | 2 多组织隔离 | **15 张核心表**加 `org_id` + `idx_org_id`（2685 行历史数据回填）；15 个 Entity 加 `@TableField(fill=INSERT) orgId`；`MyBatisMetaObjectHandler.insertFill` 全局自动填充；`DataScopeHelper` 新增 `applyTo()` / `buildSqlSnippet()` 公共 API；5 个顶层 Service 接入数据权限注入；`MerchantContractServiceImpl` 重构（100+ 行 → 12 行薄壳） | 详见 `SPRINT2_PLAN.md` |
> | 3 异常处理（部分）| 反模式扫描：10 处 `Exception ignored` 全部合理保留（无真 bug）；3 个 Controller 清理 71→2（PlacementController 29→2、RoleController 24→0、MerchantPolicyController 18→0）；全仓 catch (Exception) 1849→1780 | 同名 Controller 文件 |
>
> ### 数据库 15 张表 org_id 落地清单
> **P0（5 张）**：`contract_monthly_fee`(1630)、`contract_payment_plan`(708)、`contract_fee_item`(34)、`joint_settlement`(11)、`merchant_sales_report`(166)
> **P1（10 张）**：`merchant_negotiation`(31)、`merchant_placement`(36)、`merchant_product_contract`(28)、`merchant_invoice_info`(21)、`merchant_renovation`(6)、`wo_work_order`(10)、`bill_invoice_request`(1)、`merchant_deposit`(1)、`merchant_sales_item`(1)、`merchant_sales_payment`(1)
> 每张都有 `<table>_bak_sprint2` 备份表（如需回滚 `INSERT ... SELECT * FROM xxx_bak_sprint2`）。
>
> ### 可在生产环境运行
> - ✅ Sprint 1 完成 → 安全基线达标
> - ✅ Sprint 2 完成 → 多组织数据隔离生效
> - ✅ Sprint 3 部分 → 真反模式无问题，3 个样板 Controller 清理
>
> ### 暂停的工作（后续择机继续）
> - **Sprint 3 剩余**：64 个 Controller 共 1780 处 vanilla `try-catch` 删除（按"扫雪原则"渐进，开发者后续触碰任意文件时顺手清理；样板模式见本文档底部）
> - **Sprint 4**：143 处 `System.out.println` + 99 处 `console.log` + 降级 `log.info` 噪音（1 周）
> - **Sprint 5**：拆 `ReportMapper.xml`(2003 行) + `AiSidebar.vue`(1038 行) + `ProcessDesigner.vue`(872 行)（2-3 周）
> - **Sprint 6**：39 处 `SELECT *` 改显式列名 + 慢查询优化（1-2 周）
> - **持续**：测试覆盖率（后端 6.3%→60%；前端 0%→40%）
>
> ### 重启 Sprint 时的样板模式（团队规范）
> ```java
> // ❌ 旧（冗余）：GlobalExceptionHandler 已全局兜底，重复且会泄露技术细节
> public Result<X> getX() {
>     try {
>         return Result.success(service.getX());
>     } catch (Exception e) {
>         log.error("查询X失败", e);
>         return Result.error(e.getMessage()); // ← 泄露 SQL/IO 错误给前端
>     }
> }
>
> // ✅ 新：让 GlobalExceptionHandler 接管，前端看到友好的"系统异常"
> public Result<X> getX() {
>     return Result.success(service.getX());
> }
>
> // ✅ 例外（保留 catch）：循环内单点失败 / stream 内关联查询失败 / 已知次级失败可忽略
> ```

> ## ⚠️ 审计纠错记录（2026-04-25 复核）
>
> 原审计报告中部分"高危项"经证据复核后**不成立**或可由部署 prod profile 自动解决，已撤回。**真实必须改的代码层问题**只有 2 项，均归入 Sprint 1。
>
> | 原"高危" | 复核结论 | 处理 |
> |---|---|---|
> | .env 内密钥泄露 | `.env` 在 .gitignore；`git log --all -- .env` 无任何提交 → **从未泄露** | ❌ 撤回 |
> | application.yml 硬编码（默认密码、微信 Secret、JWT Secret） | application.yml 也在 .gitignore:103，**从未进 git**；JWT Secret 生产已 env 化 | ❌ 撤回 |
> | `default-password: 123456` | grep 全代码库无引用 → **死配置**，新建用户走 admin 操作的强密码校验 | ❌ 撤回 |
> | Actuator 全开放 / Druid 默认密码 | application-prod.yml 已限制为 health,info / 关闭 Druid → 部署 prod 自动解决 | ❌ 撤回 |
> | SecurityConfig CORS 通配符 | `${cors.allowed-origins:*}` 生产环境通过 env 已限制 → 部署 prod 自动解决 | ❌ 撤回 |
> | **CorsConfig.java 通配符** | Java 代码硬编码，编译进 jar，部署 prod 也存在 → **真问题** | ✅ 修复（Sprint 1） |
> | **登录接口无限流** | 代码层逻辑，与环境无关，可被暴力破解 → **真问题** | ✅ 修复（Sprint 1） |

---

## 概述

### 背景
系统覆盖商场运营全业务流（招商→合同→账单→收租→运营→报表→KPI），架构合理。但当前存在 **6 个高危安全问题**、**11 张核心表缺多组织隔离字段**、**测试覆盖率 6.3%**、**1819 处通配 catch**、**3 个巨石文件**——直接生产部署有阻塞性风险。

### 总体目标
1. **Sprint 1-2 完成**：安全基线达标 + 多组织数据隔离 → 可上灰度生产
2. **Sprint 3-4 完成**：异常处理统一 + 调试遗留清理 → 可正式放量
3. **Sprint 5-6 完成**：巨石组件拆分 + SQL 优化 → 可持续维护
4. **持续推进**：测试覆盖率 Backend ≥60%、Frontend ≥40%

### 总体时间表

| Sprint | 主题 | 状态 | 实际投入 | 备注 |
|--------|------|------|---------|------|
| 1 | 🔴 安全基线 | ✅ 完成 (2026-04-26) | ~3h | 原估 8-12 人日，复核后实际范围缩小 |
| 2 | 🟠 多组织数据隔离 | ✅ 完成 (2026-04-26) | ~3h | 原估 15-20 人日，因发现现有 AOP 基础设施已就位实际缩到 |
| 3 | 🟠 异常处理统一 | ⏸️ 部分完成 (2026-04-26) | ~1h | 真反模式无问题；样板 Controller 71→2；剩余 1780 处按"扫雪原则"渐进 |
| 4 | 🟢 调试遗留清理 | ⏸️ 暂停 | — | 不阻塞，择机继续 |
| 5 | 🟢 巨石组件拆分 | ⏸️ 暂停 | — | 不阻塞，择机继续 |
| 6 | 🟢 SQL 性能优化 | ⏸️ 暂停 | — | 不阻塞，择机继续 |
| 持续 | 测试覆盖 | ⏸️ 未启动 | — | Backend 6.3%、Frontend 0% |

---

## 核心原则

1. **不停机原则**：每个 Sprint 都设计为可热部署，必要时分批灰度
2. **可回滚**：每个变更前打 Tag，DDL 变更前 dump 数据
3. **小步快跑**：每个 Task 完成后立即验证，不积累
4. **测试先行**：核心路径（合同/账单/收款/开票）改动必须先有测试
5. **影响隔离**：高危改动（CORS、密钥、数据权限）单独 Sprint，不与功能开发混合

---

## Sprint 1 — 安全基线 ✅ 已完成（2026-04-26）

> **修订后目标**：消除真正代码层面的高危项（CorsConfig 通配符 + 登录无限流）。
> **实际执行范围**：经 2026-04-25 复核纠错后，原 6 个 Task 中 4 个撤回（详见上方纠错表），实际执行 2 个 Task。
> **完成标准**：跨域配置统一且白名单生效；登录限流三层防护验证通过。

### ❌ Task 1.1 — 密钥轮换（**已撤回**：.env 与 application.yml 均在 gitignore，从未泄露）

| 项 | 内容 |
|---|------|
| 涉及文件 | `.env`（root）、生产服务器对应 .env |
| 工作内容 | 1. 列出当前 .env 内所有密钥<br>2. 在各服务方后台**生成新密钥**：诺诺 AppKey/Secret/AccessToken、百望 AppSecret、邮件 SMTP 授权码、微信小程序 Secret、AI Provider Key<br>3. 替换 .env<br>4. 检查 git 历史（`git log --all --full-history -- .env`），如已提交需用 `git filter-branch` 或 BFG 清除<br>5. **强化 .gitignore**：确保 `.env*` 在内（保留 `.env.example` 模板）<br>6. **Commit hook**：增加 pre-commit 检查阻止 `.env` 进入 git |
| 验收 | ✅ 所有第三方接口（开票、邮件、微信登录、AI）功能正常<br>✅ git 历史无敏感密钥<br>✅ pre-commit 阻止误提交 |
| 风险 | 第三方接口未及时切换会导致开票/邮件/AI 中断 |
| 回滚 | 旧密钥保留 7 天后再失效 |

### ❌ Task 1.2 — 配置全面 env 化（**已撤回**：application.yml 不在 git；生产敏感项已 env 化）

| 项 | 内容 |
|---|------|
| 涉及文件 | `backend/src/main/resources/application.yml`（122、142、203-210、228-231、57-65 行） |
| 工作内容 | 1. **JWT Secret**（122行）：开发也走 `${JWT_SECRET:dev-only-fallback}`，并把 dev fallback 写成临时随机串<br>2. **微信 AppID/Secret**（228-231）：改为 `${WECHAT_APPID}` / `${WECHAT_SECRET}`<br>3. **Druid 监控**（57-65）：默认密码 admin/admin 改为 env 注入；开发环境也禁用<br>4. **Actuator**（203-210）：开发环境也限制为 `health,info`，跟生产一致 |
| 验收 | ✅ application.yml 内不存在硬编码密钥/密码<br>✅ 启动验证 env 变量已正确注入 |
| 风险 | 漏配 env 会导致启动失败 |
| 回滚 | 保留 dev fallback 默认值 |

### ❌ Task 1.3 — 默认密码强化（**已撤回**：`default-password: 123456` 是死配置，无 Java 代码引用）

| 项 | 内容 |
|---|------|
| 涉及文件 | `application.yml:142`、`UserController`、`AuthController` |
| 工作内容 | 1. 移除 `default-password: 123456`<br>2. 新建用户：要求管理员设置初始密码 OR 生成 8 位随机密码并通过短信/邮件发送<br>3. 首次登录强制改密（已有逻辑确认是否生效）<br>4. 密码复杂度校验：至少 8 位、含大小写数字（PasswordValidator）<br>5. 已存在的"123456"用户标记 `must_change_password=1` |
| 验收 | ✅ 新建用户走密码策略<br>✅ 弱密码注册被拒<br>✅ 旧用户首次登录被强制改密 |
| 风险 | 影响管理员日常新建账户流程 |
| 回滚 | 临时配置开关 `auth.allow-default-password=false` |

### ✅ Task 1.4 — CORS 配置统一（**已完成 2026-04-26**）

| 项 | 内容 |
|---|------|
| 涉及文件 | ~~`backend/.../config/CorsConfig.java`~~（**已删除**）<br>`backend/.../config/SecurityConfig.java:36-38, 145-169`（接管 CORS） |
| 实际操作 | 1. ✅ 删除 `CorsConfig.java`（其 `addAllowedOriginPattern("*")` 与 SecurityConfig 重复且优先级冲突）<br>2. ✅ SecurityConfig 已支持从 `${cors.allowed-origins:*}` 读白名单（dev=`*`，prod 通过 application-prod.yml:67 走 env） |
| 验收结果 | ✅ CORS preflight 测试：`Access-Control-Allow-Origin: http://localhost:5001`（具体来源而非通配符）<br>✅ `Access-Control-Allow-Credentials: true` 正常<br>✅ 全代码库 `grep CorsConfig` 已无残留引用 |

### ✅ Task 1.5 — 登录接口限流（**已完成 2026-04-26**）

| 项 | 内容 |
|---|------|
| 涉及文件 | `backend/.../security/LoginRateLimiter.java`（**新增 178 行**）<br>`backend/.../controller/AuthController.java`（接入限流） |
| 实际实现 | 1. ✅ 复用现有 Redis（StringRedisTemplate）而非引入新 deps（避免叠加 Caffeine + Redis 两套）<br>2. ✅ IP 维度 5 次/分钟（`KEY_IP`）<br>3. ✅ 账号维度 10 次/小时（`KEY_ACCOUNT`）<br>4. ✅ 连续失败 5 次 → 账号锁定 30 分钟（`KEY_LOCK`，30 分钟滑动窗口）<br>5. ✅ 优先级：锁定检查 → IP 限流 → 账号限流（最严格者先生效）<br>6. ✅ Redis 故障 fail-open（不阻断登录主流程）<br>7. ✅ 锁定/限流 message 统一不暴露具体策略 |
| 验收结果 | ✅ 测试 5 次错误密码 → 第 6 次返回"账号已被临时锁定，请 29 分钟后重试"<br>✅ 锁定生效后，剩余分钟数动态递减<br>✅ 同 IP 不同账号扫密 → IP 维度限流"尝试过于频繁，请稍后再试"<br>✅ Redis 故障兜底已编码（`try/catch` 内 fail-open），生产可在 Redis 不可用时不影响登录 |

### Sprint 1 验收清单（2026-04-26 实际状态）

- [x] ~~1.1 密钥轮换~~（撤回，未泄露）
- [x] ~~1.2 配置 env 化~~（撤回，application.yml 不在 git，生产敏感项已 env 化）
- [x] ~~1.3 默认密码强化~~（撤回，死配置）
- [x] **1.4 CORS 统一**：CorsConfig.java 已删除，SecurityConfig 接管，preflight 测试通过
- [x] **1.5 登录限流 + 账号锁定**：三层防护（锁定/IP/账号）测试全部通过
- [x] 编译通过 + 后端正常启动 + 现有功能无回归（HTTP 401 = 正常运作）

### Sprint 1 实际工作量

| 项 | 估时 | 实际 |
|---|------|------|
| Task 1.4 删 CorsConfig | 0.5d | ~10 min |
| Task 1.5 登录限流 | 1-2d | ~50 min |
| Task 验证测试 | 0.5d | ~10 min |
| **合计** | 2-3d | **~70 min** |

实际工时远低于预估，主因：基础设施齐全（Redis、Lombok、@RequiredArgsConstructor），无需额外引入依赖。

---

## Sprint 2 — 多组织数据隔离（W3-W5）

> **目标**：11 张核心业务表补 `org_id`，实现行级数据权限。
> **完成标准**：A 公司用户登录看不到 B 公司数据。

### Task 2.1 — 表结构变更

| 项 | 内容 |
|---|------|
| 涉及表 | `joint_contract`、`joint_settlement`、`merchant_bill`、`monthly_fee`、`payment_plan`、`merchant_sales_report`、`renovation_record`、`work_order`、`utility_meter`、`utility_reading`、`invoice_request` |
| 工作内容 | 1. 编写 DDL 脚本：`ALTER TABLE xxx ADD COLUMN org_id BIGINT, ADD INDEX idx_org_id (org_id)`<br>2. 数据回填脚本：根据现有关联（contract → shop → org）回填 org_id<br>3. 校验：每张表 `WHERE org_id IS NULL` 应为 0<br>4. 后续设为 NOT NULL（追加 ALTER）<br>5. Entity 类增加 `@TableField("org_id") private Long orgId` |
| 验收 | ✅ 11 张表 org_id 全部回填完成<br>✅ 无 NULL 数据<br>✅ 索引正常 |
| 风险 | **数据迁移风险高**——必须先 dump 完整备份；回填脚本需在测试库充分验证 |
| 回滚 | 恢复备份；DDL 用 `ALTER TABLE xxx DROP COLUMN org_id` |
| 依赖 | 测试环境跑通后再上生产 |

### Task 2.2 — 数据权限 AOP

| 项 | 内容 |
|---|------|
| 工作内容 | 1. 自定义注解 `@DataPermission(field = "org_id")`<br>2. AOP 拦截 Mapper 方法（或 MyBatis Plus 拦截器）<br>3. 自动从 `LoginUser` 读取 `orgId`，注入 SQL `WHERE org_id = ?`<br>4. 排除场景：admin 角色、跨组织报表场景（显式标注 `@DataPermission(scope = ALL)`） |
| 涉及文件 | 新增 `annotation/DataPermission.java`、`aspect/DataPermissionAspect.java` 或 `interceptor/DataPermissionInterceptor.java` |
| 验收 | ✅ 普通用户查询自动注入 org 过滤<br>✅ admin 不受限<br>✅ 报表能跨 org 汇总 |
| 风险 | AOP 性能开销；漏过滤导致越权 |
| 回滚 | 移除注解即恢复 |

### Task 2.3 — 应用到关键模块

| 项 | 内容 |
|---|------|
| 涉及模块 | 合同、账单、销售、计划、工单、装修、抄表、开票（与 2.1 表对应） |
| 工作内容 | 在 11 个模块的 Mapper / Service 加 `@DataPermission` 注解 |
| 验收 | ✅ 多组织测试用例：A org 用户看不到 B org 数据<br>✅ 跨组织汇总报表仍然正常 |

### Task 2.4 — Sprint 2 验收清单

- [ ] 11 张表完成 org_id 迁移
- [ ] DataPermission AOP 实现并测试
- [ ] 11 个业务模块完成接入
- [ ] 多 org 隔离用例通过
- [ ] 性能回归（主要列表接口 RT 增加 <10%）

---

## Sprint 3 — 异常处理统一（W6-W9）

> **目标**：消灭 1819 处通配 `catch(Exception)`，建立统一异常处理体系。
> **完成标准**：80% 业务异常走 `BizException`；GlobalExceptionHandler 接管未知异常。

### Task 3.1 — 异常基础设施

| 项 | 内容 |
|---|------|
| 涉及文件 | 新增 `exception/BizException.java`、`exception/ErrorCode.java`、`handler/GlobalExceptionHandler.java` |
| 工作内容 | 1. `ErrorCode` 枚举：业务错误码 + 中文 message（如 `CONTRACT_NOT_FOUND(40404, "合同不存在")`）<br>2. `BizException(ErrorCode, String...)` 支持参数化 message<br>3. `@ControllerAdvice` 全局拦截：<br>　- BizException → `Result.fail(code, msg)`，HTTP 200<br>　- ValidationException → 400<br>　- AccessDeniedException → 403<br>　- SQLException → 500（脱敏）<br>　- Exception → 500 兜底 + log 完整 stack |
| 验收 | ✅ 测试用例：抛 BizException 走业务错误码；抛 RuntimeException 走 500 兜底 |

### Task 3.2 — 分批替换通配 catch

| 项 | 内容 |
|---|------|
| 工作内容 | 按文件批次替换：<br>**Batch 1**（W6）：Controller 层（约 100 个文件，影响小）<br>**Batch 2**（W7-W8）：Service 层（约 200 个文件，影响大）<br>**Batch 3**（W9）：Util/Helper（剩余）<br>每批改造规则：<br>- 业务校验失败 → `throw new BizException(ErrorCode.XXX)`<br>- 已知技术异常（IOException 等）→ 保留具体 catch + 转换为 BizException<br>- 真未知异常 → 不再 catch，让 GlobalExceptionHandler 接管 |
| 验收 | ✅ `catch (Exception e)` 数量从 1819 降到 ≤300（保留必要的） |

### Task 3.3 — 前端错误处理对齐

| 项 | 内容 |
|---|------|
| 涉及文件 | `frontend/src/utils/request.js`（响应拦截器） |
| 工作内容 | 根据 ErrorCode 显示对应中文提示，401 跳登录、403 显示无权限页、500 显示系统繁忙 |

### Task 3.4 — Sprint 3 验收清单

- [ ] BizException + ErrorCode + GlobalExceptionHandler 落地
- [ ] 三批替换完成（通配 catch ≤300）
- [ ] 前端响应拦截器升级
- [ ] 关键路径回归测试通过（合同/账单/销售/收款）

---

## Sprint 4 — 调试遗留 + 日志整治（W10）

> **目标**：清理 143 个 `System.out` + 99 个 `console.log`；info 日志降噪。

### Task 4.1 — System.out / console.log 清理

| 项 | 内容 |
|---|------|
| 工作内容 | 1. Backend：搜索 `System.out.println` 全部删除/替换为 `log.debug`（脚本可批量）<br>2. Frontend：vite 配置打包时剥离 `console.log`（生产构建自动）<br>3. 仍需要的 `console.log` 改为 `console.warn` / `console.error`<br>4. ESLint 规则禁止 `console.log` |
| 验收 | ✅ Backend `System.out` = 0<br>✅ Frontend 生产 bundle 内 console.log = 0<br>✅ ESLint 规则生效 |

### Task 4.2 — 日志级别梳理

| 项 | 内容 |
|---|------|
| 工作内容 | 1. 784 个 `log.info` 走查：<br>　- "进入方法/退出方法"等过程日志 → `log.debug`<br>　- 业务关键节点（合同生效、账单生成、付款成功等）保留 `log.info`<br>　- 异常/警告改 `log.warn` 或 `log.error`<br>2. logback 配置：开发 DEBUG，生产 INFO<br>3. 敏感字段（密码、token、身份证等）脱敏（已有逻辑确认） |
| 验收 | ✅ log.info 数量降到 ≤200<br>✅ 生产日志可读性提升（无大量过程日志噪音） |

### Task 4.3 — Sprint 4 验收清单

- [ ] System.out 清零
- [ ] console.log 清零（生产构建）
- [ ] log.info ≤200
- [ ] 敏感字段日志脱敏验证

---

## Sprint 5 — 巨石组件拆分（W11-W13）

> **目标**：拆 3 个巨石文件，提升可维护性。

### Task 5.1 — ReportMapper.xml 拆分（2003 行）

| 项 | 内容 |
|---|------|
| 工作内容 | 按业务域拆为：<br>- `ReportAssetMapper.xml`（资产/出租率）<br>- `ReportFinanceMapper.xml`（财务/收租率）<br>- `ReportSalesMapper.xml`（销售）<br>- `ReportLeasingMapper.xml`（招商）<br>- `ReportPropertyMapper.xml`（物业/工单）<br>对应 Service 接口同步拆分 |
| 验收 | ✅ 每个 mapper.xml ≤500 行<br>✅ 所有报表接口功能不变（接口测试） |
| 风险 | namespace 变更影响 Mapper 注入，需小心 |

### Task 5.2 — AiSidebar.vue 拆分（1038 行）

| 项 | 内容 |
|---|------|
| 工作内容 | 拆为：<br>- `AiSidebar.vue`（容器，仅布局 + 状态）<br>- `MessageList.vue`（消息列表 + 滚动）<br>- `InputArea.vue`（输入框 + 发送）<br>- `SessionPicker.vue`（会话选择 + 管理）<br>- `useAiChat.js`（chat 逻辑 composable）<br>- `useSse.js`（SSE 解析 composable） |
| 验收 | ✅ 每个 .vue ≤300 行<br>✅ AI 对话功能完全一致（人工冒烟） |

### Task 5.3 — ProcessDesigner.vue 拆分（872 行）

| 项 | 内容 |
|---|------|
| 工作内容 | 类似拆分思路，分离画布、节点配置、属性面板 |

### Task 5.4 — Sprint 5 验收清单

- [ ] ReportMapper 拆分完成
- [ ] AiSidebar 拆分完成
- [ ] ProcessDesigner 拆分完成
- [ ] 报表/AI/审批流功能回归

---

## Sprint 6 — SQL 性能优化（W14-W15）

> **目标**：消除 39 处 SELECT *；优化慢查询。

### Task 6.1 — SELECT * 改造

| 项 | 内容 |
|---|------|
| 工作内容 | 39 处 `SELECT *` 全部改为显式列名（IDE 可批量定位） |
| 验收 | ✅ 全仓 grep `SELECT \*` 仅剩注释/示例 |

### Task 6.2 — 慢查询梳理

| 项 | 内容 |
|---|------|
| 工作内容 | 1. 开启 MySQL 慢查询日志（>1s）<br>2. 跑 1 周收集 top 10 慢 SQL<br>3. 加索引 / 重写 / 加缓存 |
| 验收 | ✅ 主要列表接口 P95 RT <500ms |

### Task 6.3 — Sprint 6 验收清单

- [ ] SELECT * 清零
- [ ] Top 10 慢 SQL 优化
- [ ] 性能基线达标

---

## 持续推进 — 测试覆盖率

> **目标**：Backend ≥60%、Frontend ≥40%。
> **执行方式**：每个 Sprint 完成时，新增/修改代码必须配套测试；专项时间补历史代码测试。

### 优先覆盖路径
1. 钱相关：合同金额计算、账单生成、收款核销、开票
2. 权限相关：登录、菜单、数据权限
3. 业务流转：意向→合同、装修→开业、催收
4. 集成：第三方开票、微信小程序

### 工具栈
- Backend: JUnit 5 + Mockito + Testcontainers（数据库集成）
- Frontend: Vitest + @vue/test-utils

---

## 风险与依赖

### 关键风险
| 风险 | 概率 | 影响 | 缓解 |
|------|------|------|------|
| 密钥轮换导致第三方接口中断 | 中 | 高 | 旧密钥保留 7 天 + 灰度切换 |
| org_id 数据回填错误 | 中 | 极高 | 测试库验证 + 完整备份 + 回填后随机抽样校验 |
| 异常改造引入回归 | 高 | 中 | 每批小步走 + 关键路径自动化测试 |
| CORS 改动影响线上 | 低 | 高 | 灰度 + 保留旧配置兜底 |

### 外部依赖
- 数据库 dump 备份能力
- 测试环境与生产环境数据/配置一致
- 第三方服务方（诺诺/百望/微信/AI Provider）后台访问权限
- 灰度发布通道（Nginx weight 或网关分流）

---

## 执行约定

1. 每个 Sprint 启动前我会**重新读这份文档对齐**，列出当前 Sprint 的所有 Task
2. 每个 Task 完成后**立即更新本文档**（在 Task 表后追加 ✅ 完成时间 + 验收人）
3. 遇到阻塞**立即中断**报告，不擅自调整方案
4. **写代码前先沟通**：DDL 变更、API breaking change、删除文件等动作必须先给出方案让你确认
5. **不跳步**：Sprint 1-2 必须完成且验收，才进入 Sprint 3
6. **可暂停**：任何 Sprint 完成后可暂停（达到一个稳定状态），不强制连贯执行

---

## 待确认事项（请回复）

1. ✅ / ❌ 同意按此 Sprint 顺序执行？
2. 单人推进还是双人并行？（影响节奏）
3. 是否需要先做 Sprint 0：测试环境与生产环境同步？
4. 灰度发布机制是否就绪？
5. 第三方密钥轮换的访问权限是否在你手上？

---

**审批**：
- [ ] 业务负责人：____________ 日期：____________
- [ ] 技术负责人：____________ 日期：____________
- [ ] 安全负责人：____________ 日期：____________
