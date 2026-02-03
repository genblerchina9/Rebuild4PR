# 架构设计文档 - 功能菜单和用户权限管控系统改进

## 1. 整体架构图

```mermaid
graph TB
    subgraph "客户端层"
        A[前端应用]
    end

    subgraph "接入层"
        B[AuthController]
        C[业务Controller]
    end

    subgraph "安全层"
        D[SecurityFilterChain]
        E[JwtAuthenticationFilter]
        F[PermissionAspect]
    end

    subgraph "服务层"
        G[LoginService]
        H[RefreshTokenService]
        I[PermissionCacheService]
        J[AuditLogService]
        K[业务Service]
    end

    subgraph "缓存层"
        L[Redis]
        L1[RefreshToken存储]
        L2[权限缓存]
        L3[Token黑名单]
    end

    subgraph "数据层"
        M[(MySQL)]
        M1[(sys_user)]
        M2[(sys_role_menu)]
        M3[(sys_permission_matrix)]
        M4[(sys_refresh_token)]
        M5[(sys_permission_audit_log)]
    end

    A -->|登录请求| B
    A -->|业务请求| C
    B --> D
    C --> D
    D --> E
    E -->|Token验证| G
    C --> F
    F -->|权限验证| I
    F -->|失败日志| J
    G --> H
    G --> I
    H --> L1
    I --> L2
    E --> L3
    J --> M5
    G --> M1
    I --> M2
    I --> M3
    H --> M4

    style D fill:#f9f,stroke:#333,stroke-width:2px
    style E fill:#f9f,stroke:#333,stroke-width:2px
    style F fill:#f9f,stroke:#333,stroke-width:2px
    style L fill:#bbf,stroke:#333,stroke-width:2px
```

## 2. 分层设计

### 2.1 接入层

#### AuthController（认证控制器）
**职责**: 处理认证相关的HTTP请求
**接口**:
```java
POST /api/auth/login           - 用户登录
POST /api/auth/logout          - 用户登出
POST /api/auth/refresh         - 刷新AccessToken
GET  /api/auth/validate        - 验证Token有效性
GET  /api/auth/user-info       - 获取当前用户信息
```

#### 业务Controller
**职责**: 处理业务请求
**权限验证**: 通过@RequirePermission注解声明所需权限

### 2.2 安全层

#### SecurityFilterChain（安全过滤器链）
**职责**: 定义哪些接口需要认证，哪些可以匿名访问
**配置**:
```java
.requestMatchers(
    "/api/auth/**",              // 认证接口
    "/api/public/**",            // 公开接口
    "/health"                    // 健康检查
).permitAll()
.anyRequest().authenticated()
```

#### JwtAuthenticationFilter（JWT认证过滤器）
**职责**: 从请求头中提取Token，验证Token有效性
**流程**:
```mermaid
sequenceDiagram
    participant Client
    participant Filter as JwtAuthenticationFilter
    participant JwtUtil
    participant Redis
    participant SecurityContext

    Client->>Filter: 请求（带Token）
    Filter->>JwtUtil: 提取Token
    JwtUtil-->>Filter: Token
    Filter->>JwtUtil: 验证Token签名和过期
    JwtUtil-->>Filter: 验证通过
    Filter->>Redis: 检查黑名单
    Redis-->>Filter: 不在黑名单
    Filter->>SecurityContext: 设置认证信息
    Filter-->>Client: 继续处理请求
```

#### PermissionAspect（权限验证切面）
**职责**: 在方法执行前验证用户权限
**流程**:
```mermaid
sequenceDiagram
    participant Controller
    participant Aspect as PermissionAspect
    participant Cache as PermissionCacheService
    participant Redis
    participant DB
    participant Audit as AuditLogService

    Controller->>Aspect: 调用方法（带@RequirePermission）
    Aspect->>Aspect: 获取当前用户ID
    Aspect->>Cache: 查询用户权限
    Cache->>Redis: 查询缓存
    alt 缓存命中
        Redis-->>Cache: 返回权限列表
    else 缓存未命中
        Cache->>DB: 查询数据库
        DB-->>Cache: 返回权限列表
        Cache->>Redis: 更新缓存
    end
    Cache-->>Aspect: 权限列表
    Aspect->>Aspect: 验证权限
    alt 权限不足
        Aspect->>Audit: 记录失败日志
        Aspect-->>Controller: 抛出权限异常
    else 权限充足
        Aspect-->>Controller: 继续执行
    end
```

### 2.3 服务层

#### LoginService（登录服务）
**职责**: 处理用户登录逻辑
**方法**:
```java
LoginResponse login(LoginRequest request)
void logout()
LoginResponse getUserInfo(String username)
```

**登录流程**:
```mermaid
sequenceDiagram
    participant Client
    participant LoginService
    participant UserMapper
    participant JwtUtil
    participant RefreshTokenService
    participant Redis

    Client->>LoginService: login(username, password)
    LoginService->>UserMapper: 查询用户
    UserMapper-->>LoginService: 用户信息
    LoginService->>LoginService: 验证密码
    LoginService->>JwtUtil: 生成AccessToken（2小时）
    JwtUtil-->>LoginService: AccessToken
    LoginService->>RefreshTokenService: 生成RefreshToken（30天）
    RefreshTokenService->>Redis: 存储RefreshToken
    RefreshTokenService-->>LoginService: RefreshToken
    LoginService-->>Client: LoginResponse（双Token）
```

#### RefreshTokenService（刷新令牌服务）
**职责**: 管理RefreshToken生命周期
**方法**:
```java
String generateRefreshToken(Long userId, String deviceInfo, String ip)
boolean validateRefreshToken(String refreshToken)
void revokeRefreshToken(String refreshToken)
void revokeUserAllRefreshTokens(Long userId)
```

**RefreshToken数据结构**:
```java
@Data
public class RefreshTokenInfo {
    private Long userId;
    private String username;
    private String refreshToken;
    private String deviceInfo;
    private String ipAddress;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
}
```

#### PermissionCacheService（权限缓存服务）
**职责**: 管理用户权限缓存
**方法**:
```java
List<String> getUserPermissions(Long userId)
void refreshUserPermissions(Long userId)
void refreshRolePermissions(Long roleId)
void clearAllPermissionsCache()
```

**缓存策略**:
- **Key**: `mall:permission:user:{userId}`
- **TTL**: 7200秒（2小时）
- **数据结构**: List<String>（权限字符串列表）

#### AuditLogService（审计日志服务）
**职责**: 记录权限审计日志
**方法**:
```java
void logPermissionCheckFail(AuditLogDTO dto)
void logPermissionConfigChange(AuditLogDTO dto)
void logSensitiveOperation(AuditLogDTO dto)
List<AuditLog> queryAuditLogs(AuditLogQuery query)
```

**异步写入**:
```java
@Async("auditLogExecutor")
public void logPermissionCheckFail(AuditLogDTO dto) {
    // 异步写入数据库，不阻塞主流程
}
```

### 2.4 缓存层（Redis）

#### Redis数据结构设计

| Key模式 | 数据类型 | TTL | 说明 |
|---------|----------|-----|------|
| `mall:auth:refresh_token:{userId}` | Hash | 30天 | RefreshToken信息 |
| `mall:permission:user:{userId}` | List | 2小时 | 用户权限列表 |
| `mall:auth:blacklist:{token}` | String | 动态 | Token黑名单（过期时间=Token剩余有效期） |

#### Redis操作封装
```java
@Service
public class RedisService {
    @Autowired
    private StringRedisTemplate redisTemplate;

    // RefreshToken操作
    public void saveRefreshToken(Long userId, RefreshTokenInfo info, Duration ttl)
    public RefreshTokenInfo getRefreshToken(Long userId)
    public void deleteRefreshToken(Long userId)

    // 权限缓存操作
    public void cacheUserPermissions(Long userId, List<String> permissions, Duration ttl)
    public List<String> getUserPermissions(Long userId)
    public void deleteUserPermissions(Long userId)

    // Token黑名单操作
    public void addToBlacklist(String token, Duration ttl)
    public boolean isInBlacklist(String token)
}
```

### 2.5 数据层

#### 表结构设计

##### sys_refresh_token（RefreshToken存储表）
```sql
CREATE TABLE sys_refresh_token (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    refresh_token VARCHAR(500) NOT NULL COMMENT 'RefreshToken',
    device_info VARCHAR(500) COMMENT '设备信息',
    ip_address VARCHAR(128) COMMENT 'IP地址',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE INDEX uniq_user_id (user_id),
    INDEX idx_refresh_token (refresh_token),
    INDEX idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RefreshToken存储表';
```

##### sys_permission_audit_log（权限审计日志表）
```sql
CREATE TABLE sys_permission_audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT COMMENT '用户ID',
    username VARCHAR(50) COMMENT '用户名',
    action_type VARCHAR(20) NOT NULL COMMENT '操作类型',
    resource_type VARCHAR(50) COMMENT '资源类型',
    operation_type VARCHAR(20) COMMENT '操作类型',
    required_permission VARCHAR(200) COMMENT '需要的权限',
    request_uri VARCHAR(500) COMMENT '请求URI',
    request_method VARCHAR(10) COMMENT '请求方法',
    request_params TEXT COMMENT '请求参数',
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

## 3. 核心组件设计

### 3.1 JWT工具类重构（JwtUtil）

#### 修改前后对比

**修改前**（存储权限）:
```java
public String generateToken(String username, Long userId,
                           List<String> roles, List<String> permissions) {
    claims.put("authorities", roles);
    claims.put("permissions", permissions);  // ❌ 权限存在JWT中
    // ...
}
```

**修改后**（不存储权限）:
```java
public String generateAccessToken(String username, Long userId) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("userId", userId);
    claims.put("username", username);
    // ✅ 不再存储权限
    return generateToken(claims, accessTokenExpiration);
}

public String generateRefreshToken(String username, Long userId) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("userId", userId);
    claims.put("username", username);
    claims.put("tokenType", "refresh");
    return generateToken(claims, refreshTokenExpiration);
}
```

### 3.2 SecurityConfig重构

#### 修改前后对比

**修改前**（临时开放大量接口）:
```java
.requestMatchers(
    new AntPathRequestMatcher("/asset/**"),     // ❌ 临时开放
    new AntPathRequestMatcher("/menu/**"),      // ❌ 临时开放
    new AntPathRequestMatcher("/user/**"),      // ❌ 临时开放
    // ...
).permitAll()
```

**修改后**（只允许必要接口）:
```java
.requestMatchers(
    new AntPathRequestMatcher("/api/auth/**"),     // ✅ 认证接口
    new AntPathRequestMatcher("/api/public/**"),   // ✅ 公开接口
    new AntPathRequestMatcher("/health"),          // ✅ 健康检查
    new AntPathRequestMatcher("/actuator/**"),     // ✅ 监控
    new AntPathRequestMatcher("/error")            // ✅ 错误页面
).permitAll()
.anyRequest().authenticated()
```

### 3.3 PermissionAspect增强

#### 增加审计日志

```java
@Aspect
@Component
@Slf4j
public class PermissionAspect {

    @Autowired
    private PermissionCacheService permissionCacheService;

    @Autowired
    private AuditLogService auditLogService;

    @Before("@annotation(requirePermission)")
    public void checkPermission(JoinPoint joinPoint, RequirePermission requirePermission) {
        // 获取当前用户
        Long userId = SecurityUtils.getCurrentUserId();
        String username = SecurityUtils.getCurrentUsername();

        // 从缓存获取权限
        List<String> permissions = permissionCacheService.getUserPermissions(userId);

        // 验证权限
        String requiredPermission = requirePermission.value();
        if (!hasPermission(permissions, requiredPermission)) {
            // ✅ 记录审计日志
            auditLogService.logPermissionCheckFail(
                AuditLogDTO.builder()
                    .userId(userId)
                    .username(username)
                    .actionType("CHECK_FAIL")
                    .requiredPermission(requiredPermission)
                    .requestUri(getRequestUri())
                    .requestMethod(getRequestMethod())
                    .requestIp(getRequestIp())
                    .errorMessage("权限不足")
                    .build()
            );

            throw BusinessException.forbidden("权限不足: " + requiredPermission);
        }
    }
}
```

### 3.4 LoginService重构

#### 修改登录逻辑

```java
@Service
public class LoginServiceImpl implements ILoginService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Override
    public LoginResponse login(LoginRequest request) {
        // 1. 验证用户名密码
        SysUser user = validateCredentials(request);

        // 2. 生成双Token
        String accessToken = jwtUtil.generateAccessToken(
            user.getUsername(), user.getId()
        );
        String refreshToken = refreshTokenService.generateRefreshToken(
            user.getId(), request.getDeviceInfo(), request.getIp()
        );

        // 3. 构建响应（向后兼容）
        LoginResponse response = new LoginResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setToken(accessToken);  // 兼容旧版本
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        // ... 其他用户信息

        return response;
    }
}
```

## 4. 接口契约定义

### 4.1 登录接口

#### 请求
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password",
  "deviceInfo": "Chrome/Windows",
  "ip": "192.168.1.100"
}
```

#### 响应
```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
    "refreshToken": "eyJhbGciOiJIUzUxMiJ9...",
    "token": "eyJhbGciOiJIUzUxMiJ9...",  // 兼容字段=accessToken
    "userId": 1,
    "username": "admin",
    "realname": "管理员",
    "accessTokenExpireTime": 1738579200,
    "refreshTokenExpireTime": 1741171200,
    "expiresIn": 7200  // 兼容字段=accessToken有效期（秒）
  }
}
```

### 4.2 刷新Token接口

#### 请求
```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "eyJhbGciOiJIUzUxMiJ9..."
}
```

#### 响应
```json
{
  "code": 200,
  "message": "Token刷新成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzUxMiJ9...",
    "accessTokenExpireTime": 1738586400,
    "expiresIn": 7200
  }
}
```

### 4.3 登出接口

#### 请求
```http
POST /api/auth/logout
Authorization: Bearer <accessToken>
```

#### 响应
```json
{
  "code": 200,
  "message": "登出成功"
}
```

**处理逻辑**:
1. 将AccessToken加入黑名单（TTL=Token剩余有效期）
2. 删除用户的RefreshToken
3. 清除用户权限缓存

### 4.4 权限验证（内部流程）

#### 权限注解使用
```java
@RestController
@RequestMapping("/api/user")
public class UserController {

    @GetMapping("/list")
    @RequirePermission("system:user:list")
    public Result<List<User>> list() {
        // ...
    }

    @PostMapping("/create")
    @RequirePermission("system:user:create")
    public Result<Void> create(@RequestBody UserDTO dto) {
        // ...
    }
}
```

## 5. 数据流向图

### 5.1 登录流程

```mermaid
sequenceDiagram
    participant C as 客户端
    participant AC as AuthController
    participant LS as LoginService
    participant UM as UserMapper
    participant JU as JwtUtil
    participant RTS as RefreshTokenService
    participant Redis

    C->>AC: POST /auth/login
    AC->>LS: login(request)
    LS->>UM: selectByUsername()
    UM-->>LS: SysUser
    LS->>LS: 验证密码
    LS->>JU: generateAccessToken()
    JU-->>LS: accessToken
    LS->>RTS: generateRefreshToken()
    RTS->>Redis: SETEX refresh_token
    RTS-->>LS: refreshToken
    LS-->>AC: LoginResponse
    AC-->>C: 返回双Token
```

### 5.2 刷新Token流程

```mermaid
sequenceDiagram
    participant C as 客户端
    participant AC as AuthController
    participant RTS as RefreshTokenService
    participant Redis
    participant JU as JwtUtil

    C->>AC: POST /auth/refresh + refreshToken
    AC->>RTS: refreshAccessToken()
    RTS->>JU: validateToken(refreshToken)
    JU-->>RTS: 验证通过
    RTS->>Redis: GET refresh_token
    Redis-->>RTS: RefreshTokenInfo
    RTS->>RTS: 检查是否过期
    RTS->>JU: generateAccessToken()
    JU-->>RTS: newAccessToken
    RTS-->>AC: RefreshResponse
    AC-->>C: 返回新AccessToken
```

### 5.3 权限验证流程

```mermaid
sequenceDiagram
    participant C as 客户端
    participant Ctrl as Controller
    participant Aspect as PermissionAspect
    participant Cache as PermissionCacheService
    participant Redis
    participant Mapper
    participant Audit as AuditLogService

    C->>Ctrl: 业务请求
    Ctrl->>Aspect: @RequirePermission
    Aspect->>Cache: getUserPermissions(userId)
    Cache->>Redis: GET permission:{userId}
    alt 缓存命中
        Redis-->>Cache: 权限列表
    else 缓存未命中
        Cache->>Mapper: selectUserPermissions(userId)
        Mapper-->>Cache: 权限列表
        Cache->>Redis: SETEX permission:{userId}
    end
    Cache-->>Aspect: 权限列表
    Aspect->>Aspect: 验证权限
    alt 权限不足
        Aspect->>Audit: logPermissionCheckFail()
        Audit-->>Aspect: 异步记录
        Aspect-->>Ctrl: 抛出权限异常
        Ctrl-->>C: 403 Forbidden
    else 权限充足
        Aspect-->>Ctrl: 继续执行
        Ctrl-->>C: 200 OK
    end
```

## 6. 异常处理策略

### 6.1 认证异常

| 异常类型 | HTTP状态码 | 错误码 | 说明 |
|---------|-----------|-------|------|
| Token不存在 | 401 | 40101 | 请求头中没有Authorization |
| Token格式错误 | 401 | 40102 | Token格式不正确 |
| Token签名错误 | 401 | 40103 | Token签名验证失败 |
| Token已过期 | 401 | 40104 | AccessToken已过期，需刷新 |
| Token已撤销 | 401 | 40105 | Token在黑名单中 |
| RefreshToken无效 | 401 | 40106 | RefreshToken不存在或已过期 |

### 6.2 授权异常

| 异常类型 | HTTP状态码 | 错误码 | 说明 |
|---------|-----------|-------|------|
| 权限不足 | 403 | 40301 | 用户没有所需权限 |
| 角色不足 | 403 | 40302 | 用户没有所需角色 |
| 资源访问受限 | 403 | 40303 | 数据权限限制 |

### 6.3 异常处理器

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        return Result.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Result<?> handleAccessDeniedException(AccessDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return Result.error(403, "权限不足");
    }

    @ExceptionHandler(AuthenticationException.class)
    public Result<?> handleAuthenticationException(AuthenticationException e) {
        log.warn("认证失败: {}", e.getMessage());
        return Result.error(401, "未授权访问");
    }
}
```

## 7. 配置管理

### 7.1 application.yml配置

```yaml
spring:
  # Redis配置（新增）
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

# JWT配置（修改）
jwt:
  secret: mallManageSystemSecretKeyForJWT2025ThisIsASecureKeyLongEnoughForHMACSHA256AndHMACSHA512Algorithm
  # AccessToken有效期（秒）
  access-token-expiration: 7200       # 2小时
  # RefreshToken有效期（秒）
  refresh-token-expiration: 2592000   # 30天
  header: Authorization
  prefix: "Bearer "

# 审计日志配置（新增）
audit:
  # 审计日志保留天数
  log-retention-days: 90
  # 是否记录请求参数
  log-request-params: true
  # 是否记录响应数据
  log-response-data: false
  # 异步线程池配置
  async-executor:
    core-pool-size: 2
    max-pool-size: 5
    queue-capacity: 100
```

### 7.2 线程池配置

```java
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean("auditLogExecutor")
    public Executor auditLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("audit-log-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
```

## 8. 监控和告警

### 8.1 关键指标

| 指标 | 类型 | 阈值 | 说明 |
|------|------|------|------|
| 登录成功率 | Counter | >95% | 监控登录失败率 |
| Token刷新成功率 | Counter | >98% | 监控刷新失败率 |
| 权限验证失败次数 | Counter | <100/min | 异常攀升告警 |
| Redis连接异常 | Counter | 0 | 立即告警 |
| 审计日志写入延迟 | Histogram | <100ms | 性能监控 |

### 8.2 健康检查

```java
@Component
public class AuthHealthIndicator implements HealthIndicator {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public Health health() {
        try {
            // 检查Redis连接
            redisTemplate.opsForValue().get("health:check");
            return Health.up()
                .withDetail("redis", "UP")
                .build();
        } catch (Exception e) {
            return Health.down()
                .withDetail("redis", "DOWN")
                .withDetail("error", e.getMessage())
                .build();
        }
    }
}
```

## 9. 总结

### 9.1 架构优势
1. **分层清晰**: 接入层、安全层、服务层、缓存层、数据层职责明确
2. **高性能**: Redis缓存减少数据库查询，异步日志不阻塞主流程
3. **高安全**: 双Token机制、权限实时性、审计日志完善
4. **易扩展**: 服务层解耦，易于添加新功能
5. **易维护**: 接口清晰，文档完善，代码可读性高

### 9.2 技术亮点
1. **双Token机制**: AccessToken短期有效，RefreshToken长期有效且可撤销
2. **权限实时性**: JWT不存储权限，从Redis实时查询，权限变更立即生效
3. **审计日志**: 异步记录，完整追踪，满足合规要求
4. **向后兼容**: 保持现有接口契约，前端无需修改

### 9.3 风险缓解
1. **Redis降级**: Redis异常时降级到数据库查询
2. **缓存一致性**: 权限变更主动清除缓存
3. **性能优化**: 缓存TTL合理，异步处理不阻塞
4. **安全加固**: Token黑名单、RefreshToken撤销、审计日志

---

**文档版本**: v1.0
**创建时间**: 2026-02-02
**审核状态**: ✅ 设计完成，可进入原子化阶段
