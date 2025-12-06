# 数据库设计文档

## 数据库概述

购物中心运营管理系统数据库采用MySQL 8.0，包含系统管理、基础数据、资产管理、商户管理、合同管理、营运管理、缴费管理、能源计量、报表查询等8大模块的数据表。

## 数据库基本信息

- **数据库名称**: mall_manage_system
- **字符集**: utf8mb4
- **排序规则**: utf8mb4_unicode_ci
- **存储引擎**: InnoDB

## 数据库结构

### 表命名规范

- **系统管理表**: `sys_*`
- **基础数据表**: `base_*`
- **资产管理表**: `asset_*`
- **商户管理表**: `merchant_*`
- **合同管理表**: `contract_*`
- **营运管理表**: `operation_*`
- **缴费管理表**: `payment_*`
- **能源计量表**: `energy_*`
- **报表查询表**: `report_*`

### 表清单

#### 1. 系统管理模块 (sys_*)
- `sys_dept` - 部门表
- `sys_role` - 角色表
- `sys_user` - 用户表
- `sys_user_role` - 用户角色关联表
- `sys_menu` - 菜单权限表
- `sys_role_menu` - 角色菜单关联表
- `sys_dict` - 数据字典表
- `sys_dict_item` - 数据字典项表
- `sys_oper_log` - 操作日志表
- `sys_login_log` - 登录日志表

#### 2. 基础数据模块 (base_*)
- `base_business_type` - 业态类型表
- `base_industry` - 行业分类表
- `base_charge_item` - 收费项目表
- `base_bill_cycle` - 账单周期表
- `base_overdue_rule` - 滞纳规则表
- `base_settlement_rule` - 结算规则表
- `base_asset_type` - 资产类型表
- `base_contract_subject` - 签约主体表
- `base_certificate_template` - 证照模板表
- `base_contract_template` - 合同模板表

#### 3. 资产管理模块 (asset_*)
- `asset_building` - 建筑物表
- `asset_floor` - 楼层表
- `asset_shop` - 铺位表
- `asset_advertising` - 广告位表
- `asset_shared_space` - 共享空间表
- `asset_parking` - 车位表
- `asset_warehouse` - 仓库表
- `asset_visualization_config` - 资产可视化配置表

#### 4. 商户管理模块 (merchant_*)
- `merchant_brand` - 品牌表
- `merchant_info` - 商户信息表
- `merchant_certificate` - 商户证照表
- `merchant_policy` - 招商政策表
- `merchant_plan` - 招商计划表
- `merchant_task` - 招商任务表
- `merchant_negotiation` - 商户洽谈表
- `merchant_intention` - 意向管理表

## 数据库安装说明

### 1. 环境要求
- MySQL 8.0+
- 推荐配置: 4核8G内存，存储空间50G+

### 2. 安装步骤

```bash
# 1. 创建数据库
mysql -u root -p < database/sql/01_create_database.sql

# 2. 创建系统管理表
mysql -u root -p < database/sql/02_sys_tables.sql

# 3. 创建基础数据表
mysql -u root -p < database/sql/03_base_tables.sql

# 4. 创建资产管理表
mysql -u root -p < database/sql/04_asset_tables.sql

# 5. 创建商户管理表
mysql -u root -p < database/sql/05_merchant_tables.sql

# 6. 初始化基础数据
mysql -u root -p < database/sql/99_init_data.sql
```

### 3. 配置文件

修改后端配置文件 `application.yml` 中的数据库连接信息：

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/mall_manage_system?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
    username: root
    password: [你的密码]
```

## 核心业务流程

### 1. 招商流程
1. 制定招商政策 → 2. 创建招商计划 → 3. 分配招商任务 → 4. 商户洽谈 → 5. 签订意向书 → 6. 转为正式合同

### 2. 资产管理流程
1. 建筑物定义 → 2. 楼层划分 → 3. 铺位/广告位/空间定义 → 4. 可视化配置 → 5. 资产状态跟踪

### 3. 合同管理流程
1. 合同签订 → 2. 合同履行 → 3. 费用结算 → 4. 合同变更/续签/终止

### 4. 营运管理流程
1. 商户进场 → 2. 装修管理 → 3. 开业准备 → 4. 日常运营 → 5. 商户退场

## 数据库优化建议

### 1. 索引优化
- 为常用查询字段创建索引
- 定期分析慢查询日志
- 优化复合索引的顺序

### 2. 分区优化
- 日志表按时间分区
- 大表可以考虑按业务分区

### 3. 性能优化
- 使用连接池优化连接管理
- 合理设置缓存策略
- 定期执行表维护操作

## 数据备份策略

### 1. 全量备份
```bash
mysqldump -u root -p --single-transaction --routines --triggers mall_manage_system > full_backup_$(date +%Y%m%d).sql
```

### 2. 增量备份
```bash
mysqldump -u root -p --single-transaction --where="create_time > '2025-10-25 00:00:00'" mall_manage_system > incremental_backup_$(date +%Y%m%d_%H%M%S).sql
```

### 3. 备份计划
- 全量备份：每周日凌晨2点
- 增量备份：每天凌晨2点
- 备份保留期：30天

## 权限管理

### 1. 应用用户
```sql
-- 创建应用用户
CREATE USER 'mall_app'@'%' IDENTIFIED BY 'secure_password';

-- 授予权限
GRANT SELECT, INSERT, UPDATE, DELETE ON mall_manage_system.* TO 'mall_app'@'%';

-- 刷新权限
FLUSH PRIVILEGES;
```

### 2. 只读用户
```sql
-- 创建只读用户
CREATE USER 'mall_readonly'@'%' IDENTIFIED BY 'readonly_password';

-- 授予权限
GRANT SELECT ON mall_manage_system.* TO 'mall_readonly'@'%';

-- 刷新权限
FLUSH PRIVILEGES;
```

## 常见问题

### 1. 字符集问题
确保数据库、表、字段都使用utf8mb4字符集

### 2. 时区问题
设置正确的时区：
```sql
SET GLOBAL time_zone = '+8:00';
```

### 3. 连接数问题
调整MySQL最大连接数：
```sql
SET GLOBAL max_connections = 1000;
```

## 数据字典

详细的字段说明请参考各表的注释信息，或使用以下命令查看表结构：

```sql
-- 查看表结构
DESCRIBE table_name;

-- 查看表创建语句
SHOW CREATE TABLE table_name;

-- 查看表注释
SHOW TABLE STATUS LIKE 'table_name';
```

---

**文档版本**: 1.0.0
**创建时间**: 2025-10-25
**维护人员**: 系统管理员