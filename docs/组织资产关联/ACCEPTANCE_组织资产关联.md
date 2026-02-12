# ACCEPTANCE - 组织资产关联

## 任务完成情况

| 任务 | 状态 | 负责人 | 改动文件 |
|------|------|--------|----------|
| T1: 后端实体+Service组织过滤 | 完成 | backend-dev | 4个文件 |
| T2: OrgSelector组件+API确认 | 完成 | frontend-dev | 1个新建文件 |
| T3: 资产总览页面集成 | 完成 | frontend-dev | 2个文件 |
| T4: 招商工作台改造 | 完成 | backend-dev | 2个文件 |

## 改动文件清单

### 后端（3个文件修改）

1. **`backend/.../entity/AssetBuilding.java`**
   - 新增 `@TableField("primary_dept_id") private Long orgId` 字段

2. **`backend/.../service/IAssetBuildingService.java`**
   - `getBuildingPage()` 增加 `Long orgId` 参数
   - `getAllBuildings()` 增加 `Long orgId` 参数

3. **`backend/.../service/impl/AssetBuildingServiceImpl.java`**
   - `getBuildingPage()` 添加 `.eq(orgId != null, AssetBuilding::getOrgId, orgId)` 过滤
   - `getAllBuildings()` 添加 `.eq(orgId != null, AssetBuilding::getOrgId, orgId)` 过滤

4. **`backend/.../controller/AssetBuildingController.java`**
   - `/page` 和 `/list` 接口增加 `@RequestParam(required = false) Long orgId`
   - `/create` 接口自动填充 `SecurityUtils.getCurrentOrgId()`

### 前端（4个文件修改 + 1个新建）

5. **`frontend/src/components/OrgSelector/index.vue`** [新建]
   - 总公司用户：el-select 下拉选择门店
   - 门店用户：只读显示组织名
   - v-model 双向绑定，change 事件返回 org 对象

6. **`frontend/src/views/asset/index.vue`**
   - 导入 OrgSelector 组件，增加 selectedOrgId 状态
   - 头部增加组织选择器，传递 orgId 给 BuildingPanel
   - 组织切换时清空 selectedBuildingId

7. **`frontend/src/views/asset/components/BuildingPanel.vue`**
   - 增加 orgId prop
   - loadBuildings() 传递 orgId 参数
   - watch orgId 变化重新加载

8. **`frontend/src/stores/merchantWorkbench.js`**
   - 增加 currentBuildingId、buildings、floors 状态
   - 增加 loadBuildings()、loadFloors()、switchBuilding() actions
   - import getBuildingList 和 getFloorsByBuildingId

9. **`frontend/src/views/merchant/workbench/components/LayerToolbar.vue`**
   - 删除硬编码 floorOptions
   - 改为楼栋+楼层两级 el-select
   - onMounted 自动加载楼栋

## 验收标准达成

- [x] 总公司用户进入资产总览，可下拉选择不同门店，楼栋列表随之切换
- [x] 门店用户进入资产总览，自动显示当前门店楼栋，无需选择器
- [x] 新建楼栋自动关联当前用户组织（primary_dept_id 自动赋值）
- [x] 招商工作台：楼栋+楼层两级选择，加载真实数据替代硬编码
- [x] 数据隔离：传 orgId 时仅返回该组织楼栋
- [x] 兼容性：orgId 为空时返回全量数据（历史楼栋可见）
