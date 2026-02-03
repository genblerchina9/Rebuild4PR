# 架构设计文档 - 招商工作台可视化

## 🏗️ 整体架构图

```mermaid
graph TB
    subgraph "前端层 Frontend"
        A[工作台主页面<br/>workbench/index.vue]
        A --> B[图层工具栏<br/>LayerToolbar]
        A --> C[Canvas画布<br/>AssetVisual复用]
        A --> D[动态图例<br/>LegendPanel]
        A --> E[招商面板<br/>MerchantPanel]

        E --> E1[生命周期时间轴<br/>LifecycleTimeline]
        E --> E2[快速创建表单<br/>QuickIntentionForm]

        B -.切换图层.-> F[Pinia Store<br/>状态管理]
        F -.更新数据.-> C
        F -.更新图例.-> D

        C -.点击资产.-> G[API Layer<br/>workbench.js]
        E2 -.提交表单.-> G
    end

    subgraph "后端层 Backend"
        G --> H[Controller层<br/>MerchantWorkbenchController]
        H --> I[权限验证<br/>@PreAuthorize]
        I --> J[Service层<br/>MerchantWorkbenchService]

        J --> K1[图层数据服务<br/>getFloorDataByLayer]
        J --> K2[资产详情服务<br/>getAssetDetail]
        J --> K3[生命周期服务<br/>getLifecycleData]
        J --> K4[快速创建服务<br/>quickCreateIntention]

        K1 --> L[Mapper层<br/>MerchantWorkbenchMapper]
        K2 --> L
        K3 --> L
        K4 --> M[IntentionMapper]
    end

    subgraph "数据层 Database"
        L --> N[(MySQL Database)]
        M --> N

        N --> O[asset_shop<br/>资产表]
        N --> P[merchant_intention<br/>意向表]
        N --> Q[merchant_policy<br/>政策表]
        N --> R[merchant_negotiation<br/>洽谈表]
        N --> S[sys_dict_data<br/>字典表]
    end

    style A fill:#409EFF,color:#fff
    style J fill:#67C23A,color:#fff
    style L fill:#E6A23C,color:#fff
    style N fill:#F56C6C,color:#fff
```

## 📦 分层设计

### 1. 前端层 (Presentation Layer)

#### 1.1 页面组件层
```
workbench/
├── index.vue (主容器)
│   ├── 布局：三栏结构（左-图例，中-Canvas，右-面板）
│   ├── 数据流：统一管理楼层、图层、选中资产状态
│   └── 生命周期：onMounted加载楼层列表
│
├── components/
│   ├── LayerToolbar.vue (工具栏)
│   │   ├── 功能：楼层选择、图层切换、筛选、全屏
│   │   ├── 输出：emit('layer-change', layerType)
│   │   └── 权限：v-hasPermi检查图层权限
│   │
│   ├── LegendPanel.vue (图例)
│   │   ├── 输入：props.currentLayer
│   │   ├── 功能：动态显示图例和统计数量
│   │   └── 数据：从COLOR_SCHEMES配置读取
│   │
│   ├── MerchantPanel.vue (信息面板)
│   │   ├── 输入：props.assetId
│   │   ├── 功能：显示资产详情、政策、意向列表
│   │   ├── 子组件：LifecycleTimeline、QuickIntentionForm
│   │   └── 交互：点击"快速创建"打开表单弹窗
│   │
│   ├── LifecycleTimeline.vue (时间轴)
│   │   ├── 输入：props.lifecycleData
│   │   ├── 功能：显示7阶段状态（✓▶○）
│   │   ├── 交互：点击进行中阶段显示快捷按钮
│   │   └── 样式：Element Plus Timeline组件
│   │
│   └── QuickIntentionForm.vue (快速表单)
│       ├── 输入：props.assetId
│       ├── 功能：快速录入意向信息
│       ├── 校验：必填字段验证
│       └── 提交：emit('submit', formData)
```

#### 1.2 状态管理层 (Pinia Store)
```javascript
// stores/modules/merchantWorkbench.js
export const useMerchantWorkbenchStore = defineStore('merchantWorkbench', {
  state: () => ({
    // 当前状态
    currentFloorId: null,
    currentLayerType: 'PROGRESS', // 默认招商进度图层
    selectedAssetId: null,

    // 数据缓存（内存缓存，非Redis）
    floorAssets: [],        // 当前楼层资产列表（带layer_color）
    assetDetail: null,      // 当前选中资产详情
    lifecycleData: null,    // 生命周期数据

    // UI状态
    loading: false,
    fullscreen: false
  }),

  actions: {
    // 切换图层（核心方法）
    async switchLayer(layerType) {
      this.currentLayerType = layerType
      await this.loadFloorAssets()
    },

    // 加载楼层资产数据
    async loadFloorAssets() {
      this.loading = true
      try {
        const res = await getFloorDataByLayer(
          this.currentFloorId,
          this.currentLayerType
        )
        this.floorAssets = res.data.assets // 包含layer_color字段
      } finally {
        this.loading = false
      }
    },

    // 选中资产
    async selectAsset(assetId) {
      this.selectedAssetId = assetId
      await Promise.all([
        this.loadAssetDetail(assetId),
        this.loadLifecycleData(assetId)
      ])
    }
  }
})
```

#### 1.3 API接口层
```javascript
// api/merchant/workbench.js
import request from '@/utils/request'

// 获取楼层数据（带图层颜色）
export function getFloorDataByLayer(floorId, layerType) {
  return request({
    url: `/merchant/workbench/floor/${floorId}`,
    method: 'get',
    params: { layerType }
  })
}

// 获取资产详情
export function getAssetDetail(assetId) {
  return request({
    url: `/merchant/workbench/asset/${assetId}`,
    method: 'get'
  })
}

// 获取生命周期数据
export function getLifecycleData(assetId) {
  return request({
    url: `/merchant/workbench/lifecycle/${assetId}`,
    method: 'get'
  })
}

// 快速创建意向
export function quickCreateIntention(data) {
  return request({
    url: '/merchant/workbench/intention/quick',
    method: 'post',
    data
  })
}
```

#### 1.4 配置层
```javascript
// config/merchantWorkbench.js

// 图层类型枚举
export const LAYER_TYPES = {
  BASIC: 'BASIC',
  PLANNING: 'PLANNING',
  PROGRESS: 'PROGRESS',
  OPERATION: 'OPERATION'
}

// 图层配置
export const LAYER_CONFIG = [
  {
    type: 'BASIC',
    label: '基础信息',
    permission: 'merchant:workbench:layer:basic',
    colors: {
      RENTED: { color: '#67C23A', label: '已出租' },
      AVAILABLE: { color: '#409EFF', label: '空置' },
      RESERVED: { color: '#9B59B6', label: '预留' },
      MAINTENANCE: { color: '#F56C6C', label: '维修' }
    }
  },
  {
    type: 'PLANNING',
    label: '招商规划',
    permission: 'merchant:workbench:layer:planning',
    colors: {
      RETAIL: { color: '#409EFF', label: '零售' },
      FOOD: { color: '#E6A23C', label: '餐饮' },
      ENTERTAINMENT: { color: '#9B59B6', label: '娱乐' },
      SERVICE: { color: '#67C23A', label: '服务' },
      NONE: { color: '#DCDFE6', label: '未规划' }
    }
  },
  {
    type: 'PROGRESS',
    label: '招商进度',
    permission: 'merchant:workbench:layer:progress',
    colors: {
      CONVERTED: { color: '#67C23A', label: '已签约' },
      ACTIVE: { color: '#E6A23C', label: '意向中' },
      NEGOTIATING: { color: '#F9C74F', label: '洽谈中' },
      VACANT: { color: '#409EFF', label: '待招商' }
    }
  },
  {
    type: 'OPERATION',
    label: '经营状况',
    permission: 'merchant:workbench:layer:operation',
    colors: {
      RESERVED: { color: '#DCDFE6', label: '预留' }
    }
  }
]

// 生命周期阶段定义
export const LIFECYCLE_STAGES = [
  {
    id: 1,
    key: 'ASSET_SETUP',
    name: '资产维护',
    icon: 'Document',
    description: '资产档案初始化',
    actions: []
  },
  {
    id: 2,
    key: 'BUSINESS_PLANNING',
    name: '业态规划',
    icon: 'PieChart',
    description: '业态定位和招商策略',
    actions: []
  },
  {
    id: 3,
    key: 'MERCHANT_EXECUTION',
    name: '招商执行',
    icon: 'Promotion',
    description: '政策制定→计划→任务→洽谈→意向',
    actions: [
      {
        label: '创建意向',
        permission: 'merchant:workbench:quick:intention',
        type: 'primary'
      }
    ]
  },
  {
    id: 4,
    key: 'CONTRACT_SIGNED',
    name: '签约入驻',
    icon: 'Document',
    description: '正式签约和入驻准备',
    actions: []
  },
  {
    id: 5,
    key: 'BILLING_PAYMENT',
    name: '账单缴费',
    icon: 'Wallet',
    description: '租金账单和缴费管理',
    actions: []
  },
  {
    id: 6,
    key: 'OPERATION_MGMT',
    name: '营运管理',
    icon: 'Monitor',
    description: '进场/装修/开业/日常运营',
    actions: []
  },
  {
    id: 7,
    key: 'CONTRACT_RENEWAL',
    name: '到期处理',
    icon: 'RefreshRight',
    description: '合约到期续约或退场',
    actions: []
  }
]
```

---

### 2. 后端层 (Service Layer)

#### 2.1 控制器层 (Controller)
```java
@RestController
@RequestMapping("/api/merchant/workbench")
public class MerchantWorkbenchController {

    @Autowired
    private IMerchantWorkbenchService workbenchService;

    /**
     * 获取楼层数据（带图层颜色）
     * 权限：基础查看 + 对应图层权限
     */
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    @GetMapping("/floor/{floorId}")
    public Result<MerchantWorkbenchFloorVO> getFloorData(
        @PathVariable Long floorId,
        @RequestParam String layerType
    ) {
        // 动态权限验证
        String layerPermission = "merchant:workbench:layer:" +
            layerType.toLowerCase();
        if (!SecurityUtils.hasAuthority(layerPermission)) {
            return Result.error("无权查看该图层");
        }

        return Result.success(
            workbenchService.getFloorDataByLayer(floorId, layerType)
        );
    }

    /**
     * 获取资产详情
     */
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    @GetMapping("/asset/{assetId}")
    public Result<AssetMerchantDetailVO> getAssetDetail(
        @PathVariable Long assetId
    ) {
        return Result.success(
            workbenchService.getAssetDetail(assetId)
        );
    }

    /**
     * 获取生命周期数据
     */
    @PreAuthorize("hasAuthority('merchant:workbench:view')")
    @GetMapping("/lifecycle/{assetId}")
    public Result<AssetLifecycleVO> getLifecycleData(
        @PathVariable Long assetId
    ) {
        return Result.success(
            workbenchService.getLifecycleData(assetId)
        );
    }

    /**
     * 快速创建意向
     */
    @PreAuthorize("hasAuthority('merchant:workbench:quick:intention')")
    @PostMapping("/intention/quick")
    public Result<Void> quickCreateIntention(
        @RequestBody @Validated QuickIntentionDTO dto
    ) {
        workbenchService.quickCreateIntention(dto);
        return Result.success();
    }
}
```

#### 2.2 服务层 (Service)
```java
@Service
public class MerchantWorkbenchServiceImpl
    implements IMerchantWorkbenchService {

    @Autowired
    private MerchantWorkbenchMapper workbenchMapper;

    @Autowired
    private MerchantIntentionMapper intentionMapper;

    /**
     * 获取楼层数据（核心方法）
     */
    @Override
    public MerchantWorkbenchFloorVO getFloorDataByLayer(
        Long floorId, String layerType
    ) {
        // 调用动态SQL查询
        List<AssetLayerVO> assets =
            workbenchMapper.selectFloorAssetsWithLayer(floorId, layerType);

        // 计算统计数据
        Map<String, Integer> statistics = calculateStatistics(assets);

        return MerchantWorkbenchFloorVO.builder()
            .layerType(layerType)
            .assets(assets)
            .statistics(statistics)
            .build();
    }

    /**
     * 计算统计数据
     */
    private Map<String, Integer> calculateStatistics(
        List<AssetLayerVO> assets
    ) {
        // 按颜色分组统计
        return assets.stream()
            .collect(Collectors.groupingBy(
                AssetLayerVO::getLayerColor,
                Collectors.collectingAndThen(
                    Collectors.counting(),
                    Long::intValue
                )
            ));
    }

    /**
     * 获取资产详情
     */
    @Override
    public AssetMerchantDetailVO getAssetDetail(Long assetId) {
        return workbenchMapper.selectAssetDetailById(assetId);
    }

    /**
     * 获取生命周期数据
     */
    @Override
    public AssetLifecycleVO getLifecycleData(Long assetId) {
        // 查询资产相关数据
        AssetMerchantDetailVO detail = getAssetDetail(assetId);

        // 计算当前阶段
        String currentStage = calculateCurrentStage(detail);

        // 构建7个阶段状态
        List<LifecycleStageVO> stages = buildLifecycleStages(
            detail, currentStage
        );

        return AssetLifecycleVO.builder()
            .currentStage(currentStage)
            .stages(stages)
            .build();
    }

    /**
     * 计算当前生命周期阶段
     */
    private String calculateCurrentStage(AssetMerchantDetailVO detail) {
        // 阶段4: 签约入驻
        if ("CONVERTED".equals(detail.getIntentionStatus())) {
            return "CONTRACT_SIGNED";
        }

        // 阶段3: 招商执行
        if ("ACTIVE".equals(detail.getIntentionStatus()) ||
            detail.getNegotiationCount() > 0) {
            return "MERCHANT_EXECUTION";
        }

        // 阶段2: 业态规划
        if (detail.getBusinessTypeId() != null &&
            detail.getPolicyId() != null) {
            return "BUSINESS_PLANNING";
        }

        // 阶段1: 资产维护
        if (detail.getStatus() != null) {
            return "ASSET_SETUP";
        }

        return "NOT_STARTED";
    }

    /**
     * 构建生命周期阶段列表
     */
    private List<LifecycleStageVO> buildLifecycleStages(
        AssetMerchantDetailVO detail,
        String currentStage
    ) {
        List<String> stageOrder = Arrays.asList(
            "ASSET_SETUP", "BUSINESS_PLANNING", "MERCHANT_EXECUTION",
            "CONTRACT_SIGNED", "BILLING_PAYMENT", "OPERATION_MGMT",
            "CONTRACT_RENEWAL"
        );

        int currentIndex = stageOrder.indexOf(currentStage);

        return stageOrder.stream()
            .map(stageKey -> {
                int index = stageOrder.indexOf(stageKey);
                String status = index < currentIndex ? "COMPLETED" :
                               index == currentIndex ? "IN_PROGRESS" :
                               "PENDING";

                return LifecycleStageVO.builder()
                    .stageKey(stageKey)
                    .status(status)
                    .completedTime(status.equals("COMPLETED") ?
                        getStageCompletedTime(detail, stageKey) : null)
                    .build();
            })
            .collect(Collectors.toList());
    }

    /**
     * 快速创建意向
     */
    @Override
    @Transactional
    public void quickCreateIntention(QuickIntentionDTO dto) {
        // 生成意向编号
        String intentionNo = generateIntentionNo();

        // 构建意向实体
        MerchantIntention intention = MerchantIntention.builder()
            .intentionNo(intentionNo)
            .assetId(dto.getAssetId())
            .merchantId(dto.getMerchantId())
            .assetType("SHOP")
            .intentionDate(dto.getIntentionDate())
            .proposedRent(dto.getProposedRent())
            .intentionStatus("ACTIVE")
            .build();

        // 插入数据库
        intentionMapper.insert(intention);
    }
}
```

#### 2.3 数据访问层 (Mapper)
```xml
<!-- MerchantWorkbenchMapper.xml -->
<mapper namespace="com.mallmanagesystem.mapper.MerchantWorkbenchMapper">

    <!-- 核心SQL：动态图层查询 -->
    <select id="selectFloorAssetsWithLayer"
            resultType="com.mallmanagesystem.vo.AssetLayerVO">
        SELECT
            a.id,
            a.shop_name as name,
            a.area,
            a.position as position_data,
            a.status,
            a.business_type_id as businessTypeId,
            bt.dict_label as businessTypeName,

            <!-- 招商信息 -->
            i.id as intentionId,
            i.intention_status as intentionStatus,
            i.merchant_id as merchantId,
            m.merchant_name as merchantName,
            b.brand_name as brandName,

            <!-- 洽谈统计 -->
            COALESCE(n.negotiation_count, 0) as negotiationCount,

            <!-- 图层颜色（动态计算） -->
            <choose>
                <when test="layerType == 'BASIC'">
                    CASE a.status
                        WHEN 'RENTED' THEN '#67C23A'
                        WHEN 'RESERVED' THEN '#9B59B6'
                        WHEN 'MAINTENANCE' THEN '#F56C6C'
                        ELSE '#409EFF'
                    END
                </when>
                <when test="layerType == 'PLANNING'">
                    CASE bt.dict_value
                        WHEN 'RETAIL' THEN '#409EFF'
                        WHEN 'FOOD' THEN '#E6A23C'
                        WHEN 'ENTERTAINMENT' THEN '#9B59B6'
                        WHEN 'SERVICE' THEN '#67C23A'
                        ELSE '#DCDFE6'
                    END
                </when>
                <when test="layerType == 'PROGRESS'">
                    CASE
                        WHEN i.intention_status = 'CONVERTED' THEN '#67C23A'
                        WHEN i.intention_status = 'ACTIVE' THEN '#E6A23C'
                        WHEN COALESCE(n.negotiation_count, 0) > 0 THEN '#F9C74F'
                        ELSE '#409EFF'
                    END
                </when>
                <otherwise>
                    '#DCDFE6'
                </otherwise>
            </choose>
            as layerColor,

            <!-- Tooltip提示内容 -->
            CONCAT(
                a.shop_name, ' | ',
                a.area, '㎡ | ',
                CASE a.status
                    WHEN 'RENTED' THEN '已出租'
                    WHEN 'RESERVED' THEN '预留'
                    WHEN 'MAINTENANCE' THEN '维修'
                    ELSE '空置'
                END
            ) as tooltip

        FROM asset_shop a
        LEFT JOIN sys_dict_data bt
            ON a.business_type_id = bt.dict_code
            AND bt.dict_type = 'business_type'
        LEFT JOIN merchant_intention i
            ON a.id = i.asset_id
            AND i.deleted = 0
            AND i.intention_status IN ('ACTIVE', 'CONVERTED')
        LEFT JOIN merchant_info m
            ON i.merchant_id = m.id
            AND m.deleted = 0
        LEFT JOIN merchant_brand b
            ON m.brand_id = b.id
            AND b.deleted = 0
        LEFT JOIN (
            SELECT asset_id, COUNT(*) as negotiation_count
            FROM merchant_negotiation
            WHERE deleted = 0
            GROUP BY asset_id
        ) n ON a.id = n.asset_id

        WHERE a.floor_id = #{floorId}
          AND a.deleted = 0
        ORDER BY a.id
    </select>

    <!-- 查询资产详情 -->
    <select id="selectAssetDetailById"
            resultType="com.mallmanagesystem.vo.AssetMerchantDetailVO">
        SELECT
            a.id,
            a.shop_name as name,
            a.area,
            a.status,
            a.business_type_id as businessTypeId,
            bt.dict_label as businessTypeName,

            -- 招商政策
            p.id as policyId,
            p.policy_name as policyName,
            p.standard_rent as standardRent,
            p.management_fee as managementFee,

            -- 意向信息
            i.id as intentionId,
            i.intention_status as intentionStatus,
            i.merchant_id as merchantId,
            i.proposed_rent as proposedRent,

            -- 洽谈统计
            (SELECT COUNT(*) FROM merchant_negotiation n
             WHERE n.asset_id = a.id AND n.deleted = 0) as negotiationCount

        FROM asset_shop a
        LEFT JOIN sys_dict_data bt
            ON a.business_type_id = bt.dict_code
        LEFT JOIN merchant_policy p
            ON a.business_type_id = p.business_type_id
            AND p.status = 1
            AND p.deleted = 0
        LEFT JOIN merchant_intention i
            ON a.id = i.asset_id
            AND i.deleted = 0

        WHERE a.id = #{assetId}
          AND a.deleted = 0
        LIMIT 1
    </select>
</mapper>
```

---

### 3. 数据层 (Data Layer)

#### 3.1 VO定义 (View Object)
```java
/**
 * 楼层数据VO
 */
@Data
@Builder
public class MerchantWorkbenchFloorVO {
    private String layerType;
    private List<AssetLayerVO> assets;
    private Map<String, Integer> statistics;
}

/**
 * 图层资产VO（核心）
 */
@Data
public class AssetLayerVO {
    private Long id;
    private String name;
    private BigDecimal area;
    private String positionData;        // Canvas坐标JSON
    private String layerColor;          // 图层颜色（关键字段）
    private String tooltip;             // 悬浮提示

    // 关联信息
    private String status;
    private Long businessTypeId;
    private String businessTypeName;
    private Long intentionId;
    private String intentionStatus;
    private Long merchantId;
    private String merchantName;
    private String brandName;
    private Integer negotiationCount;
}

/**
 * 资产详情VO
 */
@Data
public class AssetMerchantDetailVO {
    // 资产基本信息
    private Long id;
    private String name;
    private BigDecimal area;
    private String status;
    private Long businessTypeId;
    private String businessTypeName;

    // 招商政策
    private Long policyId;
    private String policyName;
    private BigDecimal standardRent;
    private BigDecimal managementFee;

    // 意向信息
    private Long intentionId;
    private String intentionStatus;
    private Long merchantId;
    private BigDecimal proposedRent;

    // 统计信息
    private Integer negotiationCount;
}

/**
 * 生命周期VO
 */
@Data
@Builder
public class AssetLifecycleVO {
    private String currentStage;
    private List<LifecycleStageVO> stages;
}

/**
 * 生命周期阶段VO
 */
@Data
@Builder
public class LifecycleStageVO {
    private String stageKey;
    private String status;              // COMPLETED/IN_PROGRESS/PENDING
    private LocalDateTime completedTime;
}
```

#### 3.2 DTO定义 (Data Transfer Object)
```java
/**
 * 快速创建意向DTO
 */
@Data
public class QuickIntentionDTO {
    @NotNull(message = "资产ID不能为空")
    private Long assetId;

    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    @NotNull(message = "拟议租金不能为空")
    private BigDecimal proposedRent;

    private LocalDate intentionDate;
}
```

#### 3.3 枚举定义
```java
/**
 * 图层类型枚举
 */
public enum LayerTypeEnum {
    BASIC("BASIC", "基础信息"),
    PLANNING("PLANNING", "招商规划"),
    PROGRESS("PROGRESS", "招商进度"),
    OPERATION("OPERATION", "经营状况");

    private final String code;
    private final String description;
}

/**
 * 生命周期阶段枚举
 */
public enum LifecycleStageEnum {
    ASSET_SETUP("ASSET_SETUP", "资产维护", 1),
    BUSINESS_PLANNING("BUSINESS_PLANNING", "业态规划", 2),
    MERCHANT_EXECUTION("MERCHANT_EXECUTION", "招商执行", 3),
    CONTRACT_SIGNED("CONTRACT_SIGNED", "签约入驻", 4),
    BILLING_PAYMENT("BILLING_PAYMENT", "账单缴费", 5),
    OPERATION_MGMT("OPERATION_MGMT", "营运管理", 6),
    CONTRACT_RENEWAL("CONTRACT_RENEWAL", "到期处理", 7);

    private final String code;
    private final String description;
    private final Integer order;
}
```

---

## 🔄 核心数据流图

### 图层切换流程
```mermaid
sequenceDiagram
    participant User
    participant Toolbar as LayerToolbar
    participant Store as Pinia Store
    participant API as API Layer
    participant Backend as Controller
    participant Service
    participant Mapper
    participant DB as Database

    User->>Toolbar: 点击"招商进度"图层
    Toolbar->>Store: switchLayer('PROGRESS')
    Store->>API: getFloorDataByLayer(floorId, 'PROGRESS')
    API->>Backend: GET /floor/1?layerType=PROGRESS
    Backend->>Backend: 验证权限(layer:progress)
    Backend->>Service: getFloorDataByLayer(1, 'PROGRESS')
    Service->>Mapper: selectFloorAssetsWithLayer(1, 'PROGRESS')
    Mapper->>DB: 执行动态SQL（CASE WHEN计算颜色）
    DB-->>Mapper: 返回资产列表（含layer_color）
    Mapper-->>Service: List<AssetLayerVO>
    Service->>Service: calculateStatistics()
    Service-->>Backend: MerchantWorkbenchFloorVO
    Backend-->>API: Result.success(vo)
    API-->>Store: { assets, statistics }
    Store->>Store: 更新floorAssets
    Store-->>Toolbar: 触发响应式更新
    Toolbar-->>User: 显示更新后的Canvas和图例
```

### 资产点击流程
```mermaid
sequenceDiagram
    participant User
    participant Canvas as AssetVisual
    participant Store as Pinia Store
    participant API
    participant Backend

    User->>Canvas: 点击资产
    Canvas->>Store: selectAsset(assetId)
    Store->>API: getAssetDetail(assetId)
    Store->>API: getLifecycleData(assetId)

    par 并行请求
        API->>Backend: GET /asset/123
        Backend-->>API: AssetMerchantDetailVO
    and
        API->>Backend: GET /lifecycle/123
        Backend-->>API: AssetLifecycleVO
    end

    API-->>Store: 详情数据
    Store->>Store: 更新assetDetail和lifecycleData
    Store-->>Canvas: 触发MerchantPanel显示
    Canvas-->>User: 显示右侧面板
```

---

## 🗄️ 数据库设计

### 表关联关系图
```mermaid
erDiagram
    ASSET_SHOP ||--o{ MERCHANT_INTENTION : "asset_id"
    ASSET_SHOP ||--o| MERCHANT_POLICY : "business_type_id"
    ASSET_SHOP }o--|| SYS_DICT_DATA : "business_type_id"

    MERCHANT_INTENTION }o--|| MERCHANT_INFO : "merchant_id"
    MERCHANT_INFO }o--o| MERCHANT_BRAND : "brand_id"

    MERCHANT_NEGOTIATION }o--|| MERCHANT_INFO : "merchant_id"
    MERCHANT_NEGOTIATION }o--o| ASSET_SHOP : "asset_id"

    ASSET_SHOP {
        bigint id PK
        varchar shop_name
        varchar status "RENTED/AVAILABLE/RESERVED/MAINTENANCE"
        bigint business_type_id FK
        decimal area
        text position "Canvas坐标JSON"
    }

    MERCHANT_INTENTION {
        bigint id PK
        bigint asset_id FK
        bigint merchant_id FK
        varchar intention_status "ACTIVE/CONVERTED/EXPIRED"
        decimal proposed_rent
    }

    MERCHANT_POLICY {
        bigint id PK
        bigint business_type_id FK
        decimal standard_rent
    }

    SYS_DICT_DATA {
        bigint dict_code PK
        varchar dict_value "RETAIL/FOOD/..."
        varchar dict_label
    }
```

### 索引优化方案
```sql
-- 1. 意向表索引（图层3查询优化）
ALTER TABLE merchant_intention
ADD INDEX idx_asset_status_del (asset_id, intention_status, deleted);

-- 2. 洽谈表索引（洽谈计数优化）
ALTER TABLE merchant_negotiation
ADD INDEX idx_asset_del (asset_id, deleted);

-- 3. 商户表索引（关联查询优化）
ALTER TABLE merchant_info
ADD INDEX idx_brand (brand_id);

-- 4. 政策表索引（业态查询优化）
ALTER TABLE merchant_policy
ADD INDEX idx_business_type_status (business_type_id, status, deleted);

-- 性能预估：
-- - 无索引：500-1000ms（100资产）
-- - 有索引：100-200ms（100资产）
```

---

## 🔒 异常处理策略

### 前端异常处理
```javascript
// API拦截器统一处理
axios.interceptors.response.use(
  response => response.data,
  error => {
    if (error.response?.status === 403) {
      ElMessage.error('权限不足，无法访问该图层')
    } else if (error.response?.status === 500) {
      ElMessage.error('服务器错误，请稍后重试')
    } else {
      ElMessage.error(error.message || '请求失败')
    }
    return Promise.reject(error)
  }
)

// 组件级错误边界
onErrorCaptured((err, instance, info) => {
  console.error('Component error:', err, info)
  ElMessage.error('组件加载失败，请刷新页面')
  return false
})
```

### 后端异常处理
```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 权限不足异常
     */
    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDenied(AccessDeniedException e) {
        return Result.error(403, "权限不足");
    }

    /**
     * 参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(
        MethodArgumentNotValidException e
    ) {
        String message = e.getBindingResult().getFieldError()
            .getDefaultMessage();
        return Result.error(400, message);
    }

    /**
     * SQL异常
     */
    @ExceptionHandler(SQLException.class)
    public Result<Void> handleSQLException(SQLException e) {
        log.error("SQL执行异常", e);
        return Result.error(500, "数据库操作失败");
    }
}
```

---

## 🎯 接口契约定义

### API规范文档
```yaml
# OpenAPI 3.0规范

/api/merchant/workbench/floor/{floorId}:
  get:
    summary: 获取楼层资产数据（带图层颜色）
    parameters:
      - name: floorId
        in: path
        required: true
        schema:
          type: integer
      - name: layerType
        in: query
        required: true
        schema:
          type: string
          enum: [BASIC, PLANNING, PROGRESS, OPERATION]
    responses:
      200:
        description: 成功
        content:
          application/json:
            schema:
              type: object
              properties:
                code:
                  type: integer
                  example: 200
                data:
                  type: object
                  properties:
                    layerType:
                      type: string
                    assets:
                      type: array
                      items:
                        type: object
                        properties:
                          id:
                            type: integer
                          name:
                            type: string
                          layerColor:
                            type: string
                            example: "#67C23A"
                          positionData:
                            type: string
                            description: Canvas坐标JSON
                    statistics:
                      type: object
                      additionalProperties:
                        type: integer
      403:
        description: 权限不足

/api/merchant/workbench/intention/quick:
  post:
    summary: 快速创建意向
    requestBody:
      required: true
      content:
        application/json:
          schema:
            type: object
            required:
              - assetId
              - merchantId
              - proposedRent
            properties:
              assetId:
                type: integer
              merchantId:
                type: integer
              proposedRent:
                type: number
              intentionDate:
                type: string
                format: date
    responses:
      200:
        description: 创建成功
      403:
        description: 无创建权限
```

---

## ✅ 架构设计总结

### 设计原则
1. ✅ **分层清晰** - 前端组件层、状态层、API层；后端Controller/Service/Mapper
2. ✅ **职责单一** - 每个组件/服务只负责一个核心功能
3. ✅ **高内聚低耦合** - 组件间通过事件/props通信，服务间通过接口调用
4. ✅ **可扩展性** - 图层类型、生命周期阶段均可配置扩展
5. ✅ **性能优化** - 索引优化、分步查询、前端防抖

### 关键技术点
1. ⭐ **动态SQL** - CASE WHEN实现图层颜色计算
2. ⭐ **Pinia状态管理** - 统一管理楼层、图层、选中状态
3. ⭐ **组件复用** - 完整复用AssetVisual.vue
4. ⭐ **细粒度权限** - PreAuthorize + v-hasPermi
5. ⭐ **生命周期计算** - 基于数据状态自动判断阶段

### 下一步工作
进入 **Atomize（原子化阶段）**，将架构拆分为可独立开发的原子任务。
