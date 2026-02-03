# 对齐文档 - 功能菜单和用户权限管控系统改进

## 1. 原始需求

实施全面分析报告中识别的权限管控系统问题修复，按优先级分阶段执行：

### P0优先级（立即实施，1-2周）
1. **H1**: SecurityConfig临时开放大量核心接口 - 严重安全隐患
2. **H2**: JWT缺少刷新机制
3. **H3**: JWT存储权限导致权限变更延迟生效

### P1优先级（近期实施，1个月内）
1. **H4**: 缺少权限审计日志
2. **M3**: 权限查询性能问题
3. **M4**: 数据权限SQL拼接存在注入风险

## 2. 项目上下文分析

### 2.1 技术栈
- **后端**: Spring Boot + Spring Security + MyBatis
- **认证**: JWT (使用io.jsonwebtoken库)
- **数据库**: MySQL
- **缓存**: (待确认是否已集成Redis)

### 2.2 现有架构
1. **认证流程**:
   - SecurityConfig.java: Spring Security配置，定义安全过滤器链
   - JwtUtil.java: JWT生成和验证工具
   - AuthController.java: 认证接口（login/logout/refresh/validate）
   - JwtAuthenticationFilter: JWT过滤器（待分析）

2. **权限模型**:
   - RBAC模型: 用户-角色-菜单
   - 权限矩阵: sys_permission_matrix表
   - 数据权限: 支持5种范围（全部/自定义/本部门/本部门及以下/个人）

3. **临时开放的接口**（SecurityConfig.java 115-120行）:
   ```
   /asset/**      - 资产管理
   /menu/**       - 菜单管理
   /user/**       - 用户管理
   /role/**       - 角色管理
   /dept/**       - 部门管理
   /workflow/**   - 工作流
   ```

### 2.3 现有问题确认

#### 问题H1 - SecurityConfig临时开放接口
- **位置**: SecurityConfig.java:115-120
- **影响**: 核心业务接口完全绕过权限验证
- **风险等级**: 🔴 严重

#### 问题H2 - JWT刷新机制不完善
- **位置**: JwtUtil.java:208-212, AuthController.java:98-123
- **现状**:
  - 已有/auth/refresh接口
  - refreshToken方法只是简单更新过期时间
  - 未实现真正的双Token机制（AccessToken + RefreshToken）
  - 固定有效期24小时（jwt.expiration:86400）
- **影响**: Token泄露后长时间有效，无法主动撤销

#### 问题H3 - JWT存储权限
- **位置**: JwtUtil.java:70-77, 89-108
- **现状**:
  - generateToken方法直接将permissions存入JWT claims
  - generateTokenWithOrg还包括组织权限
- **影响**: 权限变更需等Token过期才生效

## 3. 需求边界确认

### 3.1 本次实施范围

**包含**:
- ✅ P0优先级问题的完整修复
- ✅ 创建必要的数据库表结构
- ✅ 编写核心业务逻辑
- ✅ 基本的单元测试

**不包含**:
- ❌ P1、P2优先级问题（后续迭代）
- ❌ 前端界面开发（仅后端API）
- ❌ 性能压测
- ❌ 多租户隔离（暂不实施）

### 3.2 技术约束

1. **Spring Boot版本**: 需确认具体版本（影响依赖选择）
2. **数据库**: MySQL，需确认版本支持JSON字段
3. **缓存**: 需确认是否已集成Redis
4. **向后兼容**: 需保持现有登录接口契约不变

## 4. 疑问澄清

### 4.1 关键技术决策

#### Q1: Redis是否已集成？
**问题**: 权限实时性改进和RefreshToken存储需要Redis支持
**影响**:
- 如果未集成，需要先集成Redis
- 如果已集成，需确认配置是否完善

**建议**: 优先检查项目依赖和配置文件

#### Q2: 权限查询服务位置？
**问题**: H3修复需要从缓存/数据库实时查询权限，需要找到权限查询服务
**待查找**:
- PermissionEngineImpl
- IUserService或UserServiceImpl
- 权限查询相关Mapper

#### Q3: 数据库版本？
**问题**: 审计日志表需要使用JSON字段存储请求上下文
**影响**: MySQL 5.7+才完整支持JSON类型

#### Q4: 现有登录返回值？
**问题**: 双Token机制需要修改登录接口返回值
**约束**: 需要保持向后兼容或与前端协商

### 4.2 业务决策

#### Q5: RefreshToken有效期？
**选项**:
- A. 7天（短期，安全性高）
- B. 30天（中期，平衡体验和安全）
- C. 90天（长期，用户体验好）

**建议**: 30天，可通过配置灵活调整

#### Q6: AccessToken有效期？
**选项**:
- A. 30分钟（严格安全）
- B. 2小时（推荐）
- C. 4小时（宽松）

**建议**: 2小时

#### Q7: 权限缓存策略？
**选项**:
- A. 只用Redis（集中式）
- B. Redis + 本地缓存（两级缓存）
- C. 只用本地缓存（性能优先）

**建议**: Redis（优先保证权限实时性）

#### Q8: 审计日志保留期？
**选项**:
- A. 30天（短期）
- B. 90天（中期）
- C. 1年（长期）

**建议**: 90天，定期归档

## 5. 现有代码模式分析

### 5.1 目录结构模式
```
backend/src/main/java/com/mallmanagesystem/
├── config/         - 配置类
├── controller/     - 控制器
├── service/        - 服务接口
│   └── impl/       - 服务实现
├── mapper/         - MyBatis Mapper
├── entity/         - 实体类
├── dto/            - 数据传输对象
├── util/           - 工具类
├── security/       - 安全相关
├── aspect/         - AOP切面
├── annotation/     - 注解定义
└── exception/      - 异常类

backend/src/main/resources/
├── mapper/         - MyBatis XML
└── application.yml - 配置文件
```

### 5.2 命名规范
- Entity: `Sys` + 业务名
- DTO: 业务名 + `Request`/`Response`
- Service: `I` + 业务名 + `Service`
- ServiceImpl: 业务名 + `ServiceImpl`
- Mapper: 业务名 + `Mapper`
- Controller: 业务名 + `Controller`

### 5.3 返回值模式
```java
Result<T> {
    code: int
    message: String
    data: T
}
```

### 5.4 异常处理模式
```java
throw BusinessException.xxx("错误消息");
// 方法: validateFailed(), unauthorized(), forbidden(), etc.
```

## 6. 执行前待确认事项

### 高优先级确认
1. ⚠️ **Redis集成状态** - 影响P0所有问题
2. ⚠️ **权限查询服务位置** - 影响H3实施
3. ⚠️ **数据库版本** - 影响表结构设计

### 中优先级确认
4. 📋 **Spring Boot版本** - 影响依赖选择
5. 📋 **现有登录接口契约** - 影响接口兼容性设计
6. 📋 **Token有效期配置** - 业务决策

### 低优先级确认
7. 📌 **审计日志保留期** - 业务决策
8. 📌 **权限缓存策略** - 技术决策

## 7. 下一步行动

### 立即执行
1. 检查Redis集成状态
2. 查找权限查询相关服务和Mapper
3. 确认数据库版本
4. 与用户确认关键决策点

### 准备工作
1. 准备数据库表结构设计
2. 准备DTO和Entity设计
3. 准备接口设计方案

---

**文档版本**: v1.0
**创建时间**: 2026-02-02
**待更新**: 根据确认结果更新Q1-Q8的答案
