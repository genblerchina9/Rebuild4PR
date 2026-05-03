# 资产总览功能增强实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 资产总览页面三项增强：1) 新增资产按钮权限控制 2) 建筑物/楼层/资产面积三级管控 3) 建筑物和楼层编码自动生成

**Architecture:** 前端在选择具体楼层后才亮起新增资产按钮；后端在创建/修改楼层时校验楼层总面积≤建筑物总面积，创建/修改资产时校验资产面积≤楼层可租面积；建筑物和楼层编码改由后端基于 sys_code_rule 系统自动生成，编码格式带组织维度（建筑物：`{ORG_CODE}-BLD-{SEQ}`，楼层：`{BUILDING_CODE}-FLR-{SEQ}`），避免跨组织编码冲突

**Tech Stack:** Spring Boot (MyBatis-Plus), Vue 3 (Element Plus), MySQL

---

## 文件影响范围

| 文件 | 职责 |
|------|------|
| `backend/.../service/impl/AssetBuildingServiceImpl.java` | 新增编码自动生成 + 面积校验逻辑 |
| `backend/.../service/impl/AssetFloorServiceImpl.java` | 新增编码自动生成 + 楼层面积校验 |
| `backend/.../service/impl/AssetShopServiceImpl.java` | 资产面积校验 |
| `backend/.../service/impl/AssetAdvertisingServiceImpl.java` | 广告位面积校验 |
| `backend/.../service/impl/AssetSharedSpaceServiceImpl.java` | 共享空间面积校验 |
| `backend/.../service/impl/AssetWarehouseServiceImpl.java` | 仓库面积校验 |
| `backend/.../service/impl/AssetParkingServiceImpl.java` | 车位面积校验 |
| `frontend/.../asset/index.vue` | 新增资产按钮 disabled 控制 |
| `frontend/.../asset/components/BuildingForm.vue` | 移除 buildingCode 手动输入，改为显示自动生成的编码 |
| `frontend/.../asset/components/FloorForm.vue` | 移除 floorCode 手动输入，改为显示自动生成的编码 |

---

## 前置数据准备

### 编码生成规则设计

**设计原则：** 编码精简克制，长度不超过20位，避免跨系统传递时超出字段限制。

**建筑物编码格式：** `{ORG_CODE}-BLD{####}`
- 位数：约 10-16 位（ORG_CODE 4-9位 + "-BLD" 4位 + SEQ 4位）
- 示例：`BJ001-BLD0001`、`SH001-BLD0001`、`SZNS0001-BLD0001`
- SEQ 每年重置，同一组织内按年度独立递增
- 特点：ORG_CODE 打头确保跨组织唯一，"-BLD" 作为业务标识，SEQ 4位支持9999个建筑物

**楼层编码格式：** `{BUILDING_CODE}-F{##}`
- 位数：建筑物编码位数 + 1 + 2（楼层号）≤ 20位
- 示例：`BJ001-BLD0001-F01`、`BJ001-BLD0001-F99`
- 特点：继承父建筑物完整编码作为前缀，形成层级关系；楼层号固定2位（01-99）
- 简洁：去掉了 "FLR" 这样的冗余词，直接用 "F" 表示 Floor

**序列重置策略：** 年度重置（每年1月1日序列归1）

### Task 1: 插入建筑物和楼层编码规则

**Files:**
- Modify (SQL): 直接执行 INSERT 语句

- [ ] **Step 1: 插入 BUILDING 编码规则**

```sql
INSERT INTO sys_code_rule (id, rule_code, rule_name, biz_type, code_pattern, gen_mode, prefix, separator, seq_length, reset_cycle, pattern_desc, example, status, is_system, create_by, create_time)
SELECT 17000000000001, 'BUILDING', '建筑物编码', 'ASSET', 'DATE_SEQ', 'AUTO', 'BLD', '-', 4, 'YEAR', '格式: {ORG_CODE}-BLD{YYYY}{SEQ}，如 BJ001-BLD24001', 'BJ001-BLD24001', 1, 1, 'system', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_code_rule WHERE rule_code = 'BUILDING');
```

> 注意：seqKeyPrefix 传入 orgCode，如 `BJ001`，生成的编码格式为 `{ORG_CODE}-{PREFIX}{YY}{SEQ}` = `BJ001-BLD24001`

- [ ] **Step 2: 插入 FLOOR 编码规则**

```sql
INSERT INTO sys_code_rule (id, rule_code, rule_name, biz_type, code_pattern, gen_mode, prefix, separator, seq_length, reset_cycle, pattern_desc, example, status, is_system, create_by, create_time)
SELECT 17000000000002, 'FLOOR', '楼层编码', 'ASSET', 'DATE_SEQ', 'AUTO', 'F', '-', 2, 'YEAR', '格式: {BUILDING_CODE}-F{SEQ}，如 BJ001-BLD24001-F01', 'BJ001-BLD24001-F01', 1, 1, 'system', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_code_rule WHERE rule_code = 'FLOOR');
```

> 注意：seqKeyPrefix 传入 buildingCode，如 `BJ001-BLD24001`，生成的编码格式为 `{BUILDING_CODE}-{PREFIX}{SEQ}` = `BJ001-BLD24001-F01`

- [ ] **Step 3: 验证插入结果**

Run: `python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT rule_code, rule_name, code_pattern, gen_mode, prefix, separator, example FROM sys_code_rule WHERE rule_code IN ('BUILDING', 'FLOOR')"`
Expected: 显示 BUILDING 和 FLOOR 两条记录，pattern 为 DATE_SEQ，prefix 分别为 BLD 和 FLR

---

## Task 2: 后端编码自动生成 - 建筑物（带组织维度）

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetBuildingServiceImpl.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/CodeRuleServiceImpl.java` (支持 seqKeyPrefix)
- 需要注入 SysOrganizationMapper 查询组织信息

- [ ] **Step 1: 在 AssetBuildingServiceImpl 添加依赖注入**

```java
private final AssetBuildingMapper assetBuildingMapper;
private final AssetFloorMapper assetFloorMapper;
private final ICodeRuleService codeRuleService;
private final SysOrganizationMapper organizationMapper;  // 新增，查询组织org_code
```

- [ ] **Step 2: 修改 CodeRuleServiceImpl 支持自定义 seqKeyPrefix**

**关键修改**：`generateNextCode(ruleCode, parentCode)` 在 DATE_SEQ/PURE_SEQ 模式下，需要支持 `parentCode` 作为序列键的前缀（用于按组织/建筑物隔离序列）。

修改 `generateDateSeqCode` 方法（约第168行）：
```java
private String generateDateSeqCode(SysCodeRule rule, String parentCode) {
    String dateFormat = rule.getDateFormat() != null ? rule.getDateFormat() : "yyyyMMdd";
    String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern(dateFormat));
    String prefix = rule.getPrefix();  // "BLD" 或 "F"
    String sep = rule.getSeparator() != null ? rule.getSeparator() : "-";

    // 构建实际前缀：如果传入了parentCode，则组合成更长的前缀
    String actualPrefix = prefix;
    if (parentCode != null && !parentCode.isEmpty()) {
        actualPrefix = parentCode + sep + prefix;  // e.g., "BJ001" + "-" + "BLD" = "BJ001-BLD"
    }

    // 序列键 = 实际前缀 + 日期（用于年度重置）
    String seqKey = actualPrefix + datePart;
    int nextSeq = incrementSequence(rule.getId(), seqKey);
    String seqPart = formatSeq(nextSeq, rule.getSeqLength());

    // 返回格式：{parentCode}{sep}{prefix}{sep}{datePart}{sep}{seq}
    // 例如：BJ001-BLD-240601-0001 或 BLD-240601-0001（无parentCode时）
    if (parentCode != null && !parentCode.isEmpty()) {
        return parentCode + sep + prefix + datePart + seqPart;
    } else {
        return prefix + sep + datePart + sep + seqPart;
    }
}
```

**最终效果：**
- `generateNextCode("BUILDING", "BJ001")` → `BJ001-BLD24060001`（建筑物，14位）
- `generateNextCode("FLOOR", "BJ001-BLD24001")` → `BJ001-BLD24001-F01`（楼层，18位）

> 注意：dateFormat 设为 "yyMM" 可生成6位日期部分（如"2406"表示2024年6月），这样楼层号 F01-F99 有充足空间

- [ ] **Step 3: 修改 createBuilding 方法，实现带组织前缀的编码自动生成**

在 `createBuilding` 方法中，替换原有的 buildingCode 校验逻辑：

```java
@Override
@Transactional(rollbackFor = Exception.class)
public boolean createBuilding(AssetBuilding building) {
    try {
        if (building == null) {
            throw BusinessException.badRequest("建筑物信息不能为空");
        }

        // 验证必填字段
        if (!StringUtils.hasText(building.getBuildingName())) {
            throw BusinessException.badRequest("建筑物名称不能为空");
        }

        // 编码自动生成（ORG_CODE-BLD-YYYY-SEQ）
        if (!StringUtils.hasText(building.getBuildingCode())) {
            // 获取组织编码
            String orgCode = null;
            if (building.getOrgId() != null) {
                SysOrganization org = organizationMapper.selectById(building.getOrgId());
                if (org != null) {
                    orgCode = org.getOrgCode();
                }
            }
            // 生成编码：{ORG_CODE}-BLD-{YYYY}-{SEQ}，如 BJ001-BLD-2026-0001
            // orgCode 作为 seqKeyPrefix 传入，决定序列键
            String generatedCode = codeRuleService.generateNextCode("BUILDING", orgCode);
            building.setBuildingCode(generatedCode);
        } else {
            // 手动指定编码时检查唯一性
            if (checkBuildingCodeExists(building.getBuildingCode(), null)) {
                throw BusinessException.badRequest("建筑物编码已存在");
            }
        }

        // 设置默认值
        if (building.getStatus() == null) {
            building.setStatus(1);
        }
        if (building.getSortOrder() == null) {
            building.setSortOrder(0);
        }
        if (building.getTotalArea() == null) {
            building.setTotalArea(java.math.BigDecimal.ZERO);
        }
        if (building.getFloorCount() == null) {
            building.setFloorCount(0);
        }

        return this.save(building);
    } catch (BusinessException e) {
        throw e;
    } catch (Exception e) {
        log.error("创建建筑物失败", e);
        throw BusinessException.systemError("创建建筑物失败");
    }
}
```

- [ ] **Step 4: 修改 updateBuilding 方法**

确保编辑时 buildingCode 不可修改（跳过去重校验，因为编码不变肯定和自己冲突）。

---

## Task 3: 后端编码自动生成 - 楼层（继承建筑物编码）

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetFloorServiceImpl.java`
- 楼层编码格式：`{BUILDING_CODE}-FLR-{YYYY}-{SEQ}`

- [ ] **Step 1: 在 AssetFloorServiceImpl 添加依赖注入**

```java
private final AssetFloorMapper assetFloorMapper;
private final AssetBuildingMapper assetBuildingMapper;
private final ICodeRuleService codeRuleService;
```

- [ ] **Step 2: 修改 createFloor 方法，实现继承建筑物编码的层级编码**

```java
@Override
@Transactional(rollbackFor = Exception.class)
public boolean createFloor(AssetFloor floor) {
    try {
        if (floor == null) {
            throw BusinessException.badRequest("楼层信息不能为空");
        }

        // 验证必填字段
        if (floor.getBuildingId() == null) {
            throw BusinessException.badRequest("建筑物ID不能为空");
        }
        if (!StringUtils.hasText(floor.getFloorName())) {
            throw BusinessException.badRequest("楼层名称不能为空");
        }
        if (floor.getFloorNumber() == null) {
            throw BusinessException.badRequest("楼层号不能为空");
        }

        // 获取建筑物信息
        AssetBuilding building = assetBuildingMapper.selectById(floor.getBuildingId());
        if (building == null || building.getDeleted() == 1) {
            throw BusinessException.notFound("建筑物不存在");
        }

        // 编码自动生成：{BUILDING_CODE}-FLR-{YYYY}-{SEQ}
        // buildingCode 作为 seqKeyPrefix，确保同建筑物下楼层编码唯一
        if (!StringUtils.hasText(floor.getFloorCode())) {
            String generatedCode = codeRuleService.generateNextCode("FLOOR", building.getBuildingCode());
            floor.setFloorCode(generatedCode);
        } else {
            if (checkFloorCodeExists(floor.getFloorCode(), null)) {
                throw BusinessException.badRequest("楼层编码已存在");
            }
        }

        // 继承建筑物的组织ID
        if (floor.getOrgId() == null && building.getOrgId() != null) {
            floor.setOrgId(building.getOrgId());
        }

        // 设置默认值
        if (floor.getStatus() == null) {
            floor.setStatus(1);
        }
        if (floor.getSortOrder() == null) {
            floor.setSortOrder(floor.getFloorNumber() * 10);
        }
        if (floor.getTotalArea() == null) {
            floor.setTotalArea(java.math.BigDecimal.ZERO);
        }
        if (floor.getRentableArea() == null) {
            floor.setRentableArea(java.math.BigDecimal.ZERO);
        }

        boolean result = this.save(floor);

        // 更新建筑物的楼层数
        if (result) {
            updateBuildingFloorCount(floor.getBuildingId());
        }

        return result;
    } catch (BusinessException e) {
        throw e;
    } catch (org.springframework.dao.DuplicateKeyException e) {
        log.error("创建楼层失败: 编码重复", e);
        throw BusinessException.badRequest("楼层编码已存在（可能被已删除的数据占用），请更换编码");
    } catch (Exception e) {
        log.error("创建楼层失败", e);
        throw BusinessException.systemError("创建楼层失败");
    }
}
```

- [ ] **Step 3: 修改 updateFloor 方法**

确保编辑时 floorCode 不变时跳过唯一性检查。

---

## Task 4: 后端面积三级管控

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetFloorServiceImpl.java` (createFloor/updateFloor)
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetShopServiceImpl.java` (createShop/updateShop)
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetAdvertisingServiceImpl.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetSharedSpaceServiceImpl.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetWarehouseServiceImpl.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/AssetParkingServiceImpl.java`

**面积校验规则：**
1. 建筑物总面积不变，楼层总数可以小于建筑物总面积
2. 创建/修改楼层时：该楼层的 total_area + rentable_area ≤ 建筑物 total_area（校验该楼层自己的面积不超过建筑物）
3. 创建/修改资产时：资产的 area ≤ 楼层 rentable_area

> 注意：楼层的 rentable_area 是可租面积，不是 floor_total_area。资产面积应与楼层可租面积比较。

- [ ] **Step 1: 在 AssetFloorServiceImpl.createFloor 添加建筑物面积校验**

在 `createFloor` 方法中，检查建筑物是否存在后，添加：

```java
// 校验楼层面积不超过建筑物总面积
AssetBuilding building = assetBuildingMapper.selectById(floor.getBuildingId());
if (building == null || building.getDeleted() == 1) {
    throw BusinessException.notFound("建筑物不存在");
}

// 计算建筑物下已有楼层的总面积（排除当前楼层，用于新建时校验）
BigDecimal existingFloorArea = java.math.BigDecimal.ZERO;
List<AssetFloor> existingFloors = assetFloorMapper.selectFloorsByBuildingId(floor.getBuildingId());
for (AssetFloor existing : existingFloors) {
    if (existing.getTotalArea() != null) {
        existingFloorArea = existingFloorArea.add(existing.getTotalArea());
    }
}

// 建筑物剩余可分配面积
BigDecimal buildingTotalArea = building.getTotalArea() != null ? building.getTotalArea() : java.math.BigDecimal.ZERO;
BigDecimal remainingArea = buildingTotalArea.subtract(existingFloorArea);

// 新楼层面积不能超过建筑物剩余面积
if (floor.getTotalArea() != null && floor.getTotalArea().compareTo(remainingArea) > 0) {
    throw BusinessException.badRequest("楼层总面积不能超过建筑物剩余可分配面积，建筑物剩余面积：" + remainingArea + " 平方米");
}
```

- [ ] **Step 2: 在 AssetFloorServiceImpl.updateFloor 添加面积校验**

在 `updateFloor` 方法中，检查楼层变更后的面积是否超过建筑物剩余可分配面积（需要排除当前楼层自身）。

```java
// 校验楼层面积不超过建筑物剩余可分配面积（编辑时排除自身）
BigDecimal buildingTotalArea = building.getTotalArea() != null ? building.getTotalArea() : java.math.BigDecimal.ZERO;
// 减去其他楼层的面积（排除当前楼层）
List<AssetFloor> otherFloors = assetFloorMapper.selectFloorsByBuildingId(buildingId).stream()
    .filter(f -> !f.getId().equals(floor.getId()))
    .collect(Collectors.toList());
BigDecimal otherFloorArea = otherFloors.stream()
    .filter(f -> f.getTotalArea() != null)
    .map(AssetFloor::getTotalArea)
    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
BigDecimal remainingArea = buildingTotalArea.subtract(otherFloorArea);

if (floor.getTotalArea() != null && floor.getTotalArea().compareTo(remainingArea) > 0) {
    throw BusinessException.badRequest("楼层总面积不能超过建筑物剩余可分配面积，建筑物剩余面积：" + remainingArea + " 平方米");
}
```

- [ ] **Step 3: 在 AssetShopServiceImpl.createShop 添加楼层可租面积校验**

在 `createShop` 方法中（创建资产时），添加：

```java
// 获取楼层信息
AssetFloor floor = assetFloorMapper.selectById(shop.getFloorId());
if (floor == null || floor.getDeleted() == 1) {
    throw BusinessException.notFound("楼层不存在");
}

// 计算楼层下已有资产总面积
BigDecimal existingAssetArea = assetShopMapper.sumAreaByFloorId(shop.getFloorId());
if (existingAssetArea == null) {
    existingAssetArea = java.math.BigDecimal.ZERO;
}

// 楼层剩余可租面积
BigDecimal floorRentableArea = floor.getRentableArea() != null ? floor.getRentableArea() : java.math.BigDecimal.ZERO;
BigDecimal remainingRentableArea = floorRentableArea.subtract(existingAssetArea);

// 资产面积不能超过楼层剩余可租面积
if (shop.getArea() != null && shop.getArea().compareTo(remainingRentableArea) > 0) {
    throw BusinessException.badRequest("资产面积不能超过楼层剩余可租面积，楼层剩余可租面积：" + remainingRentableArea + " 平方米");
}
```

- [ ] **Step 4: 在 AssetShopServiceImpl.updateShop 添加面积校验**

编辑资产时，计算楼层其他资产面积（排除自身）后校验。

- [ ] **Step 5: 类似的面积校验逻辑添加到其他资产类型**

对 Advertising、SharedSpace、Warehouse、Parking 重复 Step 3-4 的校验逻辑。

> 如果这些 Service 中没有 area 相关的聚合查询，需要在对应的 Mapper 中添加 `sumAreaByFloorId` 方法。

- [ ] **Step 6: 验证编译通过**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q -f D:/Rebuild4PR/backend/pom.xml`
Expected: 编译成功，无错误

---

## Task 5: 前端新增资产按钮权限控制

**Files:**
- Modify: `frontend/src/views/asset/index.vue:11-27` (新增资产下拉按钮)

- [ ] **Step 1: 修改新增资产按钮，添加 disabled 条件**

当前代码（约第11行）：
```vue
<el-dropdown trigger="click" @command="handleAddAsset" v-if="selectedBuildingId">
```

改为：
```vue
<el-dropdown
  trigger="click"
  @command="handleAddAsset"
  v-if="selectedBuildingId"
  :disabled="!selectedFloorId"
>
```

- [ ] **Step 2: 添加提示文字**

在按钮旁可加一个 tooltip 提示为什么按钮不可点击，或者直接用 `el-dropdown-menu` 的 `disabled` 属性让菜单项禁用时显示提示。

```vue
<template #dropdown>
  <el-dropdown-menu>
    <template v-for="type in assetTypeOptions" :key="type.value">
      <el-dropdown-item
        :command="type.value"
        :disabled="!selectedFloorId"
        :title="!selectedFloorId ? t('asset.manage.selectFloorFirst') : ''"
      >
        <span class="type-dot" :style="{ background: type.color }"></span>
        {{ type.label }}
      </el-dropdown-item>
    </template>
  </el-dropdown-menu>
</template>
```

- [ ] **Step 3: 确认 `selectedFloorId` 从 AssetManagePanel 通过 buildingId prop 传递上来**

检查 `frontend/src/views/asset/index.vue` 中 `selectedBuildingId` 和 `selectedFloorId` 的关系，确认选择了建筑物后，AssetManagePanel 内部的楼层选择会更新某个响应式状态，而新增资产按钮能感知到这个状态。

---

## Task 6: 前端编码自动生成 - 建筑物表单

**Files:**
- Modify: `frontend/src/views/asset/components/BuildingForm.vue:47-49`
- Modify: `frontend/src/locales/zh-CN/asset.js` 和 `en-US/asset.js`（新增 i18n key）

- [ ] **Step 1: 将 buildingCode 改为禁用显示，标注"自动生成"**

约第47-49行：
```vue
<el-col :span="12">
  <el-form-item :label="t('asset.building.code')">
    <el-input
      :value="mode === 'add' ? t('asset.building.codeAutoGenerated') : formData.buildingCode"
      disabled
    />
  </el-form-item>
</el-col>
```

> 注意：新增 mode prop（区分 add/edit），编辑模式下正常显示 buildingCode。

- [ ] **Step 2: 在 formRules 中移除 buildingCode 的必填校验**

移除 `buildingCode: [{ required: true, ... }]` 规则。

- [ ] **Step 3: 在 locale 文件中添加 i18n key**

在 `zh-CN/asset.js` 中添加：
```js
building: {
  // ...
  codeAutoGenerated: '(自动生成)',  // 新增
},
```

在 `en-US/asset.js` 中添加：
```js
building: {
  // ...
  codeAutoGenerated: '(Auto)',  // 新增
},
```

- [ ] **Step 4: 在 BuildingForm 中添加 mode 判断逻辑**

在 `open(id)` 方法中根据 `buildingId.value` 判断 mode：
```js
const mode = computed(() => buildingId.value ? 'edit' : 'add')
```

---

## Task 7: 前端编码自动生成 - 楼层表单

**Files:**
- Modify: `frontend/src/views/asset/components/FloorForm.vue:21-25`
- Modify: `frontend/src/locales/zh-CN/asset.js` 和 `en-US/asset.js`

- [ ] **Step 1: 将 floorCode 改为禁用显示**

约第21-25行：
```vue
<el-col :span="12">
  <el-form-item :label="t('asset.floor.code')">
    <el-input
      :value="mode === 'add' ? t('asset.floor.codeAutoGenerated') : formData.floorCode"
      disabled
    />
  </el-form-item>
</el-col>
```

- [ ] **Step 2: 在 formRules 中移除 floorCode 的必填校验**

移除 `floorCode: [{ required: true, ... }]` 规则。

- [ ] **Step 3: 在 locale 文件中添加 i18n key**

在 `zh-CN/asset.js` 中添加：
```js
floor: {
  // ...
  codeAutoGenerated: '(自动生成)',  // 新增
},
```

在 `en-US/asset.js` 中添加：
```js
floor: {
  // ...
  codeAutoGenerated: '(Auto)',  // 新增
},
```

- [ ] **Step 4: 在 FloorForm 中添加 mode 判断逻辑**

在 `open(id, buildId)` 方法中根据 `floorId.value` 判断 mode：
```js
const mode = computed(() => floorId.value ? 'edit' : 'add')
```

---

## Task 8: 编译并重启后端验证

- [ ] **Step 1: 杀掉旧 Java 进程**

Run: `powershell -Command "Get-Process java | Stop-Process -Force"`
Expected: 进程被杀掉

- [ ] **Step 2: 删除 target 并重新编译**

Run: `rm -rf D:/Rebuild4PR/backend/target && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q -f D:/Rebuild4PR/backend/pom.xml`
Expected: 编译成功（无错误输出）

- [ ] **Step 3: 启动后端服务**

Run: `cd D:/Rebuild4PR/backend && nohup mvn spring-boot:run -q > logs/startup.log 2>&1 &`
Expected: 服务启动

- [ ] **Step 4: 等待服务启动完成并验证**

Run: `sleep 30 && curl -s http://localhost:9092/api/system/basePaymentMethod/page?pageNum=1\&pageSize=10 | head -c 100`
Expected: 返回 401 或有效 JSON（说明服务正常运行）

- [ ] **Step 5: 清理前端 Vite 缓存**

Run: `rm -rf D:/Rebuild4PR/frontend/node_modules/.vite`
Expected: 缓存清理成功

---

## Task 9: 功能验证

- [ ] **Step 1: 测试新增建筑物（编码自动生成）**

使用前端或 curl 创建一个建筑物，观察返回的 buildingCode 是否以 "BLD-YYYY-XXXX" 格式自动生成。

- [ ] **Step 2: 测试新增楼层（编码自动生成）**

创建一个楼层，观察返回的 floorCode 是否以 "FLR-YYYY-XXXX" 格式自动生成。

- [ ] **Step 3: 测试新增资产（面积校验）**

尝试创建一个面积超过楼层剩余可租面积的资产，验证后端返回错误提示。

- [ ] **Step 4: 测试新增楼层（面积校验）**

尝试创建一个总面积超过建筑物剩余面积的楼层，验证后端返回错误提示。

- [ ] **Step 5: 测试新增资产按钮状态**

在资产总览页面，选择建筑物但不选择楼层时，确认新增资产按钮处于禁用状态；选择具体楼层后，按钮亮起。

---

## 自查清单

- [ ] 代码变更后端编译通过
- [ ] 数据库插入了 BUILDING 和 FLOOR 编码规则（DATE_SEQ 模式）
- [ ] CodeRuleServiceImpl 修改支持 seqKeyPrefix 参数
- [ ] 建筑物编码格式正确：`{ORG_CODE}-BLD-{YYYY}-{SEQ}`（如 `BJ001-BLD-2026-0001`）
- [ ] 楼层编码格式正确：`{BUILDING_CODE}-FLR-{YYYY}-{SEQ}`（如 `BJ001-BLD-0001-FLR-2026-0001`）
- [ ] 同一组织不同建筑物编码独立递增
- [ ] 同一建筑物不同楼层编码独立递增
- [ ] 跨组织编码不会冲突
- [ ] 楼层面积不超过建筑物剩余面积校验生效
- [ ] 资产面积不超过楼层剩余可租面积校验生效
- [ ] 新增资产按钮在未选楼层时禁用
- [ ] 前端表单移除编码必填校验，显示"自动生成"
- [ ] 整体功能测试通过
