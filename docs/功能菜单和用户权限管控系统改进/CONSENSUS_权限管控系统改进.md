# 共识文档 - 功能菜单和用户权限管控系统改进

## 1. 明确的需求描述

### 1.1 核心目标
修复购物中心运营管理系统权限管控的P0优先级问题，确保系统安全性和权限实时性。

### 1.2 具体需求

#### 需求1: 修复SecurityConfig临时开放接口 (H1) ⚠️ 最高优先级
**当前问题**:
- SecurityConfig.java:115-120行临时开放了6个核心业务接口
- 所有请求绕过权限验证，系统处于无防护状态

**目标**:
- 移除临时开放的接口配置
- 只保留真正需要匿名访问的接口
- 确保所有业务接口需要认证和授权

#### 需求2: 实施JWT双Token刷新机制 (H2)
**当前问题**:
- Token固定有效期24小时
- refreshToken方法只是简单更新过期时间
- Token泄露后长时间有效，无法主动撤销

**目标**:
- 实施双Token机制（AccessToken + RefreshToken）
- AccessToken短期有效（2小时）
- RefreshToken长期有效（30天）
- RefreshToken存储在Redis，支持主动撤销
- 提供完善的/auth/refresh接口

#### 需求3: JWT权限实时性改进 (H3)
**当前问题**:
- 权限信息直接存储在JWT的claims中
- 权限变更后需等Token过期才生效

**目标**:
- JWT中只存储用户基础信息（userId、username）
- 权限信息从Redis实时查询
- 权限变更时清除缓存，立即生效
- 保持性能不降低

#### 需求4: 完善权限审计日志 (H4)
**当前问题**:
- 未记录权限验证失败事件
- 未记录权限配置变更历史
- 无法追踪权限滥用

**目标**:
- 创建权限审计日志表
- 记录权限验证失败事件
- 记录敏感操作
- 支持日志查询和导出
- 日志保留90天，定期归档

## 2. 技术实现方案

### 2.1 技术栈确认
- **Spring Boot**: 2.7.18
- **Spring Security**: 5.7.x (Spring Boot 2.7.18内置)
- **JWT**: io.jsonwebtoken 0.11.5
- **MySQL**: 8.0+ (支持JSON字段)
- **Redis**: 将启用spring-boot-starter-data-redis
- **MyBatis Plus**: 3.5.3.1

### 2.2 Redis集成方案

#### Redis配置
```yaml
spring:
  redis:
    host: localhost
    port: 6379
    password:
    database: 0
    timeout: 3000ms
    lettuce:
      pool:
        max-active: 8
        max-idle: 8
        min-idle: 0
        max-wait: -1ms
```

#### Redis Key设计
```
# RefreshToken存储
mall:auth:refresh_token:{userId} -> RefreshTokenInfo (30天过期)

# 用户权限缓存
mall:permission:user:{userId} -> List<String> (2小时过期)

# Token黑名单
mall:auth:blacklist:{token} -> 1 (过期时间=token剩余有效期)
```

### 2.3 数据库表设计

#### 表1: RefreshToken存储表（可选，Redis为主）
```sql
CREATE TABLE sys_refresh_token (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    refresh_token VARCHAR(500) NOT NULL COMMENT 'RefreshToken',
    device_info VARCHAR(500) COMMENT '设备信息',
    ip_address VARCHAR(128) COMMENT 'IP地址',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_refresh_token (refresh_token),
    INDEX idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RefreshToken存储表';
```

#### 表2: 权限审计日志表
```sql
CREATE TABLE sys_permission_audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT COMMENT '用户ID',
    username VARCHAR(50) COMMENT '用户名',
    action_type VARCHAR(20) NOT NULL COMMENT '操作类型：CHECK_FAIL/CONFIG_CHANGE/SENSITIVE_OP',
    resource_type VARCHAR(50) COMMENT '资源类型',
    operation_type VARCHAR(20) COMMENT '操作类型：VIEW/CREATE/UPDATE/DELETE',
    required_permission VARCHAR(200) COMMENT '需要的权限',
    request_uri VARCHAR(500) COMMENT '请求URI',
    request_method VARCHAR(10) COMMENT '请求方法',
    request_params TEXT COMMENT '请求参数（JSON）',
    request_ip VARCHAR(128) COMMENT '请求IP',
    user_agent VARCHAR(500) COMMENT 'User-Agent',
    error_message VARCHAR(1000) COMMENT '错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_user_id (user_id),
    INDEX idx_action_type (action_type),
    INDEX idx_create_time (create_time),
    INDEX idx_resource_type (resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限审计日志表';
```

### 2.4 JWT Token设计

#### AccessToken Payload（简化）
```json
{
  "userId": 1,
  "username": "admin",
  "exp": 1738579200
}
```
**注意**: 不再包含permissions、authorities、currentOrgPermissions

#### RefreshToken Payload
```json
{
  "userId": 1,
  "username": "admin",
  "tokenType": "refresh",
  "exp": 1741171200
}
```

### 2.5 登录接口返回值设计（向后兼容）

```java
@Data
public class LoginResponse {
    // 新增字段
    private String accessToken;      // 访问令牌（2小时）
    private String refreshToken;     // 刷新令牌（30天）
    private Long accessTokenExpireTime;  // AccessToken过期时间戳
    private Long refreshTokenExpireTime; // RefreshToken过期时间戳

    // 保持兼容的字段
    private String token;            // 兼容旧版本，返回accessToken的值
    private Long expiresIn;          // 兼容旧版本，返回accessToken有效期

    // 用户基础信息（保持不变）
    private Long userId;
    private String username;
    private String realname;
    private String email;
    private String avatar;
    // ... 其他字段
}
```

### 2.6 权限查询方案

#### 权限查询服务
```java
@Service
public class PermissionCacheService {

    @Cacheable(value = "mall:permission:user", key = "#userId", ttl = 7200)
    public List<String> getUserPermissions(Long userId) {
        // 从数据库查询最新权限
        return permissionMapper.selectUserPermissions(userId);
    }

    @CacheEvict(value = "mall:permission:user", key = "#userId")
    public void refreshUserPermissions(Long userId) {
        // 清除缓存，强制下次查询数据库
    }
}
```

#### 权限验证切面修改
```java
@Aspect
public class PermissionAspect {

    @Autowired
    private PermissionCacheService permissionCacheService;

    @Before("@annotation(requirePermission)")
    public void checkPermission(JoinPoint joinPoint, RequirePermission requirePermission) {
        Long userId = SecurityContextHolder.getCurrentUserId();

        // 从缓存/数据库获取最新权限
        List<String> permissions = permissionCacheService.getUserPermissions(userId);

        // 验证权限
        if (!hasPermission(permissions, requirePermission.value())) {
            // 记录审计日志
            auditLogService.logPermissionCheckFail(...);
            throw new BusinessException("权限不足");
        }
    }
}
```

## 3. 技术约束

### 3.1 环境约束
- **Redis**: 需要本地或远程Redis服务（开发环境可用Docker快速启动）
- **MySQL**: 8.0+，支持JSON字段
- **Java**: JDK 8
- **Spring Boot**: 2.7.18（已确认）

### 3.2 性能约束
- 权限查询响应时间 < 50ms（Redis缓存）
- 登录接口响应时间 < 500ms
- Token刷新接口响应时间 < 200ms
- 审计日志异步写入，不阻塞主流程

### 3.3 安全约束
- RefreshToken必须存储在HttpOnly Cookie或安全存储
- Token黑名单机制防止Token重放攻击
- 审计日志记录敏感字段脱敏
- 密码等敏感信息不记录到审计日志

## 4. 集成方案

### 4.1 与现有系统集成

#### 现有认证流程保持不变
- SecurityConfig基础配置保持
- JwtAuthenticationFilter保持
- 只修改SecurityConfig的接口白名单

#### 现有权限注解保持兼容
- @RequirePermission继续使用
- PermissionAspect增强，添加审计日志
- 权限查询从JWT改为Redis缓存

#### 现有登录接口向后兼容
- LoginResponse增加新字段
- 保持token、expiresIn字段，前端无需修改
- 新前端可使用accessToken、refreshToken

### 4.2 渐进式上线策略

#### 阶段1: 修复H1（1天）
- 修改SecurityConfig，移除临时开放接口
- 验证所有接口权限注解完整
- 测试验证

#### 阶段2: 启用Redis和双Token机制（3-4天）
- 启用Redis配置
- 实施双Token机制
- 修改登录接口
- 添加refresh接口
- 测试验证

#### 阶段3: 权限实时性改进（2-3天）
- 实施PermissionCacheService
- 修改PermissionAspect
- 修改JwtUtil，简化JWT Payload
- 测试权限变更实时生效

#### 阶段4: 权限审计日志（2-3天）
- 创建审计日志表
- 实施AuditLogService
- 在PermissionAspect中添加日志记录
- 提供日志查询接口

## 5. 任务边界

### 5.1 包含范围
✅ H1: SecurityConfig修复
✅ H2: JWT双Token刷新机制
✅ H3: JWT权限实时性改进
✅ H4: 权限审计日志
✅ Redis集成和配置
✅ 数据库表创建
✅ 核心服务实现
✅ 单元测试
✅ 集成测试

### 5.2 不包含范围
❌ P1、P2优先级问题（后续迭代）
❌ 前端界面开发
❌ 权限管理界面
❌ 审计日志查询界面
❌ 性能压测
❌ 多租户隔离
❌ 权限矩阵架构重构

## 6. 验收标准

### 6.1 功能验收

#### H1验收标准
- [ ] SecurityConfig中临时开放的接口已全部移除
- [ ] 未授权访问核心接口返回401
- [ ] 带有效Token访问接口根据权限返回200或403
- [ ] 所有业务接口都有权限注解或明确放行

#### H2验收标准
- [ ] 登录接口返回accessToken和refreshToken
- [ ] accessToken有效期2小时
- [ ] refreshToken有效期30天
- [ ] /auth/refresh接口可用refreshToken换取新accessToken
- [ ] refreshToken存储在Redis，可查询和撤销
- [ ] accessToken过期后，使用refreshToken可成功刷新
- [ ] refreshToken过期后，需要重新登录

#### H3验收标准
- [ ] JWT Payload不再包含permissions字段
- [ ] 权限信息从Redis查询
- [ ] 管理员修改用户权限后，立即生效（无需等Token过期）
- [ ] 权限查询性能 < 50ms（Redis缓存命中）
- [ ] 缓存失效后，从数据库查询并重建缓存

#### H4验收标准
- [ ] sys_permission_audit_log表创建成功
- [ ] 权限验证失败时，记录审计日志
- [ ] 日志包含：用户信息、请求信息、权限要求、失败原因
- [ ] 审计日志异步写入，不阻塞主流程
- [ ] 提供审计日志查询接口

### 6.2 性能验收
- [ ] 登录接口响应时间 < 500ms
- [ ] Token刷新接口响应时间 < 200ms
- [ ] 权限查询响应时间 < 50ms（Redis缓存）
- [ ] 审计日志写入不阻塞主流程

### 6.3 安全验收
- [ ] 所有核心接口需要认证
- [ ] RefreshToken无法用于直接访问业务接口
- [ ] Token撤销后立即失效
- [ ] 审计日志记录完整，可追溯

### 6.4 兼容性验收
- [ ] 现有前端无需修改可继续使用
- [ ] 新前端可使用双Token机制
- [ ] 权限注解无需修改
- [ ] 现有业务逻辑无需修改

## 7. 风险评估

### 7.1 技术风险

#### 风险1: Redis不可用导致服务中断
**缓解措施**:
- Redis连接池配置合理超时时间
- Redis异常时降级到数据库查询（性能下降但不中断）
- 监控Redis健康状态

#### 风险2: 权限缓存与数据库不一致
**缓解措施**:
- 权限变更时主动清除缓存
- 缓存TTL设置合理（2小时）
- 提供手动刷新接口

#### 风险3: RefreshToken泄露
**缓解措施**:
- RefreshToken存储在HttpOnly Cookie
- 支持主动撤销RefreshToken
- 记录RefreshToken使用日志
- 异常使用模式告警

### 7.2 业务风险

#### 风险1: Token有效期缩短导致用户体验下降
**缓解措施**:
- AccessToken 2小时足够日常使用
- RefreshToken 30天无感刷新
- 前端自动刷新Token机制

#### 风险2: 审计日志数据量大
**缓解措施**:
- 只记录关键事件（失败、敏感操作）
- 90天后定期归档或删除
- 日志表分区（按月）
- 异步写入，不影响性能

## 8. 关键决策记录

| 决策点 | 选项 | 最终决策 | 理由 |
|--------|------|----------|------|
| Redis启用 | 启用/暂不启用 | **启用Redis** | 完整实现双Token和权限缓存，生产级方案 |
| AccessToken有效期 | 30分钟/2小时/4小时 | **2小时** | 平衡安全性和用户体验 |
| RefreshToken有效期 | 7天/30天/90天 | **30天** | 平衡安全性和便利性 |
| 审计日志保留期 | 30天/90天/1年 | **90天** | 满足一般审计需求 |
| 权限缓存策略 | Redis/内存/混合 | **Redis** | 保证权限实时性，支持分布式 |

## 9. 后续行动

### 9.1 立即启动（本次实施）
1. ✅ 确认Redis启用和配置
2. ✅ 创建数据库表结构
3. ✅ 实施H1-H4问题修复
4. ✅ 编写单元测试和集成测试
5. ✅ 文档更新

### 9.2 后续迭代（P1-P3）
- P1优先级: M3权限查询性能优化、M4 SQL注入防护
- P2优先级: M1权限架构统一、M2菜单权限分离
- P3优先级: 代码质量和用户体验优化

---

**文档版本**: v1.0
**创建时间**: 2026-02-02
**确认时间**: 2026-02-02
**确认人**: 用户已确认关键决策
**状态**: ✅ 已达成共识，可进入架构阶段
