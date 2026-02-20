# TODO - 招商管理全流程待办事项

> 更新时间: 2026-02-15

## 需要配置/操作的事项

### 1. 数据库SQL执行
已生成的SQL文件需在目标数据库中执行（如尚未执行）：
- `backend/src/main/resources/sql/23_merchant_menu_extend.sql` - 菜单注册
- `backend/src/main/resources/sql/24_merchant_renovation.sql` - 装修管理建表
- `backend/src/main/resources/sql/25_merchant_brand_extend.sql` - 品牌字段扩展
- `backend/src/main/resources/sql/26_contract_attachments.sql` - 合同附件字段

### 2. 权限分配
新增的权限标识需在角色管理中分配给对应角色：
- `merchant:placement:*` - 模拟落位权限
- `merchant:businessPlan:*` - 业态规划权限
- `operation:renovation:*` - 装修管理权限
- `merchant:contract:approve` - 合同审批权限

### 3. 文件上传服务
合同附件上传依赖 `/api/file/upload` 接口。请确认：
- 该接口已实现且可用
- 文件存储路径已配置
- 上传大小限制（当前前端设为20MB）与后端一致

### 4. 合同审批 → 工作流引擎对接
当前 `ContractApprovalServiceImpl.java` 为桩实现（直接变更状态）。
对接工作流引擎时需修改的位置已用 `TODO` 注释标记：
- `submitForApproval()`: 调用 `workflowService.startProcess()`
- `approve()`: 调用 `workflowService.completeTask("APPROVE")`
- `reject()`: 调用 `workflowService.completeTask("REJECT")`

### 5. 合同管理菜单入口
`/contract/rent` 路径的页面和API均已存在，但可能缺少数据库菜单入口。
如需在侧边栏显示"合同管理"菜单，需手动添加 `sys_menu` 记录。

---

## 功能增强建议（非阻塞）

### 短期
- [ ] 装修管理增加附件上传（装修图纸、许可证照片）
- [ ] 模拟落位增加拖拽排列功能（在画布上直接拖品牌到铺位）
- [ ] 业态规划增加饼图/环形图可视化
- [ ] 品牌管理增加Logo上传功能

### 中期
- [ ] 合同到期预警（提前30/60/90天自动通知）
- [ ] 经营状况图层实现（当前为预留功能）
- [ ] 账单缴费模块实现
- [ ] 洽谈记录增加跟进提醒功能

### 长期
- [ ] 完整工作流审批引擎对接
- [ ] 数据报表与BI看板
- [ ] 移动端适配
