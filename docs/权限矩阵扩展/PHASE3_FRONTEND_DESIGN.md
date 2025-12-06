# 第三阶段：前端界面扩展 - 设计规划

## 目标
设计和实现矩阵式权限配置界面，为用户提供直观、易用的权限管理工具。

## 核心功能设计

### 1. 权限矩阵配置界面
- **资源类型选择器**：支持部门、资产、商户等多种资源类型
- **操作类型矩阵**：以表格形式展示资源与操作的权限关系
- **权限范围配置**：支持全部数据、自定义数据、本部门数据、本部门及以下、个人数据等权限范围
- **批量配置功能**：支持批量设置多个用户的权限

### 2. 可视化权限矩阵
- **矩阵视图**：以二维表格形式展示用户/角色与资源-操作组合的权限状态
- **权限预览**：实时显示权限配置结果
- **权限继承显示**：显示角色权限对用户的影响
- **冲突检测**：检测并提示权限配置冲突

### 3. 权限规则管理
- **自定义规则创建**：支持创建复杂的权限范围规则
- **规则模板库**：提供常用权限规则模板
- **规则测试**：支持权限规则的实时测试
- **规则导出导入**：支持权限规则的批量管理

## 技术实现方案

### 前端技术栈
- Vue.js 3.x + Composition API
- Element Plus UI组件库
- TypeScript（可选）
- Axios HTTP客户端

### 核心组件设计

#### 1. PermissionMatrixConfig.vue
```vue
<template>
  <div class="permission-matrix-config">
    <!-- 资源类型选择 -->
    <el-select v-model="selectedResourceType" placeholder="选择资源类型">
      <el-option
        v-for="type in resourceTypes"
        :key="type.value"
        :label="type.label"
        :value="type.value">
      </el-option>
    </el-select>

    <!-- 权限矩阵表格 -->
    <el-table :data="permissionMatrix" border>
      <el-table-column prop="operation" label="操作类型" />
      <el-table-column
        v-for="scope in permissionScopes"
        :key="scope.value"
        :label="scope.label">
        <template #default="{ row }">
          <el-checkbox
            v-model="row.permissions[scope.value]"
            @change="updatePermission(row, scope.value)">
          </el-checkbox>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
```

#### 2. PermissionRuleBuilder.vue
```vue
<template>
  <div class="permission-rule-builder">
    <el-form :model="ruleForm" label-width="120px">
      <el-form-item label="规则名称">
        <el-input v-model="ruleForm.name" />
      </el-form-item>

      <el-form-item label="权限范围">
        <el-select v-model="ruleForm.scopeType">
          <el-option label="本部门数据" value="DEPT_SELF" />
          <el-option label="本部门及下级" value="DEPT_CHILDREN" />
          <el-option label="自定义数据" value="CUSTOM" />
        </el-select>
      </el-form-item>

      <el-form-item v-if="ruleForm.scopeType === 'CUSTOM'" label="自定义配置">
        <el-input
          type="textarea"
          v-model="ruleForm.customConfig"
          placeholder="输入自定义权限配置(JSON格式)" />
      </el-form-item>
    </el-form>
  </div>
</template>
```

#### 3. PermissionMatrixVisualization.vue
```vue
<template>
  <div class="permission-matrix-visualization">
    <div class="matrix-header">
      <el-radio-group v-model="matrixView">
        <el-radio-button label="user">用户视角</el-radio-button>
        <el-radio-button label="role">角色视角</el-radio-button>
      </el-radio-group>
    </div>

    <div class="matrix-content">
      <div class="matrix-axis">
        <div class="y-axis">
          <div v-for="subject in subjects" :key="subject.id" class="axis-item">
            {{ subject.name }}
          </div>
        </div>
        <div class="matrix-grid">
          <div
            v-for="cell in matrixCells"
            :key="`${cell.subjectId}-${cell.operationId}`"
            :class="getCellClass(cell)"
            @click="togglePermission(cell)">
            {{ cell.status ? '✓' : '' }}
          </div>
        </div>
      </div>
      <div class="x-axis">
        <div v-for="operation in operations" :key="operation.id" class="axis-item">
          {{ operation.name }}
        </div>
      </div>
    </div>
  </div>
</template>
```

## API接口设计

### 权限矩阵相关接口
```typescript
// 获取支持的资源类型
GET /api/permission-matrix/resource-types

// 获取操作类型
GET /api/permission-matrix/operation-types?resourceType={resourceType}

// 获取权限范围类型
GET /api/permission-matrix/permission-scopes?resourceType={resourceType}

// 获取用户权限矩阵
GET /api/permission-matrix/user/{userId}

// 配置用户权限
POST /api/permission-matrix/user/{userId}
{
  "resourceType": "ASSET",
  "operationType": "READ",
  "permissionScope": 3,
  "customScopeConfig": "{\"deptIds\": [1,2,3]}",
  "description": "资产读取权限"
}

// 批量配置用户权限
POST /api/permission-matrix/user/{userId}/batch
[
  {
    "resourceType": "ASSET",
    "operationType": "READ",
    "permissionScope": 3,
    "customScopeConfig": null,
    "description": null
  }
]
```

### 权限规则相关接口
```typescript
// 创建自定义权限规则
POST /api/permission-rules
{
  "resourceType": "ASSET",
  "scopeType": 3,
  "ruleName": "本部门资产权限",
  "scopeExpression": "dept_id IN (SELECT id FROM sys_dept WHERE parent_id = ${currentDeptId})",
  "sqlConditionTemplate": "dept_id IN (${deptIds})",
  "description": "允许访问本部门及子部门的资产"
}

// 验证权限规则
POST /api/permission-rules/validate
{
  "resourceType": "ASSET",
  "scopeType": 3,
  "customScopeConfig": "{\"deptIds\": [1,2]}"
}

// 获取权限规则模板
GET /api/permission-rules/templates?resourceType={resourceType}&scopeType={scopeType}
```

## 数据流设计

### 1. 权限配置流程
1. 用户选择资源类型（部门/资产/商户）
2. 系统加载对应的操作类型和权限范围选项
3. 用户通过表格界面配置权限矩阵
4. 实时验证配置的有效性
5. 提交配置到后端

### 2. 权限继承流程
1. 用户权限 = 直接配置权限 + 角色权限 + 部门权限
2. 权限冲突时，用户权限 > 角色权限 > 部门权限
3. 实时计算并显示最终权限结果

### 3. 权限验证流程
1. 实时检查权限配置的合法性
2. 验证自定义权限规则的语法正确性
3. 提供权限配置建议和优化提示

## 实现优先级

### Phase 3.1: 基础权限配置界面
1. 资源类型选择组件
2. 权限矩阵表格组件
3. 基础权限配置功能

### Phase 3.2: 可视化权限矩阵
1. 矩阵视图组件
2. 权限预览功能
3. 批量操作功能

### Phase 3.3: 高级功能
1. 自定义权限规则创建
2. 权限规则模板库
3. 权限规则测试功能

### Phase 3.4: 优化和完善
1. 性能优化
2. 用户体验优化
3. 错误处理和提示

## 技术挑战和解决方案

### 1. 大量数据的性能优化
- **问题**：权限矩阵可能包含大量数据，影响界面性能
- **解决方案**：虚拟滚动、分页加载、懒加载

### 2. 复杂权限规则的可视化
- **问题**：自定义权限规则逻辑复杂，难以直观展示
- **解决方案**：规则语法高亮、实时预览、规则模板

### 3. 权限冲突的处理
- **问题**：多级权限可能导致冲突
- **解决方案**：冲突检测、优先级显示、解决建议

## 验收标准

1. ✅ 能够为不同资源类型配置权限矩阵
2. ✅ 支持多种权限范围类型
3. ✅ 提供直观的权限可视化界面
4. ✅ 支持批量权限配置操作
5. ✅ 具备权限冲突检测和提示功能
6. ✅ 界面响应式设计，支持不同屏幕尺寸
7. ✅ 操作流畅，用户体验良好

---

**下一步**：开始实现Phase 3.1的基础权限配置界面组件。