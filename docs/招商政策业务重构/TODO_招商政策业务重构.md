# 招商政策业务重构 - 待办事项

## 必须执行

### 1. 执行数据库迁移脚本
```bash
# 在 MySQL 中执行
source database/sql/70_merchant_policy_refactor.sql
```
- 为 `merchant_policy` 表新增 5 个字段 (`org_id`, `year`, `policy_level`, `parent_policy_id`, `asset_id`)
- 创建 3 个索引

### 2. 存量数据处理
已有的 merchant_policy 数据需要设置默认值：
```sql
-- 将已有政策标记为大政策
UPDATE merchant_policy SET policy_level = 0 WHERE policy_level IS NULL;
-- 如果需要关联到特定项目，需手动设置 org_id
```

### 3. 菜单权限配置
如果 `merchant:policy:add` / `merchant:policy:create` 权限标识不一致，需确认：
- 前端页面使用 `v-hasPermi="['merchant:policy:add']"` 和 `['merchant:policy:edit']`
- 后端 Controller 使用 `@PreAuthorize("hasAuthority('merchant:policy:create')")` 和 `merchant:policy:update`
- 确认数据库菜单表中两组权限标识都已配置

## 可选优化

### 4. 资源定价页面增强
- 当前"对比基准"列仅对比 `standardRent`，可扩展为对比更多字段
- 可增加"从大政策同步"功能（将大政策最新值重新覆盖到资源政策）
- 可增加资源政策的批量编辑功能

### 5. 多资源类型支持
- 当前可用资源查询仅查 `asset_shop` 表（铺位）
- 如需支持广告位、停车位等资源类型，需扩展 `selectAvailableAssets` SQL 查询
