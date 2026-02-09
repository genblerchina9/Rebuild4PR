# 招商政策完善 - 待办事项

## 必须执行（部署前）

### 1. 执行数据库变更 SQL
```bash
# 在 MySQL 中执行
mysql -u root -p mall_manage_system < database/sql/60_merchant_policy_enhancement.sql
```

**内容：**
- `base_asset_type` 表新增 `policy_field_groups` JSON字段
- 5种资源类型写入字段组配置
- `merchant_policy` 表新增约20个业务字段

### 2. 验证 base_asset_type 初始数据
确认数据库中已有5种资源类型的初始数据（SHOP/ADVERTISING/SHARED_SPACE/PARKING/WAREHOUSE），可通过以下SQL验证：
```sql
SELECT id, type_name, type_code, policy_field_groups FROM base_asset_type WHERE deleted = 0;
```

### 3. 菜单权限配置
确认后台 `sys_menu` 表中已有招商政策管理的菜单及按钮权限：
- `merchant:policy:list` — 列表查看
- `merchant:policy:query` — 详情查看
- `merchant:policy:add` / `merchant:policy:create` — 新增
- `merchant:policy:edit` / `merchant:policy:update` — 修改
- `merchant:policy:remove` / `merchant:policy:delete` — 删除

## 建议优化（后续迭代）

### 4. 前端 API 路径修复
`PolicySelectDialog.vue`（工作台）调用 `getActivePolicies()` 请求 `/merchant/policy/active`，但后端端点是 `/merchant/policy/effective`，存在路径不一致（这是历史问题，非本次引入）。

### 5. 字段组配置管理界面
当前字段组配置（`policy_field_groups`）直接存储在数据库中，后续可考虑增加一个管理界面，让运营人员自助配置各资源类型的策略字段组合。

### 6. 数据迁移
如果已有历史 `merchant_policy` 数据，需要将旧数据的 `business_type_id` 映射到对应的 `asset_type_id`。
