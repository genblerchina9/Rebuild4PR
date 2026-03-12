# 部门类型扩展实施计划

**日期**: 2026-03-12
**目标**: 为进销存功能打基础，完善部门类型体系（枚举 + 字典 + 新部门示例 + 新角色）

---

## 背景

现有 `sys_dept.dept_category` 字段为 VARCHAR(20)，无枚举约束，注释仅有4种类型（HEADQUARTERS/PROJECT/STORE/NORMAL）。需扩展至9种类型，覆盖进销存所需的销售、采购、仓储等业务部门。

---

## 任务列表

### T1: 新建 DeptCategoryEnum.java
- **文件**: `backend/src/main/java/com/mallmanagesystem/enums/DeptCategoryEnum.java`
- **内容**: 9个枚举值
  - HEADQUARTERS（总部）
  - PROJECT（项目/商场）
  - STORE（门店）
  - NORMAL（普通部门）
  - SALES（销售部门）
  - PURCHASE（采购部门）
  - WAREHOUSE（仓储部门）
  - FINANCE（财务部门）
  - OPERATION（运营部门）
- **模式**: 参考 `LayerTypeEnum.java`，含 code/description/order 字段及 getByCode()/isValid() 方法

### T2: 新建 SQL 迁移文件
- **文件**: `database/sql/97_dept_category_expansion.sql`
- **内容**:
  1. 插入字典类型 `dept_category`（dict_type_id=7）
  2. 插入9条字典项（对应9个枚举值）
  3. 更新现有5个部门的 dept_category 值
  4. 插入进销存示例部门（销售部、采购部、仓储部）
  5. 插入进销存相关角色（仓库管理员、采购专员、销售专员）

### T3: 更新 SysDept.java 注释
- **文件**: `backend/src/main/java/com/mallmanagesystem/entity/SysDept.java`
- **内容**: 更新 `deptCategory` 字段注释，列出全部9种类型

### T4: 更新 DeptForm.vue
- **文件**: `frontend/src/views/system/dept/components/DeptForm.vue`
- **内容**:
  1. `formData` 加 `deptCategory: null`
  2. 表单加部门类型下拉选择器（前端硬编码9个选项，`:teleported="false"`）
  3. 重置时清空 deptCategory

### T5: 更新 dept/index.vue
- **文件**: `frontend/src/views/system/dept/index.vue`
- **内容**:
  1. 表格加 `deptCategory` 列（显示中文标签）
  2. 更新 `getDeptIcon()` 逻辑，按 deptCategory 返回不同图标

### T6: 更新 i18n 文件
- **文件**: `frontend/src/locales/zh-CN/system.js` 和 `en-US/system.js`
- **内容**: 在 dept 节下补充 deptCategory 相关 key

---

## 执行顺序

T1 → T2（独立）→ T3 → T4 → T5 → T6

T1 和 T2 可并行，其余顺序执行。

---

## 验收标准

- [ ] 后端编译通过（`mvn compile -q`）
- [ ] 前端构建通过（`npx vite build --mode development`）
- [ ] SQL 文件语法正确，可直接执行
- [ ] 部门表单可选择部门类型
- [ ] 部门列表显示部门类型列
