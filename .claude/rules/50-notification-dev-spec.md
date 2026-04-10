# 通知系统开发规范

> 新业务模块接入通知的标准流程与规范

## 架构概览

```
业务Service → NotificationHelper.notify() → NotificationEvent → ChannelDispatcher → InApp/SMS/Email
                  ↑                                                        ↑
       NotificationTemplateRegistry                              NotificationChannel 实现
```

**核心类位置**: `com.mallmanagesystem.notification.*`

| 类 | 职责 |
|---|------|
| `NotificationHelper` | 业务层唯一入口，一行代码发通知 |
| `NotificationTemplateRegistry` | 模板注册中心，集中管理所有通知模板 |
| `NotificationTemplate` | 模板 POJO（标题/内容模板、收件角色、优先级等） |
| `NotificationChannelDispatcher` | 渠道分发器，自动路由到所有已启用渠道 |
| `NotificationChannel` | 渠道扩展接口 |
| `WorkflowNotificationListener` | 工作流事件自动通知 |

## 新业务接入（3步）

### 第1步：注册模板

通知模板统一存储在数据库 **`sys_notification_template`** 表中，`NotificationTemplateRegistry` 在 Spring 启动时通过 `@PostConstruct → loadTemplatesFromDatabase()` 自动把启用的模板加载进内存 Map，运行时修改后可调用 `reload()` 热刷新。

新增模板有两种方式：

**方式 A（推荐）：通过后台 *通知模板管理* 菜单或直接 `INSERT` 数据库**

```sql
INSERT INTO sys_notification_template
  (template_key, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('LEASE_RENEWAL_REMINDER',
   'BUSINESS',
   '续租提醒 - {bizNo}',              -- 支持 {bizId} / {bizNo} 占位符
   '合同 {bizNo} 即将到期，请安排续租事宜',
   '/contract/rent?id={bizId}',
   'recruitment_manager',             -- 多角色用逗号分隔
   0,                                 -- notify_creator: 0/1
   'NORMAL',                          -- NORMAL / HIGH
   'CONTRACT',                        -- CONTRACT / BILLING / RENOVATION / INTENTION / TASK
   'IN_APP',                          -- 渠道：IN_APP,SMS,EMAIL 逗号分隔
   1);
```

**字段取值约束**：
- `template_key` 全局唯一，命名规范 `{业务域}_{动作}`，全大写下划线分隔
- `type`: `BUSINESS` / `APPROVAL` / `SYSTEM`
- `priority`: `NORMAL` / `HIGH`
- `biz_type` 必须与 `SysNotification` 定义的枚举一致
- 写入数据库后需重启后端服务才会生效（当前 `NotificationTemplateRegistry#reload()` 未暴露 HTTP 入口，后续若加热加载接口可在此补充）

**方式 B（老代码参考用，不推荐）**

历史版本曾在 `NotificationTemplateRegistry.init()` 里硬编码 `register(NotificationTemplate.builder()...)`，当前实现已迁移到数据库驱动，该硬编码入口仅保留给测试或 SQL 暂不可用的极端场景。请勿新增硬编码模板。

### 第2步：注入 NotificationHelper

在业务 Service 的构造器依赖中添加：

```java
private final NotificationHelper notificationHelper;
```

### 第3步：一行代码调用

```java
// 基本用法：按模板角色自动解析收件人
notificationHelper.notify("LEASE_RENEWAL_REMINDER", bizId, bizNo);

// 需要通知创建人时，传入创建人用户名
notificationHelper.notify("CONTRACT_APPROVED", bizId, bizNo, contract.getCreateBy());

// 指定收件人（不走模板角色解析）
notificationHelper.notifyUsers("WORKFLOW_TASK_ASSIGNED", userIdList, bizId, bizNo);
```

## 工作流审批自动对接

当业务对接工作流审批引擎时，只需在 Registry 中注册以下两个模板：

- `{BUSINESS_TYPE}_APPROVED` — 审批通过通知
- `{BUSINESS_TYPE}_REJECTED` — 审批驳回通知

`WorkflowNotificationListener` 会自动监听 `ProcessCompletedEvent`，按 `businessType` 拼接模板Key并触发通知。

**示例**：新增"采购审批"业务，只需注册 `PURCHASE_APPROVED` 和 `PURCHASE_REJECTED` 模板。

## 模板占位符

| 占位符 | 说明 | 示例 |
|--------|------|------|
| `{bizId}` | 业务记录ID | 链接拼接 |
| `{bizNo}` | 业务编号（合同号、账单号等） | 标题/内容显示 |

## 收件人解析规则

1. **按角色**：`recipientRoles` 中的角色Key → `SysRoleMapper.selectRoleByKey()` → `SysUserMapper.selectUsersByRoleId()` → userId列表
2. **按创建人**：`notifyCreator=true` + 传入 `creatorUsername` → `SysUserMapper.selectUserByUsername()` → userId
3. **指定用户**：直接调用 `notifyUsers()` 传入 userId 列表

## 定时任务通知

定时通知由 `ScheduledNotificationService` 处理（每日零点由 `DashboardScheduler` 触发）。

- 自动检测逾期/到期业务项
- 24小时去重：`SysNotificationMapper.countByBizAndType()` 避免重复推送
- 新增定时通知类型：在 `ScheduledNotificationService` 中添加检测方法

## 新增通知渠道

实现 `NotificationChannel` 接口并注册为 Spring Bean 即可：

```java
@Component
public class SmsNotificationChannel implements NotificationChannel {
    @Value("${notification.sms.enabled:false}")
    private boolean enabled;

    @Override
    public String getChannelType() { return "SMS"; }

    @Override
    public boolean isEnabled() { return enabled; }

    @Override
    public void send(List<Long> userIds, String type, String title,
                     String content, String link, String bizType,
                     Long bizId, String priority) {
        // 调用短信网关API
    }
}
```

`NotificationChannelDispatcher` 会自动注入新渠道，无需修改任何现有代码。

## 已注册模板列表

| 模板Key | 类型 | 业务域 | 收件角色 | 通知创建人 |
|---------|------|--------|---------|-----------|
| CONTRACT_SUBMITTED | APPROVAL | CONTRACT | admin | 否 |
| CONTRACT_APPROVED | BUSINESS | CONTRACT | finance_manager | 是 |
| CONTRACT_REJECTED | APPROVAL | CONTRACT | — | 是 |
| BILL_OVERDUE_BATCH | SYSTEM | BILLING | finance_manager | 否 |
| BILL_CONFIRMED | BUSINESS | BILLING | finance_manager | 否 |
| RENOVATION_ENTRY_APPROVED | BUSINESS | RENOVATION | operation_manager | 否 |
| RENOVATION_INSPECTION_PASSED | BUSINESS | RENOVATION | operation_manager | 否 |
| RENOVATION_INSPECTION_FAILED | BUSINESS | RENOVATION | operation_manager | 否 |
| RENOVATION_OPENED | BUSINESS | RENOVATION | operation_manager, recruitment_manager | 否 |
| INTENTION_SUBMITTED | APPROVAL | INTENTION | admin, recruitment_manager | 否 |
| INTENTION_CONFIRMED | APPROVAL | INTENTION | — | 是 |
| INTENTION_REJECTED | APPROVAL | INTENTION | — | 是 |
| OVERDUE_CONTRACT | SYSTEM | CONTRACT | recruitment_manager | 否 |
| OVERDUE_BILL | SYSTEM | BILLING | finance_manager | 否 |
| EXPIRING_CONTRACT | SYSTEM | CONTRACT | recruitment_manager | 否 |
| EXPIRING_INTENTION | SYSTEM | INTENTION | recruitment_manager | 否 |
| OVERDUE_RENOVATION | SYSTEM | RENOVATION | operation_manager | 否 |
| WORKFLOW_TASK_ASSIGNED | APPROVAL | TASK | — | 否 |

## 注意事项

- 通知发送是**异步**的（`@Async` + Spring Event），不会阻塞业务主流程
- 模板Key命名规范：`{业务域}_{动作}`，全大写下划线分隔
- `bizType` 必须与 `SysNotification` 实体中定义的枚举值一致
- 定时任务通知的 `type` 统一使用 `"SYSTEM"`
