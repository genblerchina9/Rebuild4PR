# 组织-资产绑定关系修复 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复组织与资产的绑定关系，使不同门店只能看到并操作自己所属组织的资产。

**Architecture:** 在子资产创建时通过所属建筑物的 `primary_dept_id` 自动继承组织归属写入数据库；查询时在 Controller 层显式过滤 `primary_dept_id`；前端建筑物表单根据用户组织层级展示组织选择（总部可选，门店只读）；历史数据通过 SQL 补填。

**Tech Stack:** Java 8 + MyBatis-Plus + Spring Boot (后端), Vue 3 + Element Plus (前端), MySQL (数据库)

**Design Spec:** `docs/superpowers/specs/2026-03-31-org-asset-binding-fix-design.md`

---

## Task 1: 实体类添加 primary_dept_id 字段

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/AssetFloor.java:126` (在 building 字段前)
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/AssetShop.java:167` (在 building 字段前)
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/AssetAdvertising.java:148` (在 building 字段前)
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/AssetSharedSpace.java:148` (在 building 字段前)

- [ ] **Step 1: AssetFloor.java 添加 orgId 字段**

在 `AssetFloor.java` 第 119 行（`remark` 字段之后、`building` 字段之前）插入：

```java
    /**
     * 所属组织ID（映射 primary_dept_id 字段）
     */
    @TableField("primary_dept_id")
    private Long orgId;
```

- [ ] **Step 2: AssetShop.java 添加 orgId 字段**

在 `AssetShop.java` 第 161 行（`remark` 字段之后、`building` 字段之前）插入：

```java
    /**
     * 所属组织ID（映射 primary_dept_id 字段）
     */
    @TableField("primary_dept_id")
    private Long orgId;
```

- [ ] **Step 3: AssetAdvertising.java 添加 orgId 字段**

在 `AssetAdvertising.java` 第 143 行（`remark` 字段之后、`building` 字段之前）插入：

```java
    /**
     * 所属组织ID（映射 primary_dept_id 字段）
     */
    @TableField("primary_dept_id")
    private Long orgId;
```

- [ ] **Step 4: AssetSharedSpace.java 添加 orgId 字段**

在 `AssetSharedSpace.java` 第 143 行（`remark` 字段之后、`building` 字段之前）插入：

```java
    /**
     * 所属组织ID（映射 primary_dept_id 字段）
     */
    @TableField("primary_dept_id")
    private Long orgId;
```

- [ ] **Step 5: 编译验证**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 6: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/AssetFloor.java \
        backend/src/main/java/com/mallmanagesystem/entity/AssetShop.java \
        backend/src/main/java/com/mallmanagesystem/entity/AssetAdvertising.java \
        backend/src/main/java/com/mallmanagesystem/entity/AssetSharedSpace.java
git commit -m "feat: add primary_dept_id (orgId) field to asset sub-entities"
```

---

## Task 2: 后端 — 子资产创建时自动继承组织

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetFloorServiceImpl.java:196` (在设置默认值区域)
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetShopServiceImpl.java:161` (在设置默认值区域)
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetAdvertisingServiceImpl.java` (create 方法)
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetSharedSpaceServiceImpl.java` (create 方法)

- [ ] **Step 1: AssetFloorServiceImpl — 楼层创建时继承建筑物组织**

在 `AssetFloorServiceImpl.java` 的 `createFloor` 方法中，第 196 行（`if (floor.getTotalArea() == null)` 之前）插入：

```java
            // 继承建筑物的组织ID
            if (floor.getOrgId() == null && building.getOrgId() != null) {
                floor.setOrgId(building.getOrgId());
            }
```

注意：`building` 变量已在第 174 行通过 `assetBuildingMapper.selectById(floor.getBuildingId())` 获取。

- [ ] **Step 2: AssetShopServiceImpl — 铺位创建时继承楼层/建筑物组织**

在 `AssetShopServiceImpl.java` 的 `createShop` 方法中，第 161 行（`if (!StringUtils.hasText(shop.getStatus()))` 之前）插入：

```java
            // 继承所属建筑物的组织ID（通过楼层追溯）
            if (shop.getOrgId() == null) {
                if (floor.getOrgId() != null) {
                    shop.setOrgId(floor.getOrgId());
                } else if (building.getOrgId() != null) {
                    shop.setOrgId(building.getOrgId());
                }
            }
```

注意：`building` 在第 140 行获取，`floor` 在第 146 行获取，均已存在。

- [ ] **Step 3: AssetAdvertisingServiceImpl — 广告位创建时继承组织**

在 `AssetAdvertisingServiceImpl.java` 的 create 方法中，找到设置默认值的区域，在第一个默认值设置之前插入：

```java
            // 继承所属建筑物的组织ID
            if (advertising.getOrgId() == null && building != null && building.getOrgId() != null) {
                advertising.setOrgId(building.getOrgId());
            }
```

注意：需确认 create 方法中已有 `building` 变量（需先通过 buildingId 查询获取）。如果方法中没有查询 building，则需新增查询：
```java
            AssetBuilding building = assetBuildingMapper.selectById(advertising.getBuildingId());
```

- [ ] **Step 4: AssetSharedSpaceServiceImpl — 共享空间创建时继承组织**

同 Step 3 模式，在 create 方法的默认值设置区域前插入相同的继承逻辑：

```java
            // 继承所属建筑物的组织ID
            if (sharedSpace.getOrgId() == null && building != null && building.getOrgId() != null) {
                sharedSpace.setOrgId(building.getOrgId());
            }
```

- [ ] **Step 5: 编译验证**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 6: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/impl/AssetFloorServiceImpl.java \
        backend/src/main/java/com/mallmanagesystem/service/impl/AssetShopServiceImpl.java \
        backend/src/main/java/com/mallmanagesystem/service/impl/AssetAdvertisingServiceImpl.java \
        backend/src/main/java/com/mallmanagesystem/service/impl/AssetSharedSpaceServiceImpl.java
git commit -m "feat: auto-inherit orgId from building when creating sub-assets"
```

---

## Task 3: 后端 — 建筑物 Controller 总部可选组织逻辑

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/AssetBuildingController.java:93-109` (createBuilding 方法)

- [ ] **Step 1: 修改 createBuilding 方法，增加总部用户组织选择逻辑**

将 `AssetBuildingController.java` 第 95-98 行的：

```java
            // 自动填充当前用户的组织ID
            if (building.getOrgId() == null) {
                building.setOrgId(SecurityUtils.getCurrentOrgId());
            }
```

替换为：

```java
            // 组织归属逻辑
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (building.getOrgId() == null) {
                // 未指定组织：使用当前用户的组织
                building.setOrgId(SecurityUtils.getCurrentOrgId());
            } else if (orgLevel == null || orgLevel != 1) {
                // 非总部用户不允许指定组织，强制使用当前用户的组织
                building.setOrgId(SecurityUtils.getCurrentOrgId());
            }
            // 总部用户（orgLevel==1）指定了组织则使用指定的值
```

- [ ] **Step 2: 编译验证**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/AssetBuildingController.java
git commit -m "feat: allow HQ users to specify org when creating building"
```

---

## Task 4: 后端 — 子资产查询时添加组织过滤

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/AssetFloorController.java` (page/list 方法)
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/AssetShopController.java` (page/list 方法)
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/AssetAdvertisingController.java` (page/list 方法)
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/AssetSharedSpaceController.java` (page/list 方法)

每个 Controller 的 page 和 list 方法都需添加 `@RequestParam(required = false) Long orgId` 参数，并在调用 Service 前计算 `effectiveOrgId`，传入 Service 查询条件。

- [ ] **Step 1: AssetFloorController — 添加 orgId 参数和过滤**

修改 page 方法签名，添加 `@RequestParam(required = false) Long orgId` 参数，并在方法体开头添加：

```java
            Long effectiveOrgId = orgId;
            Integer orgLevel = SecurityUtils.getCurrentOrgLevel();
            if (orgLevel != null && orgLevel != 1) {
                effectiveOrgId = SecurityUtils.getCurrentOrgId();
            }
```

将 `effectiveOrgId` 传入 Service 调用。在 Service 的查询 Wrapper 中加入：

```java
if (effectiveOrgId != null) {
    queryWrapper.eq(AssetFloor::getOrgId, effectiveOrgId);
}
```

同时在文件顶部添加 import：
```java
import com.mallmanagesystem.util.SecurityUtils;
```

对 list 方法（getAllFloors）做同样的处理。

- [ ] **Step 2: AssetShopController — 添加 orgId 参数和过滤**

与 Step 1 同样的模式。添加 import、参数和过滤逻辑。

- [ ] **Step 3: AssetAdvertisingController — 添加 orgId 参数和过滤**

与 Step 1 同样的模式。

- [ ] **Step 4: AssetSharedSpaceController — 添加 orgId 参数和过滤**

与 Step 1 同样的模式。

- [ ] **Step 5: 编译验证**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 6: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/AssetFloorController.java \
        backend/src/main/java/com/mallmanagesystem/controller/AssetShopController.java \
        backend/src/main/java/com/mallmanagesystem/controller/AssetAdvertisingController.java \
        backend/src/main/java/com/mallmanagesystem/controller/AssetSharedSpaceController.java
git commit -m "feat: add org-based data filtering to sub-asset controllers"
```

---

## Task 5: 前端 — 建筑物表单添加组织字段

**Files:**
- Modify: `frontend/src/views/asset/components/BuildingForm.vue:98-213` (script 区域)

- [ ] **Step 1: 添加依赖导入和响应式数据**

在 `BuildingForm.vue` 第 99 行的 import 之后，添加：

```javascript
import { useUserStore } from '@/stores/user'
import { getOrgsForSelect } from '@/api/organization'
```

在 `const { t } = useI18n()` 之后添加：

```javascript
const userStore = useUserStore()
const orgOptions = ref([])
const isHQUser = computed(() => userStore.orgLevel === 1 || userStore.orgLevel === '1')
```

- [ ] **Step 2: formData 添加 orgId 字段**

在 `formData` 定义（第 114 行）中添加 `orgId` 字段。同时在 `resetForm` 函数（第 166 行）中也添加。

修改 `formData` 为：

```javascript
const formData = ref({
  orgId: null,
  buildingName: '',
  buildingCode: '',
  // ... 其他字段不变
})
```

修改 `resetForm` 中为：

```javascript
function resetForm() {
  formData.value = {
    orgId: isHQUser.value ? null : userStore.orgId,
    buildingName: '',
    buildingCode: '',
    // ... 其他字段不变
  }
  formRef.value?.clearValidate()
}
```

- [ ] **Step 3: 模板中添加组织字段**

在表单的第一个 `<el-row>` 之前（第 15 行之前），添加组织选择行：

```vue
<el-row :gutter="20">
  <el-col :span="12">
    <el-form-item label="所属组织" prop="orgId">
      <!-- 总部用户：下拉选择 -->
      <el-select
        v-if="isHQUser"
        v-model="formData.orgId"
        placeholder="请选择所属组织"
        style="width: 100%"
        :teleported="false"
      >
        <el-option
          v-for="org in orgOptions"
          :key="org.id"
          :label="org.orgName"
          :value="org.id"
        />
      </el-select>
      <!-- 门店用户：只读展示 -->
      <el-input
        v-else
        :model-value="userStore.orgName"
        disabled
      />
    </el-form-item>
  </el-col>
</el-row>
```

- [ ] **Step 4: open 方法中加载组织列表和设置默认值**

在 `open` 函数（第 147 行）中，添加组织列表加载逻辑：

```javascript
function open(id) {
  buildingId.value = id
  dialogVisible.value = true

  // 总部用户加载组织列表
  if (isHQUser.value && orgOptions.value.length === 0) {
    getOrgsForSelect().then(res => {
      orgOptions.value = res.data || []
    })
  }

  if (id) {
    loadBuildingData(id)
  } else {
    resetForm()
  }
}
```

- [ ] **Step 5: formRules 添加 orgId 校验（可选）**

如果要求总部用户必须选择组织，在 `formRules` 中添加：

```javascript
orgId: [
  { required: true, message: '请选择所属组织', trigger: 'change' }
]
```

如果总部不强制选择也可以（后端兜底），则跳过此步。

- [ ] **Step 6: 前端编译验证**

Run: `cd D:/Rebuild4PR/frontend && npx vite build --mode development`
Expected: BUILD SUCCESS

- [ ] **Step 7: 提交**

```bash
git add frontend/src/views/asset/components/BuildingForm.vue
git commit -m "feat: add org selection to building form (select for HQ, readonly for store)"
```

---

## Task 6: 历史数据修复 SQL

**Files:**
- Create: `backend/src/main/resources/sql/org_asset_binding_fix.sql`

- [ ] **Step 1: 创建数据修复 SQL 脚本**

创建文件 `backend/src/main/resources/sql/org_asset_binding_fix.sql`：

```sql
-- ============================================================
-- 组织-资产绑定关系修复：历史数据补填 primary_dept_id
-- 执行前请备份相关表数据
-- ============================================================

-- 1. 楼层：通过 building_id 关联建筑物继承组织
UPDATE asset_floor f
  JOIN asset_building b ON f.building_id = b.id
  SET f.primary_dept_id = b.primary_dept_id
  WHERE f.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 2. 铺位：通过 floor → building 关联链继承组织
UPDATE asset_shop s
  JOIN asset_floor f ON s.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET s.primary_dept_id = b.primary_dept_id
  WHERE s.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 3. 广告位：通过 floor → building 关联链继承组织
UPDATE asset_advertising a
  JOIN asset_floor f ON a.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET a.primary_dept_id = b.primary_dept_id
  WHERE a.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 4. 共享空间：通过 floor → building 关联链继承组织
UPDATE asset_shared_space ss
  JOIN asset_floor f ON ss.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET ss.primary_dept_id = b.primary_dept_id
  WHERE ss.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 验证查询：检查是否还有未绑定组织的子资产
SELECT 'asset_floor' AS table_name, COUNT(*) AS unbound_count
  FROM asset_floor WHERE primary_dept_id IS NULL
UNION ALL
SELECT 'asset_shop', COUNT(*)
  FROM asset_shop WHERE primary_dept_id IS NULL
UNION ALL
SELECT 'asset_advertising', COUNT(*)
  FROM asset_advertising WHERE primary_dept_id IS NULL
UNION ALL
SELECT 'asset_shared_space', COUNT(*)
  FROM asset_shared_space WHERE primary_dept_id IS NULL;
```

- [ ] **Step 2: 执行修复 SQL（需用户确认后执行）**

此 SQL 需在数据库上手动执行（mysql-query skill 只允许 SELECT）。
需提示用户：**请手动在数据库中执行此 SQL 脚本。**

- [ ] **Step 3: 验证修复结果**

Run (mysql-query):
```sql
SELECT 'asset_floor' AS t, COUNT(*) AS total, SUM(CASE WHEN primary_dept_id IS NOT NULL THEN 1 ELSE 0 END) AS bound FROM asset_floor
UNION ALL
SELECT 'asset_shop', COUNT(*), SUM(CASE WHEN primary_dept_id IS NOT NULL THEN 1 ELSE 0 END) FROM asset_shop
UNION ALL
SELECT 'asset_advertising', COUNT(*), SUM(CASE WHEN primary_dept_id IS NOT NULL THEN 1 ELSE 0 END) FROM asset_advertising
UNION ALL
SELECT 'asset_shared_space', COUNT(*), SUM(CASE WHEN primary_dept_id IS NOT NULL THEN 1 ELSE 0 END) FROM asset_shared_space
```
Expected: 所有表的 bound 数应等于 total 数

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/resources/sql/org_asset_binding_fix.sql
git commit -m "feat: add SQL script to fix historical asset org binding data"
```

---

## Task 7: 整体验证

- [ ] **Step 1: 后端编译**

Run: `cd D:/Rebuild4PR/backend && rm -rf target && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 2: 前端编译**

Run: `cd D:/Rebuild4PR/frontend && npx vite build --mode development`
Expected: BUILD SUCCESS

- [ ] **Step 3: 重启后端服务**

```bash
powershell -Command "Get-Process java | Stop-Process -Force"
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && nohup mvn spring-boot:run -q > logs/startup.log 2>&1 &
```

等待 15 秒后 curl 验证健康状态。

- [ ] **Step 4: 功能验证清单**

- [ ] 门店用户登录 → 资产列表只显示本组织数据
- [ ] 总部用户登录 → 资产列表显示所有组织数据
- [ ] 总部用户创建建筑物 → 可选择目标组织
- [ ] 门店用户创建建筑物 → 组织固定只读
- [ ] 创建楼层 → 自动继承建筑物组织
- [ ] 创建铺位 → 自动继承建筑物组织
- [ ] 创建广告位 → 自动继承建筑物组织
- [ ] 创建共享空间 → 自动继承建筑物组织

---

## 依赖关系

```
Task 1 (实体字段) ──→ Task 2 (创建继承) ──→ Task 4 (查询过滤)
                  ──→ Task 6 (数据修复)
Task 3 (建筑物Controller) 独立
Task 5 (前端表单) 独立
Task 7 (整体验证) 依赖 Task 1-6 全部完成
```

可并行：Task 1 → Task 2（串行）, Task 3, Task 5, Task 6 之间可并行。
