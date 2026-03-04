# 开业筹备管理优化 - 验收报告

## 完成情况

| 任务 | 状态 | 说明 |
|------|------|------|
| T8 SQL迁移脚本 | ✅ 完成 | `28_renovation_enhancement.sql` |
| T9 后端Entity/Mapper | ✅ 完成 | 主表11字段 + 2个新Entity + 2个新Mapper |
| T10 后端Service/Controller | ✅ 完成 | 费用CRUD + 进度CRUD + 验收/开业增强 |
| T11 前端i18n/API | ✅ 完成 | ~60个新i18n key + 5个新API |
| T12 前端弹窗改造 | ✅ 完成 | 5个弹窗增强 + 2个新弹窗 + 详情增强 |
| T13 编译验证 | ✅ 完成 | 后端mvn compile + 前端vite build 均通过 |

## 实现详情

### 数据库变更

**主表 `merchant_renovation` 新增 11 字段：**
- `renovation_type` - 装修类型（STANDARD/SIMPLE/MAJOR）
- `renovation_budget` - 装修预算（万元）
- `merchant_contact` / `merchant_contact_phone` - 商户联系人
- `construction_permit` - 施工许可证号
- `entry_notice_confirmed` - 进场须知确认
- `entry_remark` - 进场备注
- `acceptance_checklist` - 验收检查项 JSON
- `rectification_deadline` - 整改期限
- `license_checklist` - 证照核验 JSON
- `opening_remark` - 开业备注

**新增子表 `renovation_fee`（装修费用记录）：**
- 简化设计：仅记录费用项目、金额、是否可退
- 不含收款/退款操作字段（由财务模块负责）
- 引用 `base_fee_item` 费用项目配置表

**新增子表 `renovation_progress`（施工进度/整改记录）：**
- 支持 PROGRESS（施工进度）和 RECTIFICATION（整改通知）两种类型

### 后端变更

**新增文件：**
- `entity/RenovationFee.java` - 费用记录实体
- `entity/RenovationProgress.java` - 进度记录实体
- `mapper/RenovationFeeMapper.java` + XML
- `mapper/RenovationProgressMapper.java` + XML
- `service/IRenovationFeeService.java` + Impl
- `service/IRenovationProgressService.java` + Impl

**修改文件：**
- `entity/MerchantRenovation.java` - 新增 11 个字段
- `mapper/MerchantRenovationMapper.xml` - 更新 resultMap 和 SELECT
- `service/IRenovationService.java` - confirmOpening 签名增加 extraInfo
- `service/impl/RenovationServiceImpl.java` - 进场/验收/开业逻辑增强
- `controller/RenovationController.java` - 新增费用和进度 REST 端点

**新增 API 端点：**
- `GET /{renovationId}/fees` - 查询费用列表
- `POST /{renovationId}/fees` - 批量保存费用
- `GET /{renovationId}/progress` - 查询进度列表
- `POST /{renovationId}/progress` - 添加进度记录
- `POST /{renovationId}/rectification` - 发送整改通知

### 前端变更

**API 新增：** `getRenovationFees`, `saveRenovationFees`, `getRenovationProgress`, `addRenovationProgress`, `addRectification`

**i18n 新增约 60 个 key：** 涵盖装修类型、费用管理、施工进度、整改通知、验收检查项、证照核验等

**页面增强：**
1. **列表页** - 新增"装修类型"列，装修中状态增加"更新进度"和"发送整改通知"操作
2. **新建/编辑弹窗** - 新增装修类型(必填)、预算、商户联系人(必填)、联系电话(必填)
3. **核准进场弹窗** - 新增装修公司、施工许可证号、进场须知勾选(必选)、进场备注、装修费用表格
4. **更新进度弹窗(新增)** - 施工进度阶段下拉 + 进度说明
5. **整改通知弹窗(新增)** - 整改问题 + 整改期限
6. **完工验收弹窗** - 新增5项验收检查清单(全选才可通过)、整改期限(驳回时)、验收备注
7. **确认开业弹窗** - 新增3项证照核验(营业执照必选)、开业备注
8. **详情弹窗** - 新增施工进度时间线、费用明细表、验收检查结果展示、证照核验结果展示

## 待办事项（需用户操作）

1. **执行SQL迁移脚本** `backend/sql/28_renovation_enhancement.sql`
2. **重启后端服务**（已在后台启动）
3. 验证页面功能是否正常
