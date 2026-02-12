# TODO - 组织资产关联

## 待办事项

### 1. 后端服务重启
代码已修改，需要重启后端服务使改动生效：
```bash
# 在项目根目录
cd backend && mvn spring-boot:run
```

### 2. 现有楼栋数据补充 orgId
当前3栋楼的 `primary_dept_id` 均为 NULL，需要手动更新关联到具体组织：
```sql
-- 示例：将楼栋关联到北京门店（orgId=1001）
UPDATE asset_building SET primary_dept_id = 1001 WHERE id = 1;
UPDATE asset_building SET primary_dept_id = 1001 WHERE id = 2;
UPDATE asset_building SET primary_dept_id = 1001 WHERE id = 2021140761199144962;
```

### 3. SecurityUtils.getCurrentOrgId() 验证
确认 `SecurityUtils` 类中是否已有 `getCurrentOrgId()` 方法。如果没有，需要补充：
```java
public static Long getCurrentOrgId() {
    // 从 JWT 或 SecurityContext 获取当前用户的 orgId
}
```

### 4. 前端功能验证
- 用不同组织级别的用户登录测试（总公司 vs 门店）
- 验证 OrgSelector 下拉是否正确加载 level=2 门店列表
- 验证招商工作台楼栋→楼层选择链是否顺畅

### 5. 后续模块扩展（规划）
以下模块后续也需要增加组织数据权限过滤：
- 合同管理：按组织过滤合同列表
- 招商政策：按组织过滤政策列表
- 物业管理：按组织过滤物业数据
- 报表统计：按组织维度汇总数据
