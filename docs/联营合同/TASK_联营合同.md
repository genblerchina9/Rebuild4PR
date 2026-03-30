# 联营合同功能模块 - 任务拆解文档

> 版本: v1.0
> 日期: 2026-03-28
> 基于设计文档: DESIGN_联营合同.md

---

## 任务依赖图

```mermaid
flowchart TB
    subgraph Phase1["阶段一：基础设施"]
        T1[T1-数据库表创建]
        T2[T2-后端实体类]
    end

    subgraph Phase2["阶段二：核心数据层"]
        T3[T3-Mapper接口与XML]
        T4[T4-合同基础Service]
    end

    subgraph Phase3["阶段三：业务逻辑层"]
        T5[T5-保底分解Service]
        T6[T6-扣率设置Service]
        T7[T7-费用管理Service]
        T8[T8-分成计算器]
    end

    subgraph Phase4["阶段四：接口层"]
        T9[T9-合同Controller]
        T10[T10-结算单Service]
        T11[T11-结算单Controller]
    end

    subgraph Phase5["阶段五：前端实现"]
        T12[T12-前端API封装]
        T13[T13-合同列表页]
        T14[T14-合同表单-基本信息]
        T15[T15-合同表单-结算标准Tab]
        T16[T16-合同表单-收费信息Tab]
        T17[T17-结算单列表页]
        T18[T18-结算单详情页]
    end

    subgraph Phase6["阶段六：集成测试"]
        T19[T19-合同创建流程测试]
        T20[T20-结算计算流程测试]
    end

    T1 --> T2
    T2 --> T3
    T3 --> T4
    T4 --> T5
    T4 --> T6
    T4 --> T7
    T5 --> T8
    T6 --> T8
    T8 --> T9
    T4 --> T9
    T7 --> T9
    T4 --> T10
    T8 --> T10
    T10 --> T11
    T9 --> T12
    T11 --> T12
    T12 --> T13
    T12 --> T14
    T12 --> T15
    T12 --> T16
    T12 --> T17
    T12 --> T18
    T13 --> T19
    T14 --> T19
    T15 --> T19
    T16 --> T19
    T10 --> T20
    T11 --> T20
```

---

## T1 - 数据库表创建

### 输入契约
- CONSENSUS_联营合同.md 中的表结构定义
- 数据库连接配置已就绪

### 输出契约
- 7张数据库表创建完成
- 表结构符合设计文档定义

### 实现约束
- 使用 MySQL 语法
- 主键使用雪花算法（BIGINT）
- 必须添加索引和注释
- 表名前缀：`joint_`

### 任务清单
- [ ] 创建 `joint_contract` 主表
- [ ] 创建 `joint_contract_shop` 合同铺位关联表
- [ ] 创建 `joint_guarantee_period` 保底区段表
- [ ] 创建 `joint_guarantee_monthly` 月度分解表
- [ ] 创建 `joint_commission_rate` 扣率设置表（用户自定义）
- [ ] 创建 `joint_payment_fee` 支付手续费表
- [ ] 创建 `joint_settlement` 结算单表

### 验收标准
- 所有表创建成功
- 索引正确创建
- 字段注释完整

---

## T2 - 后端实体类

### 输入契约
- T1 数据库表已创建
- CONSENSUS_联营合同.md 表结构定义

### 输出契约
- 7个Entity类创建完成
- 位置：`com.mallmanagesystem.joint.entity`

### 实现约束
- 使用 Lombok 注解
- 继承 MyBatis-Plus 注解
- 主键使用 `@TableId(type = IdType.ASSIGN_ID)`
- 逻辑删除使用 `@TableLogic`
- 时间字段使用 `LocalDate` / `LocalDateTime`

### 任务清单
- [ ] `JointContract.java` - 联营合同主表
- [ ] `JointContractShop.java` - 合同铺位关联
- [ ] `JointGuaranteePeriod.java` - 保底区段
- [ ] `JointGuaranteeMonthly.java` - 月度分解
- [ ] `JointCommissionRate.java` - 扣率设置
- [ ] `JointPaymentFee.java` - 支付手续费
- [ ] `JointSettlement.java` - 结算单

### 验收标准
- 所有字段与数据库一一对应
- 编译无错误

---

## T3 - Mapper接口与XML

### 输入契约
- T2 实体类已创建

### 输出契约
- 7个Mapper接口 + XML文件
- 位置：`com.mallmanagesystem.joint.mapper`

### 实现约束
- 继承 `BaseMapper<Entity>`
- XML放在 `resources/mapper/joint/`
- 复杂查询写在XML中

### 任务清单
- [ ] `JointContractMapper.java` + XML
- [ ] `JointContractShopMapper.java` + XML
- [ ] `JointGuaranteePeriodMapper.java` + XML
- [ ] `JointGuaranteeMonthlyMapper.java` + XML
- [ ] `JointCommissionRateMapper.java` + XML
- [ ] `JointPaymentFeeMapper.java` + XML
- [ ] `JointSettlementMapper.java` + XML

### 验收标准
- 基础CRUD可用
- XML文件格式正确

---

## T4 - 合同基础Service

### 输入契约
- T3 Mapper已创建
- 现有项目Service模式参考

### 输出契约
- `JointContractService.java` 接口
- `JointContractServiceImpl.java` 实现
- 位置：`com.mallmanagesystem.joint.service`

### 实现约束
- 继承 `IService<Entity>` / `ServiceImpl<Mapper, Entity>`
- 使用 `@Service` + `@RequiredArgsConstructor`
- 分页返回 `PageResult<T>`

### 功能点
- [ ] 分页查询合同列表
- [ ] 创建合同（基础信息）
- [ ] 更新合同
- [ ] 删除合同（草稿状态）
- [ ] 获取合同详情
- [ ] 提交审批
- [ ] 续签/变更/终止

### 验收标准
- 基础CRUD接口可调用
- 分页查询正常返回

---

## T5 - 保底分解Service

### 输入契约
- T4 合同基础Service已完成

### 输出契约
- 保底区段CRUD
- 月度分解生成逻辑

### 功能点
- [ ] 保存保底区段（按年度）
- [ ] 生成月度分解（12个月平均或自定义）
- [ ] 获取月度分解列表
- [ ] 区间清算/累计清算标记

### 实现约束
- 动态列：根据档数设置生成对应列
- 月度分解自动计算年累计

### 验收标准
- 年度数据可正确分解到月度
- 区间清算逻辑正确

---

## T6 - 扣率设置Service

### 输入契约
- T4 合同基础Service已完成

### 输出契约
- 扣率设置CRUD

### 功能点
- [ ] 保存扣率设置（支持多扣率名称）
- [ ] 获取扣率设置列表
- [ ] 按扣率名称分组
- [ ] 按适用阶段筛选

### 实现约束
- 扣率名称用户自定义（如：扣率1-主品牌）
- 适用阶段格式：`第1年 (2024-01-01~2024-12-31)`
- 阶梯金额格式：`≤50万`、`>50万`、`全额`

### 验收标准
- 支持同一扣率多阶梯
- 阶段筛选正确

---

## T7 - 费用管理Service

### 输入契约
- T4 合同基础Service已完成

### 输出契约
- 费用项目CRUD
- 支付手续费CRUD

### 功能点
- [ ] 保存费用项目（推广费、POS费等）
- [ ] 获取费用项目列表
- [ ] 保存支付手续费配置
- [ ] 获取支付手续费列表

### 实现约束
- 费用项目关联保证金模块（复用）

### 验收标准
- 费用项目可正常保存和查询

---

## T8 - 分成计算器

### 输入契约
- T5 保底数据
- T6 扣率设置

### 输出契约
- `JointCommissionCalculator.java`
- 位置：`com.mallmanagesystem.joint.calculator`

### 功能点
- [ ] 扣率匹配算法（按阶段、按销售额）
- [ ] 阶梯扣率解析（≤50万、>50万）
- [ ] 分成计算（纯扣率/保底模式）
- [ ] 达标判断

### 实现约束
- 金额精度：2位小数
- 使用 `RoundingMode.HALF_UP`

### 验收标准
- 计算结果符合业务规则
- 边界值测试通过

---

## T9 - 合同Controller

### 输入契约
- T4-T7 Service层已完成
- 现有Controller模式参考

### 输出契约
- `JointContractController.java`
- 位置：`com.mallmanagesystem.joint.controller`

### 实现约束
- 使用 `@RestController` + `@RequestMapping`
- 权限注解 `@PreAuthorize`
- 操作日志 `@Log`
- 统一返回 `Result<T>`

### 接口清单
- [ ] `GET /api/joint-contract/page` - 分页查询
- [ ] `GET /api/joint-contract/{id}` - 获取详情
- [ ] `POST /api/joint-contract/create` - 创建
- [ ] `PUT /api/joint-contract/update` - 更新
- [ ] `DELETE /api/joint-contract/{id}` - 删除
- [ ] `POST /api/joint-contract/{id}/submit` - 提交审批
- [ ] `GET /api/joint-contract/{id}/periods` - 获取保底区段
- [ ] `POST /api/joint-contract/{id}/periods` - 保存保底区段
- [ ] `POST /api/joint-contract/{id}/generate-monthly` - 生成月度分解
- [ ] `GET /api/joint-contract/{id}/monthly` - 获取月度分解
- [ ] `GET /api/joint-contract/{id}/rates` - 获取扣率设置
- [ ] `POST /api/joint-contract/{id}/rates` - 保存扣率设置
- [ ] `GET /api/joint-contract/{id}/payment-fees` - 获取支付手续费
- [ ] `POST /api/joint-contract/{id}/payment-fees` - 保存支付手续费

### 验收标准
- Swagger文档生成正确
- 权限控制生效

---

## T10 - 结算单Service

### 输入契约
- T8 分成计算器已完成
- 销售数据服务

### 输出契约
- `JointSettlementService.java`
- `JointSettlementServiceImpl.java`

### 功能点
- [ ] 生成月度结算单
- [ ] 获取结算单详情
- [ ] 确认结算单
- [ ] 执行清算
- [ ] 标记已支付

### 实现约束
- 结算单号格式：`JS + YYYYMM + 序号`
- 支持批量生成

### 验收标准
- 结算单计算结果正确
- 状态流转正确

---

## T11 - 结算单Controller

### 输入契约
- T10 结算单Service已完成

### 输出契约
- `JointSettlementController.java`

### 接口清单
- [ ] `GET /api/joint-settlement/page` - 分页查询
- [ ] `GET /api/joint-settlement/{id}` - 获取详情
- [ ] `POST /api/joint-settlement/generate` - 生成月度结算单
- [ ] `POST /api/joint-settlement/{id}/confirm` - 确认
- [ ] `POST /api/joint-settlement/{id}/settle` - 执行清算
- [ ] `POST /api/joint-settlement/{id}/pay` - 标记已支付

### 验收标准
- 接口可正常调用

---

## T12 - 前端API封装

### 输入契约
- T9、T11 Controller接口定义

### 输出契约
- `api/joint/contract.js`
- `api/joint/settlement.js`

### 实现约束
- 使用项目现有request封装
- 返回Promise

### 任务清单
- [ ] 合同API封装
- [ ] 结算单API封装

### 验收标准
- API可正常调用后端

---

## T13 - 合同列表页

### 输入契约
- T12 前端API
- UI原型：合同列表部分

### 输出契约
- `views/joint/contract/index.vue`

### 功能点
- [ ] 搜索表单（合同编号、商户、铺位、状态）
- [ ] 数据表格（合同列表）
- [ ] 操作按钮（新建、查看、续签、变更、终止）
- [ ] 分页组件

### 实现约束
- 使用 Element Plus 组件
- 遵循项目现有页面风格

### 验收标准
- 列表数据正确显示
- 搜索功能正常

---

## T14 - 合同表单-基本信息Tab

### 输入契约
- T12 前端API
- UI原型：基本信息部分

### 输出契约
- `views/joint/contract/components/BasicInfoTab.vue`

### 功能点
- [ ] 合同基础信息表单
- [ ] 商户选择（关联商户模块）
- [ ] 铺位多选（关联铺位模块）
- [ ] 面积自动汇总
- [ ] 合同期限设置

### 实现约束
- 表单验证规则
- 必填项标记

### 验收标准
- 表单数据可保存
- 验证规则生效

---

## T15 - 合同表单-结算标准Tab

### 输入契约
- T12 前端API
- UI原型：结算标准部分（重点）

### 输出契约
- `views/joint/contract/components/SettlementTab.vue`

### 功能点
- [ ] 结算模式选择（纯扣率/销售保底/毛利保底）
- [ ] 保底档数选择（0-5档）
- [ ] 目标档数选择（0-5档）
- [ ] 时间段分解表格（动态列）
- [ ] 月度分解表格
- [ ] **扣率设置表格**（行内编辑）
  - 扣率名称（用户自定义）
  - 适用阶段（下拉：全部阶段/第1年/第2年...）
  - 阶梯金额（文本输入）
  - 扣率（数字+%）

### 实现约束
- 动态列生成
- 行内直接编辑，不使用弹窗
- 阶段下拉显示具体时间范围

### 验收标准
- 档数变化时表格列动态更新
- 扣率设置可正常保存

---

## T16 - 合同表单-收费信息Tab

### 输入契约
- T12 前端API
- UI原型：收费信息部分

### 输出契约
- `views/joint/contract/components/FeeTab.vue`

### 功能点
- [ ] 保证金列表（关联保证金模块）
- [ ] 费用项目表格
- [ ] 费用项目新增弹窗
- [ ] 支付手续费表格

### 验收标准
- 费用数据可正常保存

---

## T17 - 结算单列表页

### 输入契约
- T12 前端API
- UI原型：结算单列表

### 输出契约
- `views/joint/settlement/index.vue`

### 功能点
- [ ] 搜索表单（结算月份、商户、状态）
- [ ] 数据表格
- [ ] 生成月度结算单按钮
- [ ] 录入销售数据入口

### 验收标准
- 列表数据正确显示

---

## T18 - 结算单详情页

### 输入契约
- T12 前端API
- UI原型：结算单详情

### 输出契约
- `views/joint/settlement/detail.vue`

### 功能点
- [ ] 基本信息（合同、商户、铺位）
- [ ] 销售数据明细表（按支付方式）
- [ ] 分成计算卡片（保底、超额、扣率、应付金额）
- [ ] 操作按钮（确认、支付）

### 验收标准
- 计算结果正确显示

---

## T19 - 合同创建流程测试

### 输入契约
- T9-T16 后端+前端已完成

### 测试场景
- [ ] 创建纯扣率合同
- [ ] 创建销售保底合同
- [ ] 创建毛利保底合同
- [ ] 保底多档（2档保底+2档目标）
- [ ] 扣率多阶梯（≤50万、>50万）
- [ ] 扣率按阶段设置

### 验收标准
- 所有场景端到端通过

---

## T20 - 结算计算流程测试

### 输入契约
- T10-T11 后端已完成

### 测试场景
- [ ] 达成保底的结算计算
- [ ] 未达成保底的结算计算
- [ ] 阶梯扣率应用
- [ ] 支付手续费扣除
- [ ] 区间清算/累计清算

### 验收标准
- 计算结果与预期一致

---

## 任务状态汇总

| 任务ID | 任务名称 | 状态 | 负责人 | 依赖 |
|--------|---------|------|--------|------|
| T1 | 数据库表创建 | ✅ 已完成 | - | - |
| T2 | 后端实体类 | ✅ 已完成 | - | T1 |
| T3 | Mapper接口与XML | ✅ 已完成 | - | T2 |
| T4 | 合同基础Service | ✅ 已完成 | - | T3 |
| T5 | 保底分解Service | ✅ 已完成 | - | T4 |
| T6 | 扣率设置Service | ✅ 已完成 | - | T4 |
| T7 | 费用管理Service | ✅ 已完成 | - | T4 |
| T8 | 分成计算器 | ✅ 已完成 | - | T5, T6 |
| T9 | 合同Controller | ✅ 已完成 | - | T4-T8 |
| T10 | 结算单Service | ✅ 已完成 | - | T4, T8 |
| T11 | 结算单Controller | ✅ 已完成 | - | T10 |
| T12 | 前端API封装 | ✅ 已完成 | - | T9, T11 |
| T13 | 合同列表页 | ✅ 已完成 | - | T12 |
| T14 | 合同表单-基本信息 | ✅ 已完成 | - | T12 |
| T15 | 合同表单-结算标准 | ✅ 已完成 | - | T12 |
| T16 | 合同表单-收费信息 | ✅ 已完成 | - | T12 |
| T17 | 结算单列表页 | ✅ 已完成 | - | T12 |
| T18 | 结算单详情页 | ✅ 已完成 | - | T12 |
| T19 | 合同创建流程测试 | ⏳ 待开始 | - | T13-T16 |
| T20 | 结算计算流程测试 | ⏳ 待开始 | - | T10, T11 |

---

**文档状态**：🚀 后端开发完成，前端开发进行中
