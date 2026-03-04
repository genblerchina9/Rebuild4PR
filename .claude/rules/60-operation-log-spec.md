# 操作日志开发规范

> 新建或修改 Controller 接口时**必须**遵循本规范，确保所有关键操作都被审计日志记录。

## 核心机制

系统通过 `@Log` 注解 + `LogAspect` AOP 切面自动拦截并异步记录操作日志，无需手动编写日志保存代码。

**关键文件**：
| 文件 | 作用 |
|------|------|
| `annotation/Log.java` | `@Log` 注解定义 |
| `aspect/LogAspect.java` | AOP 切面，自动拦截并记录 |
| `entity/SysOperationLog.java` | 日志实体 |
| `service/IOperationLogService.java` | 日志服务（异步写入） |

## 哪些方法必须加 @Log

**必须加**（写操作）：
- 新增（POST create/add/submit）
- 修改（PUT/PATCH update/edit）
- 删除（DELETE）
- 状态变更（approve/reject/confirm/withdraw）
- 导入导出（import/export）
- 文件上传（upload）
- 授权分配（grant/assign）
- 审批操作（submit/approve/reject）

**不需要加**（读操作）：
- 分页查询（GET page/list）
- 详情查询（GET /{id}）
- 统计数据（GET statistics/summary/count）
- 下载模板（GET template）

## 注解使用规范

```java
@Log(
    module = "模块名称",           // 必填：与菜单/功能模块对应，如"招商合同"、"开业筹备"
    function = "功能名称",          // 必填：具体操作功能，如"创建合同"、"核准进场"
    description = "操作描述",       // 必填：简洁描述该操作
    businessType = Log.BusinessType.INSERT,  // 必填：业务类型枚举
    operationType = "ADD"          // 必填：操作类型字符串
)
```

### businessType 与 operationType 对应关系

| 操作场景 | businessType | operationType |
|----------|-------------|---------------|
| 新增/创建 | `INSERT` | `"ADD"` |
| 修改/更新/状态变更 | `UPDATE` | `"UPDATE"` |
| 删除 | `DELETE` | `"DELETE"` |
| 授权/分配 | `GRANT` | `"GRANT"` |
| 导出 | `EXPORT` | `"EXPORT"` |
| 导入 | `IMPORT` | `"IMPORT"` |
| 上传 | `UPLOAD` | `"UPLOAD"` |
| 下载 | `DOWNLOAD` | `"DOWNLOAD"` |
| 登录 | `LOGIN` | （自动） |
| 登出 | `LOGOUT` | `"LOGOUT"` |

### 可选参数

```java
saveRequestData = true,   // 默认 true，记录请求参数
saveResponseData = false  // 默认 false，特殊场景可开启（如登录返回token）
```

## 完整示例

```java
import com.mallmanagesystem.annotation.Log;

@RestController
@RequestMapping("/xxx")
public class XxxController {

    // 查询 —— 不加 @Log
    @GetMapping("/page")
    public Result<PageResult<XxxVO>> getPage(...) { ... }

    // 新增 —— 必须加 @Log
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('xxx:add')")
    @Log(module = "模块名", function = "创建XXX", description = "创建XXX记录",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody XxxDTO dto) { ... }

    // 修改 —— 必须加 @Log
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('xxx:edit')")
    @Log(module = "模块名", function = "修改XXX", description = "修改XXX记录",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody XxxDTO dto) { ... }

    // 删除 —— 必须加 @Log
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('xxx:delete')")
    @Log(module = "模块名", function = "删除XXX", description = "删除XXX记录",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) { ... }

    // 审批/状态变更 —— 必须加 @Log
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('xxx:approve')")
    @Log(module = "模块名", function = "审批通过", description = "审批通过XXX",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> approve(@PathVariable Long id) { ... }
}
```

## module 命名规范

`module` 字段应与系统菜单/功能模块一一对应，当前已使用的 module 名称：

| module | 对应功能 |
|--------|---------|
| 认证管理 | 登录/登出 |
| 用户管理 | 用户 CRUD、密码、角色分配 |
| 角色管理 | 角色 CRUD、权限分配 |
| 菜单管理 | 菜单 CRUD |
| 部门管理 | 部门 CRUD |
| 招商合同 | 合同 CRUD、状态变更、意向结转 |
| 合同审批 | 提交/通过/驳回审批 |
| 月度费用 | 费用生成、录入、导入、账单关联 |
| 收付计划 | 账单生成、收款登记、金额调整 |
| 开业筹备 | 筹备记录、进场验收、开业确认 |
| 销售上报 | 销售数据提交、审核、导入 |
| 文件管理 | 文件上传 |
| 工作流任务 | 签收/完成/转办/委托/退回 |

新增模块时，在此表中补充对应的 module 名称。

## 新建 Controller 自查清单

每次创建或修改 Controller 时，提交前逐项检查：

- [ ] 所有写操作方法（POST/PUT/DELETE）是否已加 `@Log` 注解
- [ ] `import com.mallmanagesystem.annotation.Log;` 是否已添加
- [ ] `module` 是否与菜单模块对应
- [ ] `businessType` 和 `operationType` 是否匹配操作语义
- [ ] 敏感数据操作（密码重置等）的 `saveResponseData` 是否为 `false`（默认值）
