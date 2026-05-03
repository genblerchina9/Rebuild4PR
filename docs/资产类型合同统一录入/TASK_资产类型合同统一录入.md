# TASK - 资产类型合同统一录入

## 任务依赖图

```mermaid
graph TD
    T1[T1: 数据库DDL变更] --> T2[T2: 后端实体+Mapper变更]
    T2 --> T3[T3: 合同编号生成改造]
    T2 --> T4[T4: 资产类型查询接口]
    T3 --> T5[T5: 租赁合同后端适配]
    T4 --> T5
    T2 --> T6[T6: 联营合同后端适配]
    T5 --> T7[T7: 前端租赁合同动态表单]
    T6 --> T8[T8: 前端联营合同扩展]
    T7 --> T9[T9: 前端合同列表筛选]
    T8 --> T9
```

## T1: 数据库DDL变更
- **输入**: CONSENSUS文档中的SQL方案
- **输出**: SQL迁移脚本已执行
- **内容**:
  1. merchant_contract 增加 asset_type 字段
  2. joint_contract 增加 asset_type 字段
  3. 创建 joint_contract_shared_space 关联表
  4. 注册8条 SysCodeRule 合同编码规则
- **验收**: 字段存在、编码规则已注册

## T2: 后端实体+Mapper变更
- **输入**: T1完成
- **输出**: 实体类、Mapper已更新
- **内容**:
  1. MerchantContract 增加 assetType 字段
  2. JointContract 增加 assetType 字段
  3. 新建 JointContractSharedSpace 实体
  4. 新建 JointContractSharedSpaceMapper
  5. AssetOptionVO 通用资产选项VO
- **验收**: 编译通过

## T3: 合同编号生成改造
- **输入**: T2完成
- **输出**: 合同编号按资产类型区分前缀
- **内容**:
  1. MerchantContractServiceImpl.generateContractNo() 改用 SysCodeRule
  2. JointContractServiceImpl.generateContractNo() 改用 SysCodeRule
  3. assetType → ruleCode 映射
- **验收**: 编译通过

## T4: 资产类型查询接口
- **输入**: T2完成
- **输出**: GET /merchant/contract/assets-by-type 接口可用
- **内容**:
  1. Controller 新增接口
  2. 根据 assetType 路由到不同 Mapper 查询
  3. 返回统一 AssetOptionVO 格式
- **验收**: curl 测试通过

## T5: 租赁合同后端适配
- **输入**: T3+T4完成
- **输出**: 创建/编辑/查询租赁合同支持多资产类型
- **内容**:
  1. createContract() 设置 assetType、校验资产类型一致性
  2. updateContract() 适配 assetType
  3. 查询接口支持 assetType 筛选参数
  4. 历史数据兼容（assetType 为 null 按 SHOP 处理）
- **验收**: 编译通过

## T6: 联营合同后端适配
- **输入**: T2完成
- **输出**: 联营合同支持共享空间
- **内容**:
  1. JointContractDTO 增加 assetType、sharedSpaceIds
  2. 创建/编辑时管理 joint_contract_shared_space 关联
  3. 编号生成按资产类型区分
  4. 查询接口支持 assetType 筛选
- **验收**: 编译通过

## T7: 前端租赁合同动态表单
- **输入**: T5完成
- **输出**: 租赁合同表单支持6种资产类型
- **内容**:
  1. 表单顶部增加资产类型选择器
  2. 根据 assetType 动态加载资产列表
  3. 根据 policy_field_groups 动态显示/隐藏字段组
  4. 切换类型时清空已选资产
- **验收**: 浏览器验证

## T8: 前端联营合同扩展
- **输入**: T6完成
- **输出**: 联营合同表单支持铺位+共享空间
- **内容**:
  1. 表单增加资产类型选择器（铺位/共享空间）
  2. 选择共享空间时加载共享空间列表
  3. 联营合同列表增加资产类型列
- **验收**: 浏览器验证

## T9: 前端合同列表筛选
- **输入**: T7+T8完成
- **输出**: 两个合同列表均支持资产类型筛选
- **内容**:
  1. 租赁合同列表增加资产类型筛选条件
  2. 联营合同列表增加资产类型筛选条件
  3. 资产类型列显示
- **验收**: 浏览器验证
