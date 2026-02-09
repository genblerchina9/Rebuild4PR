# 经验教训文档

> 记录开发过程中遇到的问题、根本原因和解决方案，避免重复踩坑

---

## 前端问题

### 1. 对话框中下拉框无数据问题 ⚠️ 超级重要

**问题表现**：
- `el-select`、`el-tree-select` 或其他下拉组件在对话框中显示为空
- **即使数据已加载成功，控制台显示有数据，点击下拉框也没有选项**
- 控制台日志显示数据加载成功，但组件不渲染选项

**根本原因**：
1. **Teleport 问题**（最常见）：Element Plus 的下拉组件默认使用 `teleport` 将弹出层传送到 `<body>`，在对话框中会导致 z-index 层级错误或渲染异常
2. **时序问题**：在对话框打开事件中发起异步请求，数据返回时组件可能已渲染完成
3. **HMR 问题**：Vite 热更新可能导致代码未正确更新，浏览器缓存旧代码
4. **数据转换问题**：不必要的数据格式转换导致字段名不匹配

**正确解决方案**：

#### ✅ 必须项（所有对话框中的下拉组件）

**对话框中的 `el-select` 必须添加 `:teleported="false"`：**
```vue
<el-dialog v-model="dialogVisible">
  <el-form>
    <el-form-item label="所属组织">
      <el-select
        v-model="form.orgId"
        :teleported="false"  ← 必须添加！
      >
        <el-option v-for="org in orgList" :key="org.id" :value="org.id" />
      </el-select>
    </el-form-item>
  </el-form>
</el-dialog>
```

**对话框中的 `el-tree-select` 必须添加 `:teleported="false"`：**
```vue
<el-tree-select
  v-model="form.deptId"
  :data="deptTree"
  :teleported="false"  ← 必须添加！
/>
```

**对话框中的 `el-cascader`、`el-date-picker` 等也需要添加：**
```vue
<el-cascader :teleported="false" />
<el-date-picker :teleported="false" />
<el-time-picker :teleported="false" />
```

#### ✅ 推荐项（数据加载时机）

1. **复用已有工作模式** — 项目中如果已有类似的正常工作的组件（如 `user/index.vue` 的部门选择），直接照搬其实现方式
2. **组件挂载时加载数据** — 在 `onMounted` 中加载下拉框数据，而不是等对话框打开
3. **直接使用 API 原始数据** — 不要做不必要的数据转换，使用 `props` 映射字段名即可

**正确代码示例**：
```vue
<script setup>
import { ref, onMounted } from 'vue'
import { getDeptTree } from '@/api/dept'

const deptTree = ref([])

// 组件挂载时立即加载
onMounted(() => {
  loadDeptTree()
})

const loadDeptTree = async () => {
  try {
    const response = await getDeptTree()
    if (response.code === 200) {
      deptTree.value = response.data || []
    }
  } catch (error) {
    console.error('加载部门树失败:', error)
  }
}
</script>

<template>
  <el-dialog>
    <el-tree-select
      v-model="formData.deptId"
      :data="deptTree"
      :render-after-expand="false"
      :props="{
        label: 'deptName',
        children: 'children',
        value: 'id'
      }"
      :teleported="false"
      check-strictly
      filterable
      clearable
    />
  </el-dialog>
</template>
```

**错误做法**：
- ❌ 在对话框 `@open` 事件中发起请求
- ❌ 使用复杂的数据转换函数（`normalizeTreeData`）
- ❌ 子组件独立请求数据而不是从父组件传入
- ❌ 遗漏 `:teleported="false"` 属性

---

### 2. el-tree-select 显示原始 ID 而非标签

**问题表现**：
- 编辑表单时，`el-tree-select` 显示数字 ID（如 `1`）而不是部门名称
- 新增时选择正常，编辑时显示异常

**根本原因**：
- 数据类型不匹配：`v-model` 绑定的值类型与 `data` 中节点的 `value` 字段类型不一致
- 例如：`form.deptId` 是数字 `1`，但 `deptTree` 中节点的 `id` 是字符串 `"1"`
- JavaScript 严格相等 `1 !== "1"`，导致无法匹配节点

**解决方案**：
1. **统一后端序列化** — 所有 Long 类型 ID 字段都加 `@JsonSerialize(using = ToStringSerializer.class)`
2. **前端提交时转换** — 提交给后端时用 `Number(form.deptId)` 转回数字

**后端代码**：
```java
@Data
public class SysUser {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)  // ← 关键：所有 Long ID 都要加
    private Long deptId;
}

@Data
public class SysDept {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)  // ← 必须加，防止 JS 精度丢失
    private Long id;

    @TableField("parent_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;
}
```

**前端提交代码**：
```javascript
const submitForm = async () => {
  const response = await updateUser({
    id: form.id,
    deptId: Number(form.deptId),  // ← 转回数字给后端
    // ...
  })
}
```

---

## 后端问题

### 3. 更新用户时主键冲突（Duplicate entry）

**问题表现**：
```
java.sql.SQLIntegrityConstraintViolationException:
Duplicate entry '2019012241203384322-5' for key 'sys_user_role.PRIMARY'
```

**根本原因**：
- 更新用户角色时，Controller 直接调用 `assignUserRoles()` 插入新关联
- 没有先删除旧的 `sys_user_role` 记录
- 导致主键冲突（`user_id + role_id` 联合主键）

**错误代码**：
```java
// ❌ 错误：没有先删除旧角色
boolean result = userService.updateById(user);
if (result && request.getRoleIds() != null) {
    userService.assignUserRoles(user.getId(), request.getRoleIds());
}
```

**正确代码**：
```java
// ✅ 正确：使用已有的 updateUser 方法，内部有删除逻辑
boolean result = userService.updateUser(user, request.getRoleIds());
```

**Service 层实现**：
```java
@Override
@Transactional
public boolean updateUser(SysUser user, Long[] roleIds) {
    boolean updated = updateById(user);
    if (updated && roleIds != null) {
        // 先删除旧角色，再分配新角色
        baseMapper.deleteUserRoles(user.getId());
        if (roleIds.length > 0) {
            assignUserRoles(user.getId(), roleIds);
        }
    }
    return updated;
}
```

**经验教训**：
- Service 层如果已经有完整的业务逻辑方法（如 `updateUser`），Controller 应直接调用
- 不要在 Controller 中重复实现业务逻辑
- 更新关联关系时，遵循"先删后插"原则

---

### 4. 可选字段空字符串导致参数校验失败

**问题表现**：
- PUT 请求返回 400 Bad Request
- 提示参数验证失败（如 `@Pattern` 或 `@Email` 校验不通过）

**根本原因**：
- 前端将 `null` 值转为空字符串 `""`：`form.phone = row.phone || ''`
- 后端 `@Pattern` 和 `@Email` 校验对空字符串会失败
- 这些注解允许 `null`，但不允许空字符串

**后端 DTO**：
```java
public class UserUpdateRequest {
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;  // 允许 null，但 "" 不符合正则

    @Email(message = "邮箱格式不正确")
    private String email;  // 允许 null，但 "" 不是合法邮箱
}
```

**前端解决方案**：
```javascript
// ❌ 错误：空值变成空字符串
form.phone = row.phone || ''
form.email = row.email || ''

// ✅ 正确：提交时将空字符串转回 null
const response = await updateUser({
  phone: form.phone || null,
  email: form.email || null,
  remark: form.remark || null
})
```

---

## 通用原则

### 开发流程

1. **先查找项目中已有的类似实现** — 如果有正常工作的组件，直接复用其模式
2. **理解问题的本质** — 不要盲目尝试各种方案，先分析根本原因
3. **一次只改一个问题** — 避免同时修改多处导致难以定位问题
4. **充分测试** — 修改后确保新增、编辑、删除等所有功能都正常

### 代码规范

1. **Long ID 序列化** — 所有 `Long` 类型 ID 字段都加 `@JsonSerialize(using = ToStringSerializer.class)`
2. **可选字段处理** — 前端提交时用 `field || null` 将空串转为 null
3. **关联关系更新** — 遵循"先删后插"原则，避免主键冲突
4. **复用 Service 方法** — Controller 不要重复实现业务逻辑

### 调试技巧

1. **对照工作的代码** — 找项目中已有的正常功能，对比差异
2. **检查数据类型** — 特别注意字符串 vs 数字、null vs 空串
3. **查看后端日志** — 400 错误一定要看后端返回的具体错误信息
4. **硬刷新浏览器** — 修改前端代码后用 Ctrl+Shift+R 清除缓存

---

## 更新日志

- **2025-02-04**：初始版本，记录用户管理和部门管理相关问题
