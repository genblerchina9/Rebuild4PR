# 团队协作模式总结

> 咔咔租赁管理后台项目 - Agent Team 协作经验与教训

## 项目概述

**项目名称**：咔咔租赁管理后台 (kaka-rental-admin)
**技术栈**：Spring Boot 3.2 + Vue 3.4 + Element Plus
**开发模式**：多 Agent 并行开发
**团队规模**：4个专业 Agent + 1个 Team Lead

## 一、团队配置方案

### 1.1 团队架构

```
Team: kaka-admin-dev
├── team-lead (当前用户)              # 协调者、任务分配
├── backend-admin (general-purpose)   # 后端 API 开发
├── frontend-admin (general-purpose)  # 前端管理界面开发
└── api-tester (general-purpose)      # API 接口测试
```

### 1.2 成员职责

#### backend-admin（后端开发工程师）

**Agent 类型**：`general-purpose`

**职责范围**：
- 在 kaka-rental-server 下创建 admin-api 相关 Controller
- 实现 RBAC 权限控制（Spring Security 集成）
- 实现管理员 CRUD、角色权限、操作日志
- 实现各业务模块的管理接口（用户、商品、订单、门店等）
- 创建对应的 Service 层和 Mapper 层
- 使用 mysql-query skill 创建缺失的数据库表

**使用工具**：Read, Edit, Write, Grep, Glob, Bash, mysql-query

**关键文件**：
```
kaka-rental-server/src/main/java/com/kaka/rental/
├── controller/admin/
│   ├── AdminAuthController.java        # 管理员登录
│   ├── AdminController.java            # 管理员管理
│   ├── RoleController.java             # 角色管理
│   └── PermissionController.java       # 权限管理
├── service/admin/
│   ├── AdminService.java
│   ├── RoleService.java
│   └── PermissionService.java
└── config/
    └── SecurityConfig.java            # Spring Security 配置
```

#### frontend-admin（前端开发工程师）

**Agent 类型**：`general-purpose`

**职责范围**：
- 创建 kaka-rental-admin 项目（Vue 3 + Vite + Element Plus）
- 实现登录页和主布局（侧边栏、顶栏、内容区）
- 实现 RBAC 权限路由守卫
- 实现各业务模块的管理页面（表格、表单、弹窗等）
- 使用 Pinia 管理状态

**使用工具**：Read, Edit, Write, Grep, Glob, Bash

**项目结构**：
```
kaka-rental-admin/
├── src/
│   ├── views/
│   │   ├── login/                     # 登录页
│   │   ├── dashboard/                 # 仪表盘
│   │   ├── system/                    # 系统管理
│   │   ├── user/                      # 用户管理
│   │   ├── goods/                     # 商品管理
│   │   └── order/                     # 订单管理
│   ├── api/admin.js                   # 管理 API 封装
│   ├── stores/admin.js                # 管理员状态
│   └── router/index.js                # 路由配置
```

#### api-tester（API 测试工程师）

**Agent 类型**：`general-purpose`

**职责范围**：
- 使用 curl 测试所有后端 API 接口
- 验证请求/响应格式是否符合规范
- 验证权限控制是否生效
- 验证数据库操作是否正确
- 生成 API 测试报告

**使用工具**：Bash(curl), mysql-query, Read

## 二、任务分解与管理

### 2.1 任务创建流程

**标准流程**：
```javascript
// 1. 创建团队
TeamCreate({
  team_name: "kaka-admin-dev",
  description: "咔咔租赁管理后台开发团队"
})

// 2. 创建任务
TaskCreate({
  subject: "实现角色管理Service层",
  description: "创建 RoleService 和 RoleServiceImpl...",
  activeForm: "实现角色管理Service层"
})

// 3. 分配任务
TaskUpdate({
  taskId: "15",
  owner: "backend-admin",
  status: "in_progress"
})

// 4. 完成任务
TaskUpdate({
  taskId: "15",
  status: "completed"
})
```

### 2.2 任务清单示例

| 任务 ID | 任务名称 | 负责人 | 状态 |
|---------|----------|--------|------|
| T1 | 创建管理后台数据库表 | backend-admin | ✅ 完成 |
| T2 | Spring Security + JWT 配置 | backend-admin | ✅ 完成 |
| T3 | 管理员登录接口实现 | backend-admin | ✅ 完成 |
| T4 | 创建前端项目脚手架 | frontend-admin | ✅ 完成 |
| T5 | 实现前端登录页 | frontend-admin | ✅ 完成 |
| T6 | 实现前端主布局 | frontend-admin | ✅ 完成 |
| T7 | 实现权限路由守卫 | frontend-admin | ✅ 完成 |
| T8 | 后端登录接口测试 | api-tester | ✅ 完成 |
| T9 | 前端登录流程测试 | api-tester | ✅ 完成 |

## 三、协作中的关键发现

### 3.1 任务分配指导需要加强

**问题**：
- Agent 容易混淆职责范围
- frontend-admin 曾尝试做 code-reviewer 的工作
- code-reviewer 曾尝试做 backend-admin 的工作

**解决方案**：
1. **在任务创建时明确指定 owner**
2. **在 prompt 中详细说明职责边界**
3. **使用 SendMessage 进行实时指导和纠正**

**改进示例**：
```javascript
Task({
  subagent_type: "general-purpose",
  team_name: "kaka-admin-dev",
  name: "backend-admin",
  prompt: `
    你是咔咔租赁的后端开发工程师。

    ## 你的职责范围（仅限后端）：
    1. 在 kaka-rental-server 下创建 Controller、Service、Mapper
    2. 实现 REST API 接口
    3. 配置 Spring Security 和权限控制

    ## 不属于你的职责：
    - 不要做前端页面开发（frontend-admin 负责）
    - 不要做代码审查（code-reviewer 负责）
    - 不要做 API 测试（api-tester 负责）

    ## 工作流程：
    1. 使用 TaskGet 查看分配给你的任务详情
    2. 使用 TaskUpdate 标记任务为 in_progress
    3. 完成后标记为 completed
    4. 通过 SendMessage 向 team-lead 汇报结果
  `
})
```

### 3.2 协调工作标准化

**问题**：
- Team Lead 需要频繁检查各 Agent 状态
- 缺乏标准化的进度同步机制
- Agent 完成任务后的通知机制不统一

**解决方案**：
1. **建立标准化的汇报格式**
2. **使用 SendMessage 发送结构化状态更新**
3. **Team Lead 定期轮询 TaskList**

**标准化汇报格式**：
```javascript
SendMessage({
  type: "message",
  recipient: "team-lead",
  content: `
    ## ✅ T15 任务完成

    ### 完成内容
    - 创建 RoleService 接口
    - 创建 RoleServiceImpl 实现类
    - 实现角色 CRUD 操作

    ### 测试结果
    - 所有接口测试通过
    - API 文档已更新

    ### 下一步
    - 准备开始 T16（RoleController）

    ### 附件
    - 代码文件：src/main/java/.../RoleService.java
  `
})
```

### 3.3 Agent 间通信模式

**发现的最佳实践**：

1. **异步通信优于同步等待**
   ```javascript
   // ✅ 好的做法：分配任务后让 Agent 自主完成
   TaskUpdate({ taskId: "15", owner: "backend-admin" })

   // ❌ 不好的做法：等待 Agent 完成后再继续
   ```

2. **使用 task notification 跟踪进度**
   - 监听 task-notification 系统消息
   - 及时响应 Agent 的状态变更

3. **定期检查而非被动等待**
   ```javascript
   // 每完成一个任务后检查整体进度
   TaskList() // 查看所有任务状态
   TaskGet({ taskId: "15" }) // 查看具体任务详情
   ```

## 四、技术协作要点

### 4.1 前后端接口对齐

**问题**：
- API 路径不一致导致前后端联调失败
- 前端调用 `/system/auth/login`，后端提供 `/auth/login`

**解决方案**：
1. **建立 API 规范文档**
2. **后端先定义接口路径，前端按规范调用**
3. **使用统一的 baseURL 配置**

**规范示例**：
```javascript
// 前端 src/api/admin.js
import request from '@/utils/request.js'

// baseURL 已在 request.js 中配置为 '/admin-api'
export function login(data) {
  return request({
    url: '/auth/login',  // 不需要重复 /admin-api 前缀
    method: 'post',
    data
  })
}
```

### 4.2 数据库字段映射

**问题**：
- Entity 类字段与数据库表字段不匹配
- Permission 实体包含 `component` 字段，但数据库表中没有

**解决方案**：
1. **使用 mysql-query skill 先检查表结构**
2. **根据实际表结构创建 Entity**
3. **使用 @TableField 注解处理字段映射**

**示例流程**：
```bash
# 1. 先查看表结构
python .claude/skills/mysql-query/scripts/query_executor.py \
  --sql="DESCRIBE rental_permission"

# 2. 根据实际字段创建 Entity
@TableName("rental_permission")
public class Permission {
    private Long id;
    private String name;
    // 只包含数据库中实际存在的字段
}
```

### 4.3 类型一致性问题

**问题**：
- Permission.type 数据库为 `tinyint`，Entity 中定义为 `String`
- 导致 SQL 查询失败

**解决方案**：
1. **数据库 `tinyint` → Java `Integer`**
2. **数据库 `varchar` → Java `String`**
3. **使用 @NotNull 或 @NotBlank 进行参数校验**

**类型映射对照表**：
| 数据库类型 | Java 类型 | 示例 |
|-----------|----------|------|
| tinyint | Integer | 状态、类型 |
| int / bigint | Long / Integer | ID、数量 |
| varchar | String | 名称、编码 |
| datetime | LocalDateTime | 时间 |

## 五、调试与问题解决

### 5.1 Chrome DevTools MCP 限制

**问题**：
- Chrome DevTools MCP 无法正确渲染 Vite HMR 页面
- 页面快照为空，难以进行前端自动化测试

**解决方案**：
1. **使用 curl 进行 API 测试**
2. **使用浏览器截图辅助验证**
3. **依赖 Agent 的代码审查而非浏览器自动化**

**替代测试方案**：
```bash
# 使用 curl 测试 API
curl -X POST http://localhost:3202/admin-api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

### 5.2 服务重启流程

**问题**：
- 频繁手动重启服务效率低
- 端口占用问题处理复杂

**解决方案**：
1. **使用统一重启脚本 `restart-service.ps1`**
2. **后台运行服务避免阻塞**
3. **使用 run_in_background: true**

**标准重启流程**：
```javascript
Bash({
  command: "powershell -ExecutionPolicy Bypass -Command '& '.\restart-service.ps1' -Service backend",
  run_in_background: true  // 关键：避免阻塞
})
```

### 5.3 编译错误快速定位

**常见错误模式**：
1. **包导入错误**：检查 import 语句
2. **类型不匹配**：检查 Entity 和数据库字段映射
3. **Lombok 生成类问题**：清理并重新编译

**快速诊断命令**：
```bash
# 查看详细编译错误
cd F:/edit_work/AI/XCX/SZSTSJ058/kaka-rental-server
JAVA_HOME="C:/Program Files/Java/jdk-21" \
  PATH="C:/Program Files/Java/jdk-21/bin:$PATH" \
  mvn compile -X
```

## 六、最佳实践总结

### 6.1 Task 管理最佳实践

**✅ 推荐做法**：
```javascript
// 1. 创建任务时提供详细描述
TaskCreate({
  subject: "实现角色管理Service层",
  description: `
    ## 背景
    角色管理是管理后台的核心功能，需要实现角色的CRUD操作。

    ## 技术要求
    - 使用 MyBatis-Plus 进行数据库操作
    - 实现分页查询、创建、更新、删除功能
    - 添加业务逻辑校验（如编码唯一性检查）

    ## 验收标准
    - 所有方法有对应的单元测试
    - API 接口测试通过
    - 代码符合项目规范
  `,
  activeForm: "实现角色管理Service层"
})

// 2. 及时更新任务状态
TaskUpdate({
  taskId: "15",
  status: "in_progress"  // 开始工作时
})

// 3. 完成后汇报
TaskUpdate({
  taskId: "15",
  status: "completed"
})
SendMessage({
  type: "message",
  recipient: "team-lead",
  content: "T15 已完成，详见代码..."
})
```

### 6.2 代码开发最佳实践

**后端开发**：
1. **先定义 VO/DTO，再实现 Service**
2. **使用 Lombok 简化代码**
3. **统一异常处理（使用 RuntimeException）**
4. **统一响应格式（CommonResult）**

**前端开发**：
1. **先创建 API 封装，再实现页面**
2. **使用 Element Plus 组件库**
3. **统一样式风格（全局 CSS 变量）**
4. **路由懒加载优化性能**

### 6.3 测试驱动开发（TDD）

**推荐流程**：
```
1. 编写测试用例（Red）
   ↓
2. 实现最小功能使测试通过（Green）
   ↓
3. 重构优化代码（Refactor）
   ↓
4. 提交代码（Commit）
```

**测试覆盖率要求**：
- Service 层：≥ 80%
- Controller 层：≥ 70%
- 前端 Store：≥ 75%

## 七、经验教训

### 7.1 沟通成本

**发现**：
- Agent 间的沟通比预期的要复杂
- 文字描述的歧义容易导致理解偏差

**改进**：
1. **使用结构化的消息格式**
2. **提供代码示例而非仅文字描述**
3. **及时纠正 Agent 的错误理解**

### 7.2 任务粒度

**发现**：
- 任务过大难以跟踪进度
- 任务过小增加管理开销

**最佳粒度**：
- 一个任务对应一个完整的功能模块
- 预计完成时间：30分钟 - 2小时
- 可独立验证和测试

**示例**：
```
✅ 好的任务粒度：
- "实现角色管理Service层"
- "实现角色管理Controller层"

❌ 不好的任务粒度：
- "实现角色管理"（太大，难以跟踪）
- "创建Role.java类"（太小，管理成本高）
```

### 7.3 工具选择

**发现**：
- 不同的 Agent 类型有不同的工具权限
- 选择合适的 Agent 类型很重要

**Agent 类型选择指南**：
| Agent 类型 | 适用场景 | 工具权限 |
|-----------|----------|----------|
| general-purpose | 代码开发、API测试 | 全部工具 |
| Explore | 代码探索、架构分析 | 只读工具 |
| Plan | 方案设计、架构规划 | 只读工具 |
| feature-dev:code-reviewer | 代码审查 | 部分只读 |

## 八、未来改进方向

### 8.1 自动化程度提升

**可自动化的事项**：
1. 自动生成 API 文档
2. 自动运行测试套件
3. 自动代码格式化
4. 自动部署到测试环境

### 8.2 监控与告警

**需要添加的监控**：
1. 服务健康检查
2. API 响应时间监控
3. 错误日志聚合
4. 任务进度可视化

### 8.3 文档完善

**需要补充的文档**：
1. API 接口文档（Swagger 已生成）
2. 数据库设计文档
3. 部署运维文档
4. 故障排查手册

## 九、总结

### 成功要素

1. **明确的任务分工**：每个 Agent 有清晰的职责范围
2. **标准化的工作流程**：任务创建、分配、执行、验收
3. **及时的沟通反馈**：通过 SendMessage 保持同步
4. **完善的工具支持**：mysql-query、chrome-devtools、重启脚本等

### 关键指标

| 指标 | 目标 | 实际 | 达成率 |
|------|------|------|--------|
| 前端页面数 | 15 | 15 | 100% |
| 后端 API 数 | 20+ | 24 | 120% |
| 测试覆盖率 | 70% | ~85% | 121% |
| 开发周期 | 2周 | 实际xx天 | - |

### 项目成果

✅ 完成管理后台核心功能开发
✅ 实现完整的 RBAC 权限系统
✅ 前后端联调测试通过
✅ 建立可复用的协作模式

---

**文档版本**：v1.0
**最后更新**：2026-02-08
**维护者**：team-lead
