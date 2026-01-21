# 轻量级工作流引擎重构记录

## 修改日期
2026-01-21

## 修改概述
将基于 Flowable 的工作流引擎重构为基于 LogicFlow 的轻量级自研引擎，移除对外部 BPMN 引擎的依赖。

---

## 一、后端修改

### 1. 移除 Flowable 依赖
- **backend/pom.xml**
  - 移除 `<flowable.version>6.8.0</flowable.version>`
  - 移除 `flowable-spring-boot-starter-process` 依赖

- **backend/src/main/resources/application.yml**
  - 移除 `flowable:` 配置块

### 2. 新增核心引擎类
- **backend/src/main/java/com/mallmanagesystem/workflow/engine/GraphParser.java**
  - LogicFlow JSON 格式解析器
  - 支持解析 nodes 和 edges
  - 内部类：ProcessGraph, GraphNode, GraphEdge

- **backend/src/main/java/com/mallmanagesystem/workflow/engine/WorkflowEngine.java**
  - 轻量级流程引擎核心
  - `getFirstTaskNode()` - 获取第一个任务节点
  - `getNextTaskNode()` - 根据条件获取下一个任务节点
  - `createTasksFromNode()` - 根据节点配置创建任务（支持会签）

### 3. 新增安全类
- **backend/src/main/java/com/mallmanagesystem/security/LoginUser.java**
  - 实现 UserDetails 接口
  - 包含 userId, username, deptId, deptName, authorities

- **backend/src/main/java/com/mallmanagesystem/security/JwtAuthenticationFilter.java**
  - 更新使用 LoginUser 作为认证 principal

### 4. 实体类字段更新

| 实体类 | 旧字段 | 新字段 |
|--------|--------|--------|
| WfProcessDefinition | bpmnXml | graphData |
| WfProcessDefinition | flowableDeploymentId | deployed |
| WfProcessDefinition | flowableDefinitionId | deployTime |
| WfProcessInstance | flowableInstanceId | graphSnapshot |
| WfTask | flowableTaskId | (移除) |
| WfTask | flowableInstanceId | (移除) |
| WfNodeConfig | assigneeValue | assigneeIds |
| WfNodeConfig | candidateUsers/Groups | assigneeNames |
| WfNodeConfig | completionCondition | passRatio |
| WfNodeConfig | formKey/skipExpression | nodeProperties |

### 5. DTO 类更新
- **ProcessDefinitionDTO.java** - `bpmnXml` → `graphData`
- **NodeConfigDTO.java** - 字段同步更新

### 6. Mapper XML 更新
- **WfProcessDefinitionMapper.xml** - resultMap 字段更新
- **WfProcessInstanceMapper.xml** - 移除 flowableInstanceId 映射
- **WfTaskMapper.xml** - 移除 Flowable 相关字段
- **WfNodeConfigMapper.xml** - 字段更新

### 7. Mapper 接口更新
- **WfProcessInstanceMapper.java** - 移除 `selectByFlowableInstanceId()`
- **WfTaskMapper.java** - 移除 `selectByFlowableTaskId()`，添加 `selectByProcessInstanceAndNodeId()`

### 8. Service 实现重写
- **WfProcessDefinitionServiceImpl.java**
  - 移除 RepositoryService 依赖
  - deploy 改为验证 GraphParser 解析结果

- **WfProcessInstanceServiceImpl.java**
  - 移除 RuntimeService 依赖
  - 使用 WorkflowEngine 进行流程推进
  - 新增 `advanceProcess()` 方法

- **WfTaskServiceImpl.java**
  - 移除 TaskService 依赖
  - 新增 `handleProcessAdvancement()` 处理流程推进
  - 支持会签任务完成检查

### 9. 其他修复
- **AssetVisualizationController.java** - 修复 Java 8 兼容问题（Map.of() → HashMap）

---

## 二、前端修改

### 1. 依赖更新
- **frontend/package.json**
  - 新增 `@logicflow/core: ^1.2.27`
  - 新增 `@logicflow/extension: ^1.2.27`

### 2. 新增组件
- **frontend/src/components/workflow/ProcessDesigner.vue**
  - LogicFlow 可视化流程设计器
  - 支持拖拽添加节点（开始、结束、审批、条件）
  - 属性面板编辑节点配置
  - 工具栏（缩放、撤销、重做、保存）

### 3. 页面更新
- **frontend/src/views/workflow/definition/index.vue**
  - 集成 ProcessDesigner 组件
  - 表格字段 `flowableDeploymentId` → `deployed`
  - 表单字段 `bpmnXml` → `graphData`
  - 新增"设计"按钮打开流程设计器

---

## 三、数据库脚本

- **database/sql/40_workflow_tables.sql** （待执行）
  - 完全重写的表结构
  - 支持 LogicFlow JSON 存储
  - 移除所有 Flowable 相关字段

---

## 四、架构对比

### 重构前（Flowable）
```
前端 BPMN 编辑器 → BPMN XML → Flowable 引擎 → 数据库
```

### 重构后（轻量级）
```
前端 LogicFlow 设计器 → LogicFlow JSON → 自研轻量引擎 → 数据库
```

---

## 五、待办事项

1. 执行数据库脚本 `40_workflow_tables.sql`
2. 测试完整工作流流程
3. 完善节点配置用户选择器
