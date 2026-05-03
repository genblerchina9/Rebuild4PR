# CONSENSUS - 资产类型合同统一录入

## 一、需求描述

### 1.1 背景
系统已有6种资产类型（铺位、写字楼、广告位、仓库、车位、共享空间），但当前合同录入仅支持铺位。
需要扩展合同录入功能，使所有资产类型均能通过统一入口录入合同，同时根据资产类型动态调整表单字段。

### 1.2 目标
- **统一录入口径**：一个合同录入页面，根据资产类型动态渲染表单字段
- **租赁合同**：覆盖全部6种资产类型
- **联营合同**：扩展支持铺位 + 共享空间（现有仅支持铺位）
- **合同编号**：按资产类型区分前缀，使用 SysCodeRule 编码规则配置

### 1.3 范围边界
| 包含 | 不包含 |
|------|--------|
| 租赁合同多资产类型录入 | 全新资产类型新增 |
| 联营合同支持共享空间 | 联营合同支持其他资产类型 |
| 合同编号按类型生成前缀 | 历史合同批量刷 assetType |
| 合同列表加资产类型筛选 | 改变现有合同审批流程 |
| 前端动态表单 | 财务结算逻辑变更 |

## 二、技术方案

### 2.1 数据库变更

#### 2.1.1 merchant_contract 表增加字段

```sql
ALTER TABLE merchant_contract ADD COLUMN asset_type VARCHAR(32) COMMENT '资产类型: SHOP/OFFICE_SPACE/ADVERTISING/WAREHOUSE/PARKING/SHARED_SPACE' AFTER asset_ids;
```

#### 2.1.2 joint_contract 表增加字段

```sql
ALTER TABLE joint_contract ADD COLUMN asset_type VARCHAR(32) DEFAULT 'SHOP' COMMENT '资产类型: SHOP/SHARED_SPACE' AFTER merchant_name;
```

#### 2.1.3 新增联营合同共享空间关联表

```sql
CREATE TABLE joint_contract_shared_space (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL COMMENT '联营合同ID',
    shared_space_id BIGINT NOT NULL COMMENT '共享空间ID',
    UNIQUE KEY uk_contract_space (contract_id, shared_space_id)
) COMMENT='联营合同-共享空间关联表';
```

#### 2.1.4 注册合同编码规则（利用已有 SysCodeRule 机制）

```sql
-- 租赁合同编号规则（6种资产类型）
INSERT INTO sys_code_rule (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, separator, date_format, seq_length, reset_cycle, status, is_system)
VALUES
('CONTRACT_SHOP',          '铺位租赁合同编号',   'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-SH', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1),
('CONTRACT_OFFICE_SPACE',  '写字楼租赁合同编号', 'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-OF', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1),
('CONTRACT_ADVERTISING',   '广告位租赁合同编号', 'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-AD', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1),
('CONTRACT_WAREHOUSE',     '仓库租赁合同编号',   'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-WH', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1),
('CONTRACT_PARKING',       '车位租赁合同编号',   'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-PK', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1),
('CONTRACT_SHARED_SPACE',  '共享空间租赁合同编号','CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-SS', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1);

-- 联营合同编号规则（按资产类型区分）
INSERT INTO sys_code_rule (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, separator, date_format, seq_length, reset_cycle, status, is_system)
VALUES
('JOINT_CONTRACT_SHOP',          '铺位联营合同编号',   'CONTRACT', 'AUTO', 'DATE_SEQ', 'JT-SH', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1),
('JOINT_CONTRACT_SHARED_SPACE',  '共享空间联营合同编号','CONTRACT', 'AUTO', 'DATE_SEQ', 'JT-SS', '-', 'yyyyMMdd', 3, 'DAILY', 1, 1);
```

**示例效果：**
- 铺位租赁: `HT-SH-20260424-001`
- 广告位租赁: `HT-AD-20260424-001`
- 铺位联营: `JT-SH-20260424-001`
- 共享空间联营: `JT-SS-20260424-001`

### 2.2 后端变更

#### 2.2.1 MerchantContract 实体增加字段
```java
/** 资产类型: SHOP/OFFICE_SPACE/ADVERTISING/WAREHOUSE/PARKING/SHARED_SPACE */
@TableField("asset_type")
private String assetType;
```

#### 2.2.2 合同编号生成改造
`MerchantContractServiceImpl.generateContractNo()` 改造为：
```java
private String generateContractNo(String assetType) {
    // assetType → ruleCode 映射
    Map<String, String> ruleMap = new HashMap<>();
    ruleMap.put("SHOP", "CONTRACT_SHOP");
    ruleMap.put("OFFICE_SPACE", "CONTRACT_OFFICE_SPACE");
    ruleMap.put("ADVERTISING", "CONTRACT_ADVERTISING");
    ruleMap.put("WAREHOUSE", "CONTRACT_WAREHOUSE");
    ruleMap.put("PARKING", "CONTRACT_PARKING");
    ruleMap.put("SHARED_SPACE", "CONTRACT_SHARED_SPACE");

    String ruleCode = ruleMap.get(assetType);
    if (ruleCode == null) ruleCode = "CONTRACT_SHOP"; // 默认铺位
    return codeRuleService.generateNextCode(ruleCode);
}
```

#### 2.2.3 合同创建接口适配
- 创建时根据 `assetType` 从对应资产表获取资产信息
- 校验 `assetIds` 中的资产必须全部属于同一 `assetType`
- 自动设置 `assetType` 字段

#### 2.2.4 资产类型查询接口
新增通用接口，根据 assetType 返回对应资产的列表（供合同表单选择资产用）：
```java
@GetMapping("/assets-by-type")
public Result<List<AssetOptionVO>> getAssetsByType(@RequestParam String assetType) {
    // 根据 assetType 路由到不同的 mapper 查询
}
```

#### 2.2.5 联营合同变更
- `JointContract` 增加 `assetType` 字段
- 创建时校验关联的资产必须匹配 `assetType`
- 合同编号生成按资产类型区分
- 联营合同共享空间关联通过 `joint_contract_shared_space` 表管理

### 2.3 前端变更

#### 2.3.1 租赁合同表单改造

**表单顶部增加资产类型选择器：**
```
[资产类型] ▼ 铺位 / 写字楼 / 广告位 / 仓库 / 车位 / 共享空间
```

**选择资产类型后动态行为：**
1. 调用 `/merchant/contract/assets-by-type?assetType=SHOP` 加载对应资产列表
2. 根据 `BaseAssetType.policy_field_groups` 配置动态显示/隐藏字段组
3. 已选资产切换类型时清空（防止跨类型关联）

#### 2.3.2 联营合同表单改造

**资产类型选择器仅2个选项：**
```
[资产类型] ▼ 铺位 / 共享空间
```

**选择"共享空间"时：**
- 加载共享空间列表替代铺位列表
- 显示共享空间特有的字段（如 space_type）

#### 2.3.3 合同列表页

两个列表（租赁合同 + 联营合同）均增加：
- 资产类型列显示
- 资产类型筛选下拉框

#### 2.3.4 动态字段组渲染逻辑

基于 `BaseAssetType.policy_field_groups` JSON 配置：
```javascript
const fieldGroupVisibility = {
  SHOP:           ['basic', 'rent', 'management', 'lease_term', 'incentive', 'increment', 'coefficient', 'brand', 'operation', 'layout'],
  OFFICE_SPACE:   ['basic', 'rent', 'management', 'lease_term', 'incentive', 'increment', 'coefficient', 'operation', 'restriction_simple'],
  ADVERTISING:    ['basic', 'billing', 'incentive_simple', 'restriction'],
  WAREHOUSE:      ['basic', 'rent_simple', 'management', 'lease_term', 'incentive_simple', 'restriction_simple'],
  PARKING:        ['basic', 'billing', 'lease_term_simple', 'restriction_simple'],
  SHARED_SPACE:   ['basic', 'billing', 'lease_term_simple', 'incentive_simple', 'restriction'],
}
```

## 三、验收标准

### 3.1 功能验收
- [ ] 租赁合同可创建6种资产类型的合同
- [ ] 联营合同可创建铺位和共享空间两种类型
- [ ] 选择不同资产类型后表单字段正确显示/隐藏
- [ ] 合同编号按资产类型生成正确前缀
- [ ] 合同列表可按资产类型筛选
- [ ] 同一合同只能关联同一类型的资产
- [ ] 编辑现有铺位合同时自动填充 assetType=SHOP

### 3.2 数据验收
- [ ] 新建合同的 assetType 字段正确存储
- [ ] 历史数据不受影响（assetType 为 null 时按铺位处理）
- [ ] 合同编号不与历史编号冲突

### 3.3 兼容性
- [ ] 现有审批流程不受影响
- [ ] 现有财务收付计划不受影响
- [ ] 现有报表不受影响

## 四、风险与约束

| 风险 | 应对 |
|------|------|
| 历史合同 assetType 为 null | 查询和逻辑中默认按 SHOP 处理 |
| 广告位/车位无面积概念 | 表单根据 policy_field_groups 隐藏面积字段 |
| 前端动态表单复杂度 | 基于 fieldGroupVisibility 配置驱动，不硬编码 |
| 合同编号格式变更 | 使用 SysCodeRule 可配置，管理员可在后台调整 |
