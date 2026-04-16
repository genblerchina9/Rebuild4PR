-- 新增写字间资产类型（招商政策专项配置）
-- 字段组: basic + rent + management + lease_term + incentive + increment + coefficient + operation + restriction_simple
-- 其中 basic/rent/management/lease_term/incentive/increment 已在 PolicyForm 中手动展示
-- 动态展示的: coefficient(系数设置) + operation(经营要求) + restriction_simple(限制条件)
-- 注意: id 使用 bigint，此处取一个不冲突的大数

INSERT INTO base_asset_type (
  id, type_name, type_code, parent_id, area_required, rent_required,
  policy_field_groups,
  sort_order, status, deleted,
  create_by, update_by, remark
) VALUES (
  6, '写字间', 'OFFICE_SPACE', 0, 1, 1,
  '["basic", "rent", "management", "lease_term", "incentive", "increment", "coefficient", "operation", "restriction_simple"]',
  6, 1, 0,
  'system', 'system', '写字楼办公空间'
);
