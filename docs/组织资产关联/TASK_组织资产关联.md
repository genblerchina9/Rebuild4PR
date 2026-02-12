# TASK - 组织资产关联

## 任务依赖图

```mermaid
graph TD
    T1[T1: 后端实体+Service改造] --> T3[T3: 前端API层更新]
    T2[T2: 前端OrgSelector组件] --> T4[T4: 资产总览页面集成]
    T3 --> T4
    T3 --> T5[T5: 招商工作台改造]
    T1 --> T6[T6: 集成验证]
    T4 --> T6
    T5 --> T6
```

## 子任务清单

---

### T1: 后端 - AssetBuilding 实体 + Service 组织过滤

**负责人**：backend-dev

**输入契约**：
- 数据库已有 `primary_dept_id` 字段
- SecurityUtils 可获取当前用户 orgId
- 现有 AssetBuildingController/Service/Mapper 代码

**实现内容**：

1. **AssetBuilding.java** 增加字段：
   ```java
   @TableField("primary_dept_id")
   private Long orgId;
   ```

2. **AssetBuildingServiceImpl.java** 修改：
   - `getAllBuildings()` 增加 orgId 参数过滤
   - `getBuildingPage()` 查询条件增加 orgId
   - `createBuilding()` 自动填充 orgId（从 SecurityUtils 获取）

3. **AssetBuildingController.java** 修改：
   - `/list` 接口增加可选 `orgId` 参数
   - `/page` 接口增加可选 `orgId` 参数
   - `/create` 接口自动赋值 orgId

**输出契约**：
- GET `/asset/building/list?orgId=xxx` 按组织过滤
- POST `/asset/building/create` 自动关联组织
- orgId 为空时返回全量数据（兼容）

**验收标准**：
- 传 orgId 参数时仅返回该组织的楼栋
- 不传 orgId 时返回全量数据
- 创建楼栋时 primary_dept_id 自动赋值

---

### T2: 前端 - OrgSelector 组织选择器组件

**负责人**：frontend-dev

**输入契约**：
- 已有 `@/api/organization.js` 提供 `getOrgList()`、`getOrgTree()` API
- 用户 store 有 orgId, orgLevel, orgName

**实现内容**：

创建 `frontend/src/components/OrgSelector/index.vue`：
- 总公司用户(orgLevel=1)：显示 el-select 下拉，选项为 level=2 的门店列表
- 门店用户(orgLevel=2)：显示当前组织名称（文本，不可切换）
- Props: `modelValue`（v-model 绑定 orgId）
- Emit: `update:modelValue`、`change`（返回完整 org 对象）
- 组件自动根据 userStore.orgLevel 决定渲染模式

**输出契约**：
- 组件可用 `<OrgSelector v-model="selectedOrgId" @change="handleOrgChange" />`
- change 事件返回 `{ id, orgName, orgCode, orgLevel }`

**验收标准**：
- 总公司用户看到门店下拉列表
- 门店用户看到只读组织名
- v-model 正确双向绑定

---

### T3: 前端 - API 层更新

**负责人**：frontend-dev

**输入契约**：
- T1 后端接口已支持 orgId 参数

**实现内容**：

1. **`@/api/asset/building.js`** 修改：
   ```javascript
   // getBuildingList 增加 params 参数
   export function getBuildingList(params) {
     return request({
       url: '/asset/building/list',
       method: 'get',
       params  // 支持 { orgId: xxx }
     })
   }
   ```

2. **`@/api/asset/floor.js`** 确认已支持 buildingId 参数查询楼层

**输出契约**：
- `getBuildingList({ orgId })` 可按组织过滤
- 楼层查询 API 可按楼栋过滤

**验收标准**：
- API 调用传参正确
- 返回数据格式不变

---

### T4: 前端 - 资产总览页面集成

**负责人**：frontend-dev

**输入契约**：
- T2 OrgSelector 组件可用
- T3 API 层已支持 orgId 过滤

**实现内容**：

1. **`asset/index.vue`** 修改：
   - 页面头部增加 OrgSelector
   - 选择组织后传递 orgId 给 BuildingPanel
   - 门店用户自动使用 userStore.orgId

2. **`BuildingPanel.vue`** 修改：
   - 增加 `orgId` prop
   - `loadBuildings()` 传递 orgId 参数：`getBuildingList({ orgId: props.orgId })`
   - watch orgId 变化时重新加载

**输出契约**：
- 资产总览页面顶部显示组织选择器
- 选择组织后楼栋列表自动刷新

**验收标准**：
- 总公司用户选择不同门店，楼栋列表切换正确
- 门店用户自动显示本门店楼栋
- 切换组织时清空已选楼栋和右侧面板

---

### T5: 前端 - 招商工作台改造

**负责人**：frontend-dev

**输入契约**：
- T3 API 层已支持
- 已有 `@/api/asset/floor.js` 查询楼层

**实现内容**：

1. **`merchantWorkbench.js` Store** 修改：
   - 增加 `currentBuildingId` 状态
   - 增加 `buildings` 和 `floors` 数据
   - 增加 `loadBuildings(orgId)` 和 `loadFloors(buildingId)` actions
   - `switchBuilding(buildingId)` → 加载楼层 → 自动选第一个楼层

2. **`LayerToolbar.vue`** 修改：
   - 删除硬编码 floorOptions
   - 增加楼栋 el-select（从 store 获取 buildings）
   - 楼层 el-select 数据从 store 获取 floors
   - 选择楼栋时自动加载楼层列表
   - 组件初始化时自动加载楼栋数据

**输出契约**：
- 工具栏显示：[楼栋选择] [楼层选择] ... [筛选] [刷新] [全屏]
- 选楼栋 → 加载楼层 → 选楼层 → 加载资产

**验收标准**：
- 工具栏显示真实楼栋和楼层数据
- 选择楼栋后楼层列表更新
- 选择楼层后画布加载对应资产

---

### T6: 集成验证

**负责人**：team-lead

**实现内容**：
1. 验证后端接口 orgId 过滤生效
2. 验证资产总览组织选择 → 楼栋 → 楼层 → 资产链路
3. 验证招商工作台楼栋 → 楼层 → 资产链路
4. 验证数据权限隔离

**验收标准**：
- 参见 CONSENSUS 文档验收标准全部通过

---

## 复杂度评估

| 任务 | 改动量 | 文件数 | 复杂度 |
|------|--------|--------|--------|
| T1 后端实体+Service | ~40行 | 3 | 低 |
| T2 OrgSelector 组件 | ~100行 | 1(新建) | 低 |
| T3 API 层更新 | ~10行 | 1-2 | 低 |
| T4 资产总览集成 | ~50行 | 2 | 中 |
| T5 招商工作台改造 | ~100行 | 2 | 中 |
| T6 集成验证 | - | - | 低 |

**总计**：约300行改动，6-8个文件，预计改动可控。
