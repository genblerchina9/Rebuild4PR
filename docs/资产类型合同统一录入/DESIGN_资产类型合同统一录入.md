# DESIGN - 资产类型合同统一录入

## 整体架构

```mermaid
graph TB
    subgraph "前端层"
        CF[合同录入表单] --> ATC[资产类型选择器]
        ATC -->|选择类型| AQL[资产列表加载]
        ATC -->|类型变更| DFG[动态字段组渲染]
        CL[合同列表] --> ATF[资产类型筛选]
    end

    subgraph "后端接口层"
        AC[MerchantContractController]
        JC[JointContractController]
        ASC[AssetController]
    end

    subgraph "后端服务层"
        MCS[MerchantContractServiceImpl]
        JCS[JointContractServiceImpl]
        CRS[CodeRuleServiceImpl]
    end

    subgraph "数据层"
        MC[(merchant_contract<br/>+asset_type)]
        JT[(joint_contract<br/>+asset_type)]
        JCS2[(joint_contract_shared_space)]
        SCR[(sys_code_rule<br/>8条合同编码规则)]
    end

    CF --> AC
    CL --> AC
    CF --> JC
    CL --> JC
    AQL --> ASC
    AC --> MCS
    JC --> JCS
    MCS --> CRS
    JCS --> CRS
    MCS --> MC
    JCS --> JT
    JCS --> JCS2
    CRS --> SCR
```

## 合同编号生成流程

```mermaid
sequenceDiagram
    participant F as 前端
    participant C as Controller
    participant S as ContractServiceImpl
    participant CR as CodeRuleService
    participant DB as sys_code_sequence

    F->>C: 创建合同(assetType=ADVERTISING)
    C->>S: createContract(contract)
    S->>S: assetType→ruleCode映射(ADVERTISING→CONTRACT_ADVERTISING)
    S->>CR: generateNextCode("CONTRACT_ADVERTISING")
    CR->>CR: 查询SysCodeRule(prefix=HT-AD, pattern=DATE_SEQ)
    CR->>DB: incrementAndGet(ruleId, seqKey)
    DB-->>CR: currentVal=1
    CR-->>S: "HT-AD-20260424-001"
    S->>S: contract.setContractNo("HT-AD-20260424-001")
    S->>S: contract.setAssetType("ADVERTISING")
    S-->>C: 保存成功
    C-->>F: Result.success()
```

## 前端动态表单架构

```mermaid
graph LR
    subgraph "字段组配置(BaseAssetType.policy_field_groups)"
        B[basic] --> R[rent / rent_simple]
        B --> M[management]
        B --> LT[lease_term / lease_term_simple]
        B --> I[incentive / incentive_simple]
        B --> IC[increment]
        B --> CF[coefficient]
        B --> BR[brand]
        B --> OP[operation]
        B --> BL[layout]
        B --> BI[billing]
        B --> RS[restriction / restriction_simple]
    end

    subgraph "资产类型 → 字段组映射"
        SHOP[铺位] -->|10组| ALL[全部字段组]
        OFC[写字楼] -->|9组| ALL_MINUS_BR[全部-品牌-布局]
        AD[广告位] -->|4组| SIMPLE[简化字段组]
        WH[仓库] -->|5组| MID[中等字段组]
        PK[车位] -->|4组| SIMPLE2[简化字段组]
        SS[共享空间] -->|5组| MID2[中等字段组]
    end
```

## 接口契约

### 2.1 新增：按资产类型查询资产列表
```
GET /api/merchant/contract/assets-by-type?assetType=SHOP
Response: Result<List<AssetOptionVO>>
AssetOptionVO { id, code, name, area, buildingName, floorName, status }
```

### 2.2 修改：创建租赁合同
```
POST /api/merchant/contract/create
Body: MerchantContract (增加 assetType 字段)
```

### 2.3 修改：创建联营合同
```
POST /api/joint/contract/create
Body: JointContractDTO (增加 assetType 字段，shopIds 改为可选，sharedSpaceIds 新增)
```
