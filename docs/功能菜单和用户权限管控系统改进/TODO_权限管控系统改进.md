# TODO清单 - 功能菜单和用户权限管控系统改进

## ⚠️ 必须执行的操作

### 1. 执行数据库脚本 🔴 最高优先级

**操作**: 创建RefreshToken和审计日志表

**步骤**:
```bash
# 1. 连接到数据库
mysql -h 101.43.23.158 -P 15000 -u SYSTEM -palayadata123 mall_manage_system

# 2. 执行脚本
source D:/Rebuild4PR/database/sql/permission_security_enhancement.sql

# 或者直接执行
mysql -h 101.43.23.158 -P 15000 -u SYSTEM -palayadata123 mall_manage_system < D:/Rebuild4PR/database/sql/permission_security_enhancement.sql
```

**验证**:
```sql
-- 验证表是否创建成功
SHOW TABLES LIKE 'sys_%token%';
SHOW TABLES LIKE 'sys_%audit%';

-- 查看表结构
DESC sys_refresh_token;
DESC sys_permission_audit_log;
```

**预期结果**:
- sys_refresh_token表已创建
- sys_permission_audit_log表已创建
- 所有索引已创建

---

### 2. 验证Redis连接 🔴 最高优先级

**操作**: 确认Redis服务可用

**步骤**:
```bash
# 测试Redis连接
redis-cli -h 124.222.222.13 -p 6379 -a Alayadata

# 执行ping命令
ping
# 预期输出: PONG

# 测试写入
set test:key test:value
get test:key
# 预期输出: test:value

# 清理测试数据
del test:key
exit
```

**如果连接失败**:
- 检查Redis服务是否启动
- 检查防火墙设置
- 检查密码是否正确
- 检查application.yml中的Redis配置

---

### 3. 编译和重启后端服务 🔴 必须执行

**操作**: 重新编译并启动后端

**步骤**:
```bash
cd D:/Rebuild4PR/backend

# Maven编译
mvn clean package -DskipTests

# 启动服务
java -jar target/mall-manage-system-1.0.0.jar

# 或者使用IDE重启
```

**验证服务启动**:
```bash
# 检查健康状态
curl http://localhost:8092/api/health

# 检查Redis连接
curl http://localhost:8092/api/actuator/health
```

**常见问题**:
- 如果编译失败，检查JDK版本（需要JDK 8）
- 如果Redis连接失败，检查上一步Redis配置
- 如果端口占用，检查8092端口是否被占用

---

### 4. 验证SecurityConfig修复 🔴 安全验证

**操作**: 确认安全漏洞已修复

**测试步骤**:
```bash
# 1. 测试未授权访问核心接口（应该返回401）
curl http://localhost:8092/api/user/list
# 预期: {"code":401,"message":"未授权访问"}

curl http://localhost:8092/api/role/list
# 预期: {"code":401,"message":"未授权访问"}

curl http://localhost:8092/api/asset/list
# 预期: {"code":401,"message":"未授权访问"}

# 2. 测试认证接口（应该可访问）
curl -X POST http://localhost:8092/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Mall@2024","orgId":1}'
# 预期: 返回登录响应
```

**如果未授权访问返回200**:
⚠️ 说明SecurityConfig修复未生效，请检查：
- SecurityConfig.java是否已正确修改
- 后端服务是否已重启
- Spring Security配置是否正确加载

---

## 🔧 可选配置

### 5. 配置定期清理任务 (可选)

**操作**: 自动清理90天前的审计日志

**步骤**:
```sql
-- 连接数据库
mysql -h 101.43.23.158 -P 15000 -u SYSTEM -palayadata123 mall_manage_system

-- 创建定时任务
CREATE EVENT IF NOT EXISTS clean_old_audit_logs
ON SCHEDULE EVERY 1 DAY
STARTS CURRENT_TIMESTAMP + INTERVAL 1 DAY
DO CALL sp_clean_old_audit_logs();

-- 启用事件调度器
SET GLOBAL event_scheduler = ON;

-- 查看定时任务
SHOW EVENTS;
```

---

### 6. 监控和告警配置 (可选)

**建议配置的监控指标**:

1. **Redis连接异常告警**
   - 指标: Redis连接失败次数
   - 阈值: >5次/分钟
   - 处理: 检查Redis服务和网络

2. **权限验证失败率告警**
   - 指标: 权限验证失败次数
   - 阈值: >100次/分钟
   - 处理: 可能是攻击或权限配置错误

3. **RefreshToken异常使用告警**
   - 指标: RefreshToken验证失败次数
   - 阈值: >50次/分钟
   - 处理: 可能是Token泄露或攻击

---

## ✅ 功能验证测试

### 7. 双Token机制完整测试

**测试场景**: 登录 -> 访问 -> 刷新 -> 登出

```bash
# 1. 登录获取双Token
RESPONSE=$(curl -s -X POST http://localhost:8092/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Mall@2024","orgId":1}')

echo $RESPONSE | jq '.'

# 提取Token
ACCESS_TOKEN=$(echo $RESPONSE | jq -r '.data.accessToken')
REFRESH_TOKEN=$(echo $RESPONSE | jq -r '.data.refreshToken')

echo "AccessToken: $ACCESS_TOKEN"
echo "RefreshToken: $REFRESH_TOKEN"

# 2. 使用AccessToken访问接口
curl -H "Authorization: Bearer $ACCESS_TOKEN" \
  http://localhost:8092/api/user/list

# 3. 使用RefreshToken刷新AccessToken
NEW_TOKEN=$(curl -s -X POST http://localhost:8092/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d "{\"refreshToken\":\"$REFRESH_TOKEN\"}" | jq -r '.data.accessToken')

echo "New AccessToken: $NEW_TOKEN"

# 4. 使用新Token访问接口
curl -H "Authorization: Bearer $NEW_TOKEN" \
  http://localhost:8092/api/user/list

# 5. 登出
curl -X POST -H "Authorization: Bearer $NEW_TOKEN" \
  http://localhost:8092/api/auth/logout

# 6. 登出后再次访问（应该失败）
curl -H "Authorization: Bearer $NEW_TOKEN" \
  http://localhost:8092/api/user/list
# 预期: 401未授权
```

---

### 8. 权限实时性测试

**测试场景**: 权限变更立即生效

**步骤**:
```bash
# 1. 用户登录
curl -X POST http://localhost:8092/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"password","orgId":1}'

# 2. 使用Token访问有权限的接口（成功）
curl -H "Authorization: Bearer <token>" \
  http://localhost:8092/api/user/list
# 预期: 200 OK

# 3. 管理员修改testuser的权限（移除user:list权限）
# 可通过管理界面或API操作

# 4. 清除权限缓存（模拟权限变更）
redis-cli -h 124.222.222.13 -p 6379 -a Alayadata
DEL mall:permission:user:<userId>
exit

# 5. testuser立即再次访问（无需等待Token过期）
curl -H "Authorization: Bearer <token>" \
  http://localhost:8092/api/user/list
# 预期: 403 Forbidden（权限不足）
```

---

### 9. 审计日志验证

**查询审计日志**:
```sql
-- 查询最近的权限验证失败日志
SELECT
    username,
    action_type,
    required_permission,
    request_uri,
    request_ip,
    error_message,
    create_time
FROM sys_permission_audit_log
WHERE action_type = 'CHECK_FAIL'
ORDER BY create_time DESC
LIMIT 10;

-- 查询特定用户的审计日志
SELECT * FROM sys_permission_audit_log
WHERE username = 'admin'
ORDER BY create_time DESC
LIMIT 20;

-- 统计每天的权限验证失败次数
SELECT
    DATE(create_time) as date,
    COUNT(*) as fail_count
FROM sys_permission_audit_log
WHERE action_type = 'CHECK_FAIL'
GROUP BY DATE(create_time)
ORDER BY date DESC;
```

---

## 📋 完成检查清单

请在完成每项操作后打勾 ☑️：

### 必须完成
- [ ] 1. 执行数据库脚本（sys_refresh_token和sys_permission_audit_log表）
- [ ] 2. 验证Redis连接成功
- [ ] 3. 重新编译并启动后端服务
- [ ] 4. 验证SecurityConfig修复生效（未授权访问返回401）
- [ ] 5. 测试双Token登录流程
- [ ] 6. 测试Token刷新功能
- [ ] 7. 验证审计日志记录

### 建议完成
- [ ] 8. 配置定期清理审计日志任务
- [ ] 9. 配置监控告警
- [ ] 10. 执行完整的功能测试
- [ ] 11. 在测试环境验证所有功能
- [ ] 12. 准备生产环境部署计划

---

## 🚨 故障排查

### 问题1: Redis连接失败

**症状**: 服务启动失败，日志显示Redis连接错误

**解决方案**:
```bash
# 1. 检查Redis服务是否运行
redis-cli -h 124.222.222.13 -p 6379 -a Alayadata ping

# 2. 检查防火墙规则
# 3. 检查application.yml中的Redis配置
# 4. 临时禁用Redis（不推荐）：
#    spring.cache.type: simple
```

---

### 问题2: 数据库表不存在

**症状**: 启动时报错"Table doesn't exist"

**解决方案**:
```bash
# 重新执行数据库脚本
mysql -h 101.43.23.158 -P 15000 -u SYSTEM -palayadata123 mall_manage_system < D:/Rebuild4PR/database/sql/permission_security_enhancement.sql

# 验证表是否存在
mysql -h 101.43.23.158 -P 15000 -u SYSTEM -palayadata123 -e "SHOW TABLES LIKE 'sys_%';" mall_manage_system
```

---

### 问题3: Token刷新失败

**症状**: /auth/refresh返回"RefreshToken无效"

**可能原因**:
1. RefreshToken已过期（30天）
2. RefreshToken已被撤销
3. Redis中没有该Token

**排查**:
```bash
# 检查Redis中的RefreshToken
redis-cli -h 124.222.222.13 -p 6379 -a Alayadata
KEYS mall:auth:refresh_token:*
GET mall:auth:refresh_token:<userId>

# 检查数据库
SELECT * FROM sys_refresh_token WHERE user_id = <userId>;
```

---

### 问题4: 权限验证总是失败

**症状**: 所有接口都返回"权限不足"

**可能原因**:
1. PermissionCacheService未正确查询权限
2. 用户角色或权限配置不正确
3. Redis缓存问题

**排查**:
```bash
# 1. 检查用户权限配置
SELECT
    u.username,
    r.role_name,
    m.perms
FROM sys_user u
LEFT JOIN sys_user_role ur ON u.id = ur.user_id
LEFT JOIN sys_role r ON ur.role_id = r.id
LEFT JOIN sys_role_menu rm ON r.id = rm.role_id
LEFT JOIN sys_menu m ON rm.menu_id = m.id
WHERE u.username = 'admin';

# 2. 清除权限缓存重试
redis-cli -h 124.222.222.13 -p 6379 -a Alayadata
DEL mall:permission:user:*
```

---

## 📞 支持联系

如果遇到无法解决的问题，请提供以下信息：

1. **错误日志**: 从logs/mall-manage-system.log中提取相关错误
2. **环境信息**: Java版本、MySQL版本、Redis版本
3. **问题描述**: 具体的操作步骤和预期结果
4. **配置信息**: application.yml的相关配置（脱敏）

---

**文档版本**: v1.0
**创建时间**: 2026-02-02
**更新时间**: 2026-02-02
