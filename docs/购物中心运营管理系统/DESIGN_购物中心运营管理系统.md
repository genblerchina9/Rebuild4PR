# DESIGN_购物中心运营管理系统

## 整体架构设计

### 系统架构图

```mermaid
graph TB
    subgraph "前端层 Frontend Layer"
        A[Vue.js 3 应用]
        B[Element Plus UI组件]
        C[Axios HTTP客户端]
        D[路由管理 Vue Router]
    end

    subgraph "API网关层 API Gateway"
        E[Nginx 反向代理]
        F[负载均衡]
        G[SSL终端]
    end

    subgraph "应用服务层 Application Layer"
        H[Spring Boot 应用]
        I[Spring Security 安全框架]
        J[JWT 认证]
        K[全局异常处理]
    end

    subgraph "业务逻辑层 Business Layer"
        L[系统管理模块]
        M[资产管理模块]
        N[招商管理模块]
        O[合同管理模块]
        P[营运管理模块]
        Q[缴费管理模块]
        R[能源计量模块]
        S[报表查询模块]
    end

    subgraph "数据访问层 Data Access Layer"
        T[MyBatis Plus ORM]
        U[数据访问对象 DAO]
        V[缓存管理 Redis]
    end

    subgraph "数据存储层 Data Storage Layer"
        W[MySQL 主数据库]
        X[文件存储系统]
        Y[日志存储]
    end

    A --> E
    B --> E
    C --> E
    D --> E
    E --> H
    F --> H
    G --> H
    H --> I
    I --> J
    J --> K
    K --> L
    K --> M
    K --> N
    K --> O
    K --> P
    K --> Q
    K --> R
    K --> S
    L --> T
    M --> T
    N --> T
    O --> T
    P --> T
    Q --> T
    R --> T
    S --> T
    T --> U
    U --> V
    V --> W
    T --> X
    K --> Y
```

### 技术架构分层

#### 1. 表现层 (Presentation Layer)
- **框架**: Vue.js 3.x
- **UI组件库**: Element Plus
- **状态管理**: Pinia
- **路由管理**: Vue Router
- **HTTP客户端**: Axios
- **构建工具**: Vite

#### 2. 应用服务层 (Application Layer)
- **核心框架**: Spring Boot 2.7.x
- **安全框架**: Spring Security + JWT
- **Web框架**: Spring MVC
- **序列化**: Jackson
- **验证框架**: Hibernate Validator

#### 3. 业务逻辑层 (Business Layer)
- **框架**: Spring Framework
- **AOP**: Spring AOP
- **事务管理**: Spring Transaction
- **调度器**: Spring Task Scheduler

#### 4. 数据访问层 (Data Access Layer)
- **ORM框架**: MyBatis Plus
- **数据库连接池**: HikariCP
- **缓存**: Redis (可选)
- **数据库**: MySQL 8.0

## 核心组件设计

### 1. 用户认证与授权组件

```mermaid
graph LR
    A[用户登录] --> B[认证服务]
    B --> C[生成JWT Token]
    C --> D[返回Token]
    D --> E[后续请求携带Token]
    E --> F[JWT过滤器]
    F --> G[Token验证]
    G --> H[权限检查]
    H --> I[访问资源]
```

### 2. 权限管理组件

```mermaid
graph TB
    A[用户 User] --> B[角色 Role]
    B --> C[权限 Permission]
    C --> D[菜单 Menu]
    C --> E[功能 Function]

    subgraph "RBAC模型"
        F[用户-角色 多对多]
        G[角色-权限 多对多]
        H[权限-菜单/功能 一对多]
    end
```

### 3. 数据字典组件

```mermaid
graph LR
    A[字典类型] --> B[字典项]
    B --> C[字典标签]
    B --> D[字典值]
    B --> E[排序号]
    B --> F[状态]
```

## 模块依赖关系图

```mermaid
graph TB
    subgraph "基础模块 Base Modules"
        A[系统管理 System]
        B[基础数据 BaseData]
        C[权限管理 Auth]
    end

    subgraph "业务模块 Business Modules"
        D[资产管理 Asset]
        E[招商管理 Merchant]
        F[合同管理 Contract]
        G[营运管理 Operation]
        H[缴费管理 Payment]
        I[能源计量 Energy]
        J[报表查询 Report]
    end

    D --> A
    D --> B
    E --> A
    E --> B
    F --> D
    F --> E
    G --> F
    G --> E
    H --> F
    H --> B
    I --> D
    I --> B
    J --> D
    J --> E
    J --> F
    J --> G
    J --> H
    J --> I

    C --> A
    C --> D
    C --> E
    C --> F
    C --> G
    C --> H
    C --> I
    C --> J
```

## 数据库设计

### 核心实体关系图

```mermaid
erDiagram
    USER {
        bigint id PK
        string username
        string password
        string realname
        string email
        string phone
        bigint dept_id
        int status
        datetime create_time
        datetime update_time
    }

    ROLE {
        bigint id PK
        string role_name
        string role_key
        string description
        int sort_order
        int status
        datetime create_time
    }

    PERMISSION {
        bigint id PK
        string permission_name
        string permission_key
        string resource_type
        string resource_url
        bigint parent_id
        int sort_order
        int status
    }

    DEPARTMENT {
        bigint id PK
        string dept_name
        string dept_code
        bigint parent_id
        int sort_order
        int status
    }

    MERCHANT {
        bigint id PK
        string merchant_name
        string merchant_code
        string industry_type
        string contact_person
        string contact_phone
        string address
        int status
        datetime create_time
    }

    ASSET {
        bigint id PK
        string asset_code
        string asset_name
        string asset_type
        string building_code
        string floor_code
        decimal area
        string status
        datetime create_time
    }

    CONTRACT {
        bigint id PK
        string contract_no
        bigint merchant_id
        bigint asset_id
        string contract_type
        date start_date
        date end_date
        decimal monthly_rent
        int status
        datetime create_time
    }

    BILL {
        bigint id PK
        string bill_no
        bigint contract_id
        string bill_type
        decimal amount
        date bill_date
        date due_date
        int status
        datetime create_time
    }

    USER ||--o{ USER_ROLE : has
    ROLE ||--o{ USER_ROLE : assigned_to
    ROLE ||--o{ ROLE_PERMISSION : has
    PERMISSION ||--o{ ROLE_PERMISSION : granted_to
    DEPARTMENT ||--o{ USER : contains
    MERCHANT ||--o{ CONTRACT : signs
    ASSET ||--o{ CONTRACT : related_to
    CONTRACT ||--o{ BILL : generates
```

### 数据库表设计概览

#### 1. 系统管理相关表
- `sys_user` - 用户表
- `sys_role` - 角色表
- `sys_permission` - 权限表
- `sys_user_role` - 用户角色关联表
- `sys_role_permission` - 角色权限关联表
- `sys_dept` - 部门表
- `sys_menu` - 菜单表
- `sys_dict` - 数据字典表
- `sys_dict_item` - 数据字典项表
- `sys_log` - 系统日志表

#### 2. 基础数据相关表
- `base_business_type` - 业态类型表
- `base_industry` - 行业分类表
- `base_charge_item` - 收费项目表
- `base_bill_cycle` - 账单周期表
- `base_overdue_rule` - 滞纳规则表
- `base_settlement_rule` - 结算规则表
- `base_asset_type` - 资产类型表
- `base_contract_template` - 合同模板表

#### 3. 资产管理相关表
- `asset_building` - 建筑物表
- `asset_floor` - 楼层表
- `asset_unit` - 资产单元表
- `asset_shop` - 铺位表
- `asset_advertising` - 广告位表
- `asset_shared_space` - 共享空间表
- `asset_parking` - 车位表
- `asset_warehouse` - 仓库表

#### 4. 招商管理相关表
- `merchant_policy` - 招商政策表
- `merchant_plan` - 招商计划表
- `merchant_task` - 招商任务表
- `merchant_negotiation` - 商户洽谈表
- `merchant_intention` - 意向管理表
- `merchant_brand` - 品牌表
- `merchant_info` - 商户信息表

#### 5. 合同管理相关表
- `contract_rent` - 租赁合同表
- `contract_advertising` - 广告位合同表
- `contract_shared_space` - 共享空间合同表
- `contract_parking` - 车位合同表
- `contract_warehouse` - 仓库合同表
- `contract_supplement` - 补充协议表
- `contract_termination` - 合同终止表

#### 6. 营运管理相关表
- `operation_merchant_entry` - 商户进场表
- `operation_merchant_decoration` - 商户装修表
- `operation_merchant_opening` - 商户开业表
- `operation_merchant_exit` - 商户退场表
- `operation_repair` - 报修管理表
- `operation_performance` - 业绩填报表

#### 7. 缴费管理相关表
- `payment_temp_fee` - 临时费用表
- `payment_fee_waiver` - 费用减免表
- `payment_bill` - 账单表
- `payment_bill_item` - 账单明细表
- `payment_receipt` - 收款表
- `payment_deposit` - 保证金表
- `payment_invoice` - 发票表

#### 8. 能源计量相关表
- `energy_device_type` - 能源设备类型表
- `energy_device` - 能源设备表
- `energy_meter_reading` - 抄表记录表
- `facility_device_type` - 设备类型表
- `facility_device` - 设备档案表
- `facility_info` - 设施档案表

## 接口契约定义

### RESTful API设计规范

#### 1. URL设计规范
- **基础路径**: `/api/v1`
- **资源命名**: 使用复数名词，如 `/users`, `/merchants`
- **HTTP方法**:
  - GET: 查询资源
  - POST: 创建资源
  - PUT: 更新资源
  - DELETE: 删除资源

#### 2. 响应格式规范

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    // 具体数据
  },
  "timestamp": "2025-10-25T10:30:00Z"
}
```

#### 3. 分页查询格式

```json
{
  "code": 200,
  "message": "查询成功",
  "data": {
    "records": [
      // 数据列表
    ],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  },
  "timestamp": "2025-10-25T10:30:00Z"
}
```

### 核心API接口定义

#### 1. 用户管理接口
```yaml
# 用户列表查询
GET /api/v1/users
# 查询参数: username, realname, deptId, status, current, size

# 用户新增
POST /api/v1/users
# 请求体: 用户信息

# 用户修改
PUT /api/v1/users/{id}
# 请求体: 用户信息

# 用户删除
DELETE /api/v1/users/{id}
```

#### 2. 资产管理接口
```yaml
# 铺位列表查询
GET /api/v1/assets/shops
# 查询参数: shopCode, shopName, buildingCode, floorCode, status

# 铺位详情
GET /api/v1/assets/shops/{id}

# 铺位新增
POST /api/v1/assets/shops

# 铺位修改
PUT /api/v1/assets/shops/{id}
```

#### 3. 合同管理接口
```yaml
# 合同列表查询
GET /api/v1/contracts
# 查询参数: contractNo, merchantName, assetName, status

# 合同详情
GET /api/v1/contracts/{id}

# 合同新增
POST /api/v1/contracts

# 合同审核
PUT /api/v1/contracts/{id}/audit
```

## 数据流向图

```mermaid
flowchart TD
    A[用户操作] --> B[前端Vue.js]
    B --> C[HTTP请求]
    C --> D[Spring Boot Controller]
    D --> E[Service Layer]
    E --> F[Business Logic]
    F --> G[Data Access Layer]
    G --> H[MySQL Database]

    H --> G
    G --> F
    F --> I[Response Data]
    I --> E
    E --> J[Controller Response]
    J --> K[HTTP Response]
    K --> L[前端渲染]
    L --> M[用户界面更新]

    subgraph "缓存层"
        N[Redis Cache]
        G --> N
        N --> G
    end

    subgraph "日志记录"
        O[系统日志]
        P[操作日志]
        E --> O
        F --> P
    end
```

## 异常处理策略

### 1. 异常分类
- **业务异常**: BusinessException
- **系统异常**: SystemException
- **权限异常**: AccessDeniedException
- **验证异常**: ValidationException
- **数据异常**: DataAccessException

### 2. 全局异常处理

```mermaid
graph TD
    A[异常发生] --> B{异常类型}
    B -->|业务异常| C[BusinessExceptionHandler]
    B -->|系统异常| D[SystemExceptionHandler]
    B -->|权限异常| E[AccessDeniedExceptionHandler]
    B -->|其他异常| F[DefaultExceptionHandler]

    C --> G[返回业务错误信息]
    D --> H[返回系统错误信息]
    E --> I[返回权限错误信息]
    F --> J[返回通用错误信息]

    G --> K[记录错误日志]
    H --> K
    I --> K
    J --> K
```

### 3. 错误码设计

| 错误码 | 错误类型 | 描述 |
|--------|----------|------|
| 200 | SUCCESS | 操作成功 |
| 400 | BAD_REQUEST | 请求参数错误 |
| 401 | UNAUTHORIZED | 未认证 |
| 403 | FORBIDDEN | 权限不足 |
| 404 | NOT_FOUND | 资源不存在 |
| 500 | INTERNAL_ERROR | 系统内部错误 |
| 1001 | BUSINESS_ERROR | 业务逻辑错误 |
| 1002 | DATA_ERROR | 数据错误 |
| 1003 | VALIDATION_ERROR | 数据验证错误 |

## 性能优化策略

### 1. 数据库优化
- **索引优化**: 为常用查询字段创建索引
- **分页查询**: 使用MyBatis Plus分页插件
- **连接池**: 使用HikariCP连接池
- **读写分离**: 预留读写分离接口

### 2. 缓存策略
- **本地缓存**: 使用Caffeine作为一级缓存
- **分布式缓存**: 使用Redis作为二级缓存
- **缓存策略**: 缓存热点数据，设置合理的过期时间

### 3. 前端优化
- **组件懒加载**: 按需加载页面组件
- **路由懒加载**: 按需加载路由模块
- **静态资源压缩**: 使用Gzip压缩
- **CDN加速**: 静态资源CDN分发

## 安全设计

### 1. 认证设计
- **JWT认证**: 使用JWT进行无状态认证
- **Token过期**: 设置合理的Token过期时间
- **刷新Token**: 支持Token刷新机制

### 2. 授权设计
- **RBAC模型**: 基于角色的访问控制
- **细粒度权限**: 控制到菜单和功能级别
- **数据权限**: 支持数据级别的权限控制

### 3. 数据安全
- **密码加密**: 使用BCrypt加密密码
- **敏感数据**: 敏感数据加密存储
- **SQL注入**: 使用MyBatis参数化查询
- **XSS防护**: 前端输入过滤和输出转义

## 部署架构

### 1. 应用部署架构

```mermaid
graph TB
    subgraph "负载均衡层"
        A[Nginx Load Balancer]
    end

    subgraph "应用服务器层"
        B[Spring Boot App 1]
        C[Spring Boot App 2]
    end

    subgraph "数据存储层"
        D[MySQL Master]
        E[MySQL Slave]
        F[Redis Cache]
    end

    subgraph "文件存储层"
        G[File Server]
    end

    A --> B
    A --> C
    B --> D
    B --> F
    B --> G
    C --> D
    C --> F
    C --> G
    D --> E
```

### 2. 环境配置
- **开发环境**: 本地开发，热部署
- **测试环境**: 独立服务器，完整测试
- **生产环境**: 高可用部署，性能优化

### 3. 监控与运维
- **应用监控**: Spring Boot Actuator
- **日志监控**: ELK Stack (可选)
- **性能监控**: Micrometer + Prometheus (可选)
- **健康检查**: 定期健康检查和告警

---
**设计完成时间**: 2025-10-25
**设计负责人**: 技术架构师
**下一步**: 进入Atomize阶段，将系统拆分为原子任务