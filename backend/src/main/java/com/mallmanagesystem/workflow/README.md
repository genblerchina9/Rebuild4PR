# 工作流引擎业务集成指南

## 概述

本工作流引擎提供了标准化的业务集成机制，使得各业务模块（如合同、租户、资产等）能够方便快捷地接入审批流程。

## 集成方式

业务模块可以通过以下两种方式接入工作流：

### 方式一：实现回调接口（推荐）

实现 `WorkflowBusinessCallback` 接口，工作流引擎会自动发现并在相应事件发生时调用。

```java
@Component
public class ContractWorkflowCallback implements WorkflowBusinessCallback {

    @Autowired
    private ContractService contractService;

    @Override
    public String getBusinessType() {
        return "CONTRACT";  // 业务类型标识
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // 审批通过后的业务处理
        contractService.approve(businessId);
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 审批拒绝后的业务处理
        contractService.reject(businessId, comment);
    }
}
```

### 方式二：监听Spring事件

使用 `@EventListener` 监听工作流事件，适合异步处理或跨模块通用处理。

```java
@Component
public class WorkflowEventListener {

    @EventListener
    public void onProcessCompleted(ProcessCompletedEvent event) {
        if ("CONTRACT".equals(event.getBusinessType())) {
            // 处理合同审批完成事件
        }
    }

    @Async
    @EventListener
    public void onTaskCreated(TaskCreatedEvent event) {
        // 异步发送待办通知
    }
}
```

## 回调接口详解

### WorkflowBusinessCallback 接口方法

| 方法 | 说明 | 必须实现 |
|------|------|----------|
| `getBusinessType()` | 返回业务类型标识 | ✅ 是 |
| `onApproved(...)` | 审批通过回调 | ✅ 是 |
| `onRejected(...)` | 审批拒绝回调 | ✅ 是 |
| `onProcessStart(...)` | 流程启动回调 | 否 |
| `onProcessComplete(...)` | 流程完成回调（通过或拒绝前触发） | 否 |
| `onTaskCreated(...)` | 任务创建回调（用于发送待办通知） | 否 |
| `onTaskComplete(...)` | 任务完成回调 | 否 |
| `onProcessWithdraw(...)` | 流程撤回回调 | 否 |
| `onProcessTerminate(...)` | 流程终止回调 | 否 |
| `resolveAssignees(...)` | 动态解析审批人 | 否 |
| `getBusinessTitle(...)` | 获取业务标题 | 否 |
| `getBusinessUrl(...)` | 获取业务详情URL | 否 |

## 启动审批流程

业务模块通过 `IWorkflowService` 启动审批流程：

```java
@Autowired
private IWorkflowService workflowService;

public void submitContract(Long contractId) {
    // 1. 保存业务数据
    Contract contract = contractService.save(contractData);

    // 2. 启动审批流程
    Map<String, Object> variables = new HashMap<>();
    variables.put("amount", contract.getAmount());
    variables.put("deptId", contract.getDeptId());

    Long processInstanceId = workflowService.startProcess(
        "contract-approval",      // 流程标识（流程定义中配置）
        "CONTRACT",               // 业务类型（与回调接口getBusinessType一致）
        contract.getId(),         // 业务ID
        contract.getTitle(),      // 业务标题
        variables                 // 流程变量
    );

    // 3. 可选：保存流程实例ID到业务表
    contract.setProcessInstanceId(processInstanceId);
    contractService.updateById(contract);
}
```

## 查询审批状态

```java
// 检查是否有进行中的流程
boolean hasRunning = workflowService.hasRunningProcess("CONTRACT", contractId);

// 获取流程进度
ProcessProgressDTO progress = workflowService.getProcessProgress(processInstanceId);

// 获取审批记录
List<WfApprovalRecord> records = workflowService.getApprovalRecordsByBusiness("CONTRACT", contractId);
```

## 事件类型

| 事件类 | 触发时机 | 可用属性 |
|--------|----------|----------|
| `ProcessStartedEvent` | 流程启动时 | processInstanceId, businessType, businessId, initiatorId, processKey |
| `ProcessCompletedEvent` | 流程完成时 | processInstanceId, businessType, businessId, result, comment, duration |
| `TaskCreatedEvent` | 任务创建时 | processInstanceId, businessType, businessId, taskId, taskName, assigneeId |

## 流程定义配置

在流程设计器中创建流程时，需要配置：

1. **流程标识(processKey)**：唯一标识，如 `contract-approval`
2. **业务类型(businessType)**：与回调接口 `getBusinessType()` 返回值一致

## 最佳实践

### 1. 状态管理

建议业务表增加审批状态字段：

```java
public enum ApprovalStatus {
    DRAFT,      // 草稿
    APPROVING,  // 审批中
    APPROVED,   // 已通过
    REJECTED,   // 已拒绝
    CANCELLED   // 已取消
}
```

### 2. 回调处理原则

- 回调方法在事务内执行，保证数据一致性
- 回调失败不影响流程主逻辑，但会记录错误日志
- 复杂处理建议通过事件监听异步执行

### 3. 审批人配置

审批人可以通过以下方式配置：
- 流程设计器中静态配置
- 实现 `resolveAssignees()` 方法动态解析
- 流程变量传递

### 4. 通知机制

建议在以下时机发送通知：
- `onTaskCreated` - 发送待办通知
- `onApproved` - 发送审批通过通知
- `onRejected` - 发送审批拒绝通知

## 目录结构

```
workflow/
├── entity/                 # 实体类
├── dto/                    # 数据传输对象
├── service/                # 服务接口
│   └── impl/               # 服务实现
├── handler/                # 回调处理
│   ├── WorkflowBusinessCallback.java   # 业务回调接口
│   ├── BusinessCallbackHandler.java    # 回调管理器
│   └── sample/             # 示例实现
├── event/                  # 事件类
│   ├── WorkflowEvent.java             # 事件基类
│   ├── ProcessStartedEvent.java       # 流程启动事件
│   ├── ProcessCompletedEvent.java     # 流程完成事件
│   ├── TaskCreatedEvent.java          # 任务创建事件
│   └── WorkflowEventPublisher.java    # 事件发布器
├── engine/                 # 流程引擎核心
├── controller/             # 控制器
└── mapper/                 # 数据访问层
```

## 示例代码

完整示例请参考：
- `handler/sample/ContractWorkflowCallback.java` - 回调接口实现示例
- `handler/sample/WorkflowEventListenerExample.java` - 事件监听示例
