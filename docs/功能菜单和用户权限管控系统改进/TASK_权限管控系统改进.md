# 任务拆分文档 - 功能菜单和用户权限管控系统改进

## 1. 任务依赖图

```mermaid
graph TB
    T1[任务1: 环境准备和配置]
    T2[任务2: 数据库表结构创建]
    T3[任务3: Redis服务封装]
    T4[任务4: JWT工具类重构]
    T5[任务5: RefreshToken服务实现]
    T6[任务6: 权限缓存服务实现]
    T7[任务7: SecurityConfig修复]
    T8[任务8: LoginService重构]
    T9[任务9: AuthController增强]
    T10[任务10: PermissionAspect增强]
    T11[任务11: 审计日志服务实现]
    T12[任务12: 集成测试]

    T1 --> T2
    T1 --> T3
    T3 --> T4
    T3 --> T5
    T3 --> T6
    T2 --> T5
    T4 --> T5
    T4 --> T8
    T5 --> T8
    T6 --> T10
    T2 --> T11
    T7 -.独立.-> T12
    T8 --> T9
    T9 --> T12
    T10 --> T12
    T11 --> T12

    style T1 fill:#90EE90
    style T7 fill:#FFB6C1
    style T12 fill:#87CEEB
```

## 2. 任务详细拆分

### 任务1: 环境准备和配置
**优先级**: P0
**预估复杂度**: 低
**依赖**: 无

#### 输入契约
- 前置依赖: 无
- 输入数据: 用户提供的Redis连接配置
- 环境依赖: Spring Boot 2.7.18项目

#### 输出契约
- 交付物:
  1. application.yml中Redis配置已启用
  2. pom.xml依赖确认
  3. RedisConfig.java配置类启用
  4. JWT配置参数调整
  5. 审计日志配置添加
- 验收标准:
  - [ ] Redis连接测试通过
  - [ ] Spring Boot启动无异常
  - [ ] RedisTemplate Bean注入成功

#### 实现约束
- 技术栈: Spring Boot 2.7.18, spring-boot-starter-data-redis
- 接口规范: 使用用户提供的Redis连接参数
- 质量要求: 配置文件格式正确，连接稳定

#### 实现细节
**修改文件**:
1. `backend/src/main/resources/application.yml`
   - 启用Redis配置（使用用户提供的连接信息）
   - 修改JWT配置（access-token-expiration: 7200, refresh-token-expiration: 2592000）
   - 添加audit配置

2. `backend/src/main/java/com/mallmanagesystem/config/RedisConfig.java`
   - 取消注释，启用@Configuration和@EnableCaching
   - 配置RedisTemplate和CacheManager

3. `backend/src/main/java/com/mallmanagesystem/config/AsyncConfig.java`（新建）
   - 配置审计日志异步线程池

---

### 任务2: 数据库表结构创建
**优先级**: P0
**预估复杂度**: 低
**依赖**: 任务1

#### 输入契约
- 前置依赖: 任务1完成
- 输入数据: 设计文档中的表结构SQL
- 环境依赖: MySQL 8.0+ 数据库连接

#### 输出契约
- 交付物:
  1. `database/sql/sys_refresh_token.sql` - RefreshToken存储表
  2. `database/sql/sys_permission_audit_log.sql` - 权限审计日志表
  3. 表创建成功验证
- 验收标准:
  - [ ] 两张表创建成功
  - [ ] 索引创建完整
  - [ ] 表结构符合设计文档

#### 实现约束
- 数据库: MySQL 8.0+
- 字符集: utf8mb4
- 引擎: InnoDB

#### 实现细节
**创建文件**:
1. `database/sql/permission_security_enhancement.sql`
   ```sql
   -- RefreshToken存储表
   CREATE TABLE IF NOT EXISTS sys_refresh_token (...)

   -- 权限审计日志表
   CREATE TABLE IF NOT EXISTS sys_permission_audit_log (...)
   ```

---

### 任务3: Redis服务封装
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务1

#### 输入契约
- 前置依赖: 任务1（Redis配置完成）
- 输入数据: RedisTemplate Bean
- 环境依赖: Redis服务可用

#### 输出契约
- 交付物:
  1. `RedisService.java` - Redis操作封装类
  2. RefreshToken、权限缓存、Token黑名单操作方法
  3. 单元测试
- 验收标准:
  - [ ] 提供RefreshToken CRUD操作
  - [ ] 提供权限缓存操作
  - [ ] 提供Token黑名单操作
  - [ ] 支持TTL设置
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: StringRedisTemplate, RedisTemplate
- 接口规范: 统一的Redis Key前缀 `mall:`
- 质量要求: 异常处理完善，日志清晰

#### 实现细节
**创建文件**:
1. `backend/src/main/java/com/mallmanagesystem/service/RedisService.java`
   - saveRefreshToken()
   - getRefreshToken()
   - deleteRefreshToken()
   - cacheUserPermissions()
   - getUserPermissions()
   - deleteUserPermissions()
   - addToBlacklist()
   - isInBlacklist()

---

### 任务4: JWT工具类重构
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务3

#### 输入契约
- 前置依赖: 任务3（Redis服务可用）
- 输入数据: 现有JwtUtil.java
- 环境依赖: JWT配置参数

#### 输出契约
- 交付物:
  1. 重构后的`JwtUtil.java`
  2. 支持生成AccessToken和RefreshToken
  3. JWT Payload不再包含权限信息
  4. 支持验证Token类型
- 验收标准:
  - [ ] generateAccessToken()方法可用
  - [ ] generateRefreshToken()方法可用
  - [ ] JWT Payload只包含userId和username
  - [ ] 支持区分AccessToken和RefreshToken
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: io.jsonwebtoken 0.11.5
- 接口规范: 保持向后兼容
- 质量要求: Token签名安全，过期时间准确

#### 实现细节
**修改文件**:
1. `backend/src/main/java/com/mallmanagesystem/util/JwtUtil.java`
   - 添加accessTokenExpiration和refreshTokenExpiration配置
   - 重构generateToken方法，移除权限信息
   - 添加generateAccessToken()方法
   - 添加generateRefreshToken()方法
   - 添加validateRefreshToken()方法

---

### 任务5: RefreshToken服务实现
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务2, 任务3, 任务4

#### 输入契约
- 前置依赖: 任务2（表结构）、任务3（Redis服务）、任务4（JWT工具）
- 输入数据: userId, deviceInfo, ipAddress
- 环境依赖: Redis和MySQL可用

#### 输出契约
- 交付物:
  1. `RefreshTokenService.java`接口
  2. `RefreshTokenServiceImpl.java`实现
  3. `RefreshToken.java`实体类
  4. `RefreshTokenMapper.java`和XML
  5. `RefreshTokenDTO.java`
- 验收标准:
  - [ ] generateRefreshToken()方法可用
  - [ ] validateRefreshToken()方法可用
  - [ ] revokeRefreshToken()方法可用
  - [ ] revokeUserAllRefreshTokens()方法可用
  - [ ] RefreshToken存储在Redis和MySQL（双写）
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: MyBatis Plus, Redis
- 接口规范: 双写策略（Redis为主，MySQL为备份）
- 质量要求: 异常处理完善，支持并发

#### 实现细节
**创建文件**:
1. `backend/src/main/java/com/mallmanagesystem/entity/SysRefreshToken.java`
2. `backend/src/main/java/com/mallmanagesystem/dto/RefreshTokenDTO.java`
3. `backend/src/main/java/com/mallmanagesystem/service/IRefreshTokenService.java`
4. `backend/src/main/java/com/mallmanagesystem/service/impl/RefreshTokenServiceImpl.java`
5. `backend/src/main/java/com/mallmanagesystem/mapper/RefreshTokenMapper.java`
6. `backend/src/main/resources/mapper/RefreshTokenMapper.xml`

---

### 任务6: 权限缓存服务实现
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务3

#### 输入契约
- 前置依赖: 任务3（Redis服务）
- 输入数据: userId
- 环境依赖: Redis和权限查询Mapper

#### 输出契约
- 交付物:
  1. `PermissionCacheService.java`接口
  2. `PermissionCacheServiceImpl.java`实现
  3. 支持从Redis缓存查询权限
  4. 支持缓存刷新
- 验收标准:
  - [ ] getUserPermissions()方法可用
  - [ ] 优先从Redis查询
  - [ ] 缓存未命中时从数据库查询并缓存
  - [ ] refreshUserPermissions()方法可清除缓存
  - [ ] 缓存TTL为2小时
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: Redis, Spring Cache
- 接口规范: 使用Spring Cache注解
- 质量要求: 性能优化，缓存穿透防护

#### 实现细节
**创建文件**:
1. `backend/src/main/java/com/mallmanagesystem/service/IPermissionCacheService.java`
2. `backend/src/main/java/com/mallmanagesystem/service/impl/PermissionCacheServiceImpl.java`
   - @Cacheable注解实现缓存
   - @CacheEvict注解实现缓存清除
   - 集成现有的权限查询逻辑

---

### 任务7: SecurityConfig修复（最高优先级）
**优先级**: P0++
**预估复杂度**: 低
**依赖**: 无（独立任务）

#### 输入契约
- 前置依赖: 无
- 输入数据: 现有SecurityConfig.java
- 环境依赖: 无

#### 输出契约
- 交付物:
  1. 修复后的`SecurityConfig.java`
  2. 移除临时开放的接口
  3. 只保留必要的匿名接口
- 验收标准:
  - [ ] 移除/asset/**, /menu/**, /user/**, /role/**, /dept/**, /workflow/**开放配置
  - [ ] 未授权访问返回401
  - [ ] 核心接口需要认证
  - [ ] 测试验证通过

#### 实现约束
- 技术栈: Spring Security
- 接口规范: 只允许/api/auth/**, /api/public/**, /health等匿名访问
- 质量要求: 确保安全性，无遗漏

#### 实现细节
**修改文件**:
1. `backend/src/main/java/com/mallmanagesystem/config/SecurityConfig.java`
   - 删除第115-120行的临时开放配置
   - 只保留必要的匿名接口
   - 添加详细注释

---

### 任务8: LoginService重构
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务4, 任务5

#### 输入契约
- 前置依赖: 任务4（JWT工具）、任务5（RefreshToken服务）
- 输入数据: LoginRequest
- 环境依赖: 数据库、Redis

#### 输出契约
- 交付物:
  1. 重构后的`LoginServiceImpl.java`
  2. 修改后的`LoginResponse.java`
  3. 支持双Token返回
  4. 支持Token刷新逻辑
- 验收标准:
  - [ ] login()方法返回双Token
  - [ ] LoginResponse包含向后兼容字段
  - [ ] refreshToken()方法可刷新AccessToken
  - [ ] logout()方法撤销Token
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: Spring Boot, MyBatis
- 接口规范: 保持向后兼容
- 质量要求: 密码验证安全，异常处理完善

#### 实现细节
**修改文件**:
1. `backend/src/main/java/com/mallmanagesystem/dto/LoginResponse.java`
   - 添加accessToken字段
   - 添加refreshToken字段
   - 添加accessTokenExpireTime字段
   - 添加refreshTokenExpireTime字段
   - 保持token和expiresIn字段（兼容）

2. `backend/src/main/java/com/mallmanagesystem/service/impl/LoginServiceImpl.java`
   - 重构login()方法，生成双Token
   - 实现refreshToken()方法
   - 修改logout()方法，撤销Token

---

### 任务9: AuthController增强
**优先级**: P0
**预估复杂度**: 低
**依赖**: 任务8

#### 输入契约
- 前置依赖: 任务8（LoginService重构）
- 输入数据: HTTP请求
- 环境依赖: Spring Web

#### 输出契约
- 交付物:
  1. 修改后的`AuthController.java`
  2. 增强的/auth/refresh接口
  3. 增强的/auth/logout接口
  4. 新增`RefreshTokenRequest.java`
- 验收标准:
  - [ ] /auth/login返回双Token
  - [ ] /auth/refresh接受RefreshToken并返回新AccessToken
  - [ ] /auth/logout撤销Token
  - [ ] 错误处理完善
  - [ ] 接口测试通过

#### 实现约束
- 技术栈: Spring Web, Spring Security
- 接口规范: RESTful API
- 质量要求: 参数验证，异常处理

#### 实现细节
**创建文件**:
1. `backend/src/main/java/com/mallmanagesystem/dto/RefreshTokenRequest.java`

**修改文件**:
2. `backend/src/main/java/com/mallmanagesystem/controller/AuthController.java`
   - 修改/auth/login响应
   - 重构/auth/refresh接口
   - 增强/auth/logout逻辑

---

### 任务10: PermissionAspect增强
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务6

#### 输入契约
- 前置依赖: 任务6（权限缓存服务）
- 输入数据: 当前用户信息、@RequirePermission注解
- 环境依赖: Spring AOP

#### 输出契约
- 交付物:
  1. 修改后的`PermissionAspect.java`
  2. 集成PermissionCacheService
  3. 权限从缓存实时查询
- 验收标准:
  - [ ] 权限从Redis缓存查询
  - [ ] 缓存未命中时从数据库查询
  - [ ] 权限变更后立即生效
  - [ ] 性能测试通过（<50ms）
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: Spring AOP
- 接口规范: 保持@RequirePermission注解不变
- 质量要求: 性能优化，异常处理

#### 实现细节
**修改文件**:
1. `backend/src/main/java/com/mallmanagesystem/aspect/PermissionAspect.java`
   - 注入PermissionCacheService
   - 修改权限查询逻辑，从缓存获取
   - 添加性能日志

---

### 任务11: 审计日志服务实现
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务2

#### 输入契约
- 前置依赖: 任务2（审计日志表）
- 输入数据: 审计日志DTO
- 环境依赖: MySQL、异步线程池

#### 输出契约
- 交付物:
  1. `AuditLogService.java`接口
  2. `AuditLogServiceImpl.java`实现
  3. `SysPermissionAuditLog.java`实体类
  4. `AuditLogDTO.java`
  5. `PermissionAuditLogMapper.java`和XML
  6. 在PermissionAspect中集成
- 验收标准:
  - [ ] logPermissionCheckFail()方法可用
  - [ ] 异步写入数据库，不阻塞主流程
  - [ ] 记录完整的请求信息
  - [ ] 单元测试通过

#### 实现约束
- 技术栈: MyBatis Plus, Spring Async
- 接口规范: 异步方法，@Async注解
- 质量要求: 异常处理，日志完整

#### 实现细节
**创建文件**:
1. `backend/src/main/java/com/mallmanagesystem/entity/SysPermissionAuditLog.java`
2. `backend/src/main/java/com/mallmanagesystem/dto/AuditLogDTO.java`
3. `backend/src/main/java/com/mallmanagesystem/service/IAuditLogService.java`
4. `backend/src/main/java/com/mallmanagesystem/service/impl/AuditLogServiceImpl.java`
5. `backend/src/main/java/com/mallmanagesystem/mapper/PermissionAuditLogMapper.java`
6. `backend/src/main/resources/mapper/PermissionAuditLogMapper.xml`

**修改文件**:
7. `backend/src/main/java/com/mallmanagesystem/aspect/PermissionAspect.java`
   - 注入AuditLogService
   - 在权限验证失败时记录日志

---

### 任务12: 集成测试
**优先级**: P0
**预估复杂度**: 中
**依赖**: 任务7, 任务9, 任务10, 任务11

#### 输入契约
- 前置依赖: 所有核心任务完成
- 输入数据: 测试用例
- 环境依赖: 完整的运行环境

#### 输出契约
- 交付物:
  1. 集成测试类
  2. 测试报告
  3. 问题修复
- 验收标准:
  - [ ] H1验收：SecurityConfig修复验证
  - [ ] H2验收：双Token机制验证
  - [ ] H3验收：权限实时性验证
  - [ ] H4验收：审计日志验证
  - [ ] 所有验收标准通过

#### 实现约束
- 技术栈: JUnit, Spring Boot Test
- 质量要求: 覆盖关键路径，自动化测试

#### 实现细节
**创建文件**:
1. `backend/src/test/java/com/mallmanagesystem/security/SecurityConfigTest.java`
2. `backend/src/test/java/com/mallmanagesystem/auth/TokenRefreshTest.java`
3. `backend/src/test/java/com/mallmanagesystem/permission/PermissionCacheTest.java`
4. `backend/src/test/java/com/mallmanagesystem/audit/AuditLogTest.java`

**测试场景**:
- 未授权访问核心接口返回401
- AccessToken过期后使用RefreshToken刷新
- 权限变更后立即生效
- 权限验证失败记录审计日志

---

## 3. 任务优先级汇总

| 任务ID | 任务名称 | 优先级 | 预估工作量 | 依赖任务 |
|--------|---------|--------|-----------|---------|
| T1 | 环境准备和配置 | P0 | 0.5天 | 无 |
| T7 | SecurityConfig修复 | P0++ | 0.5天 | 无 |
| T2 | 数据库表结构创建 | P0 | 0.5天 | T1 |
| T3 | Redis服务封装 | P0 | 1天 | T1 |
| T4 | JWT工具类重构 | P0 | 1天 | T3 |
| T5 | RefreshToken服务实现 | P0 | 1.5天 | T2,T3,T4 |
| T6 | 权限缓存服务实现 | P0 | 1天 | T3 |
| T8 | LoginService重构 | P0 | 1天 | T4,T5 |
| T9 | AuthController增强 | P0 | 0.5天 | T8 |
| T10 | PermissionAspect增强 | P0 | 1天 | T6 |
| T11 | 审计日志服务实现 | P0 | 1天 | T2 |
| T12 | 集成测试 | P0 | 1天 | T7,T9,T10,T11 |

**总计**: 约10-11个工作日

## 4. 并行执行建议

### 第一批（并行）
- T1: 环境准备和配置
- T7: SecurityConfig修复（独立，最高优先级）

### 第二批（并行）
- T2: 数据库表结构创建（依赖T1）
- T3: Redis服务封装（依赖T1）

### 第三批（并行）
- T4: JWT工具类重构（依赖T3）
- T6: 权限缓存服务实现（依赖T3）

### 第四批
- T5: RefreshToken服务实现（依赖T2,T3,T4）

### 第五批（并行）
- T8: LoginService重构（依赖T4,T5）
- T11: 审计日志服务实现（依赖T2）

### 第六批（并行）
- T9: AuthController增强（依赖T8）
- T10: PermissionAspect增强（依赖T6）

### 第七批
- T12: 集成测试（依赖T7,T9,T10,T11）

---

**文档版本**: v1.0
**创建时间**: 2026-02-02
**审核状态**: ✅ 任务拆分完成，可进入审批阶段
