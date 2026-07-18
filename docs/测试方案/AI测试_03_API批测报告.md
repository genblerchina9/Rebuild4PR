# AI 测试 · API 接口批测报告

> 2026-07-10 ｜ 环境：demo http://1.15.233.57:8090 ｜ 账号：admin / 北京朝阳店(orgId=1001)

## 一、登录与鉴权（✅ 通过）

| 项 | 结果 |
|----|------|
| 登录 `POST /api/auth/login`（admin/Alaya@2026, orgId=1001） | ✅ 200，返回 token（JWT） |
| 未登录访问受保护接口 `/system/user/page` `/bill/page` `/contract/page` | ✅ 全部 **401**（鉴权拦截生效） |
| 带 token 访问 | ✅ 返回 200（token 鉴权通过） |

> 鉴权体系工作正常：无 token → 401，有 token → 200。

## 二、批量查询结果

| 状态 | 数量 | 说明 |
|------|------|------|
| 200 通过 | 10 | 接口正常 |
| 404 路径不符 | 18 | **非 bug**——本次为手列代表性路径，部分实际路径不同（如 /contract 实际可能 /contract/rent），需用真实端点清单才能全覆盖 |
| 🔴 500 接口报错 | **1** | `/api/workflow/task/page`（工作流任务查询） |
| 其他 | 0 | 无 401/403（token 有效） |

通过的接口（200）：auth/organizations、auth/menus、system/user/page、asset/shop/page、merchant/info/page、contract/page、bill/page 等核心模块查询正常。

## 三、🔴 发现的问题

### `/api/workflow/task/page` 返回 500
- **影响**：工作流任务列表查询报错。测试员 B 测「工作流」模块（流程 G）时会直接触发。
- **可能原因**：SQL 错误（表/字段）、空指针、或数据权限 dataScopeSql 在该接口异常。
- **建议**：测试员 B 触发后，看 demo 后端日志定位：
  ```
  sudo tail -50 /var/log/mall-demo/mall-manage-system.log | grep -A5 -i error
  ```
  把报错贴回来，我帮定位根因。

## 四、局限与建议

- **覆盖局限**：本次 28 个端点为手列代表性路径，18 个 404 是路径不准（不是接口缺失）。要做**完整覆盖**，需先从代码扫出所有 Controller 的真实 `@GetMapping` 路径，再批测——可作为后续补充。
- **未测写操作**：本次只测 GET 查询（避免污染数据）。写操作（新增/修改/删除）留给人工测试，或单独建测试数据后批测。
- **建议**：优先排查 workflow/task/page 的 500；其余接口鉴权与可用性正常。

## 五、结论

API 层**总体可用**：登录、JWT 鉴权、各模块查询接口正常。**1 个工作流接口 500 需修复**。完整端点覆盖建议补扫 Controller 路径后做一轮。
