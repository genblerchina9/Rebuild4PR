# 首页工作台 - 待办事项

## 1. 数据库执行 (必须)

需要在数据库中执行建表脚本：

```bash
# 执行SQL脚本
mysql -u root -p your_database < backend/sql/31_dashboard_notification.sql
```

文件位置: `backend/sql/31_dashboard_notification.sql`

## 2. 权限菜单配置 (建议)

如需对工作台接口进行权限管控，需在系统菜单中添加以下权限标识：

| 权限标识 | 说明 |
|---------|------|
| `dashboard:overview` | 查看工作台总览 |
| `dashboard:todo` | 查看待办事项 |
| `notification:list` | 查看通知列表 |
| `notification:read` | 标记通知已读 |

> 当前实现未添加 `@PreAuthorize` 注解（工作台为所有登录用户可见），如需细粒度控制可后续添加。

## 3. 业务模块通知集成 (后续)

当前通知系统已提供完整的事件发布机制。业务模块（合同审批通过、账单到期等）需要发送通知时，只需发布事件：

```java
// 在业务Service中注入
@Autowired
private ApplicationEventPublisher eventPublisher;

// 发送通知
eventPublisher.publishEvent(NotificationEvent.of(
    this,
    userId,               // 接收者用户ID
    "APPROVAL",           // 类型: BUSINESS/APPROVAL/SYSTEM
    "合同审批已通过",       // 标题
    "合同编号 HT-20260228-001 已通过审批",  // 内容
    "/merchant/contract?id=123",           // 跳转链接
    "CONTRACT",           // 业务类型
    contractId            // 业务ID
));
```

**建议优先集成的业务场景：**
- 合同审批状态变更
- 账单到期提醒（提前3天）
- 装修验收到期提醒
- 意向金到期提醒

## 4. 图表丰富度 (可选优化)

当前图表仅包含铺位概况饼图。如需更丰富的图表展示（如月度签约趋势、收款走势等），需要：
- 后端 `DashboardMapper.xml` 中增加对应聚合SQL
- 前端 `DashboardServiceImpl` 中扩展 `buildChartData()` 方法
- 前端工作台页面中增加图表组件

## 5. 缓存优化 (可选)

当前实现每次请求都实时查询数据库。如数据量增大后性能不佳，可以：
- 引入 Redis 缓存 KPI 数据
- `DashboardScheduler` 每日零点刷新缓存
- 手动刷新按钮清除缓存并重新计算
