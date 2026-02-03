# TODO - 完全动态菜单和路由系统待办事项

## 1. 必须完成的事项（上线前）

### 1.1 集成测试

- [ ] **启动后端服务**
  ```bash
  cd backend
  mvn spring-boot:run
  ```

- [ ] **启动前端服务**
  ```bash
  cd frontend
  npm run dev
  ```

- [ ] **功能测试**
  - [ ] 登录系统，验证动态路由加载
  - [ ] 访问各个菜单，验证组件正常渲染
  - [ ] 验证权限过滤（不同角色看到不同菜单）
  - [ ] 测试WebSocket连接（打开浏览器控制台查看）
  - [ ] 测试菜单实时更新（在菜单管理中增删改）

### 1.2 数据库验证

- [ ] **确认sys_menu表的component字段格式正确**
  ```sql
  -- 查看当前菜单配置
  SELECT id, menu_name, path, component, menu_type
  FROM sys_menu
  WHERE menu_type IN ('M', 'C')
  ORDER BY parent_id, order_num;
  ```

- [ ] **修正可能的路径格式问题**
  ```sql
  -- 如果有 /system/user/index 格式，需要去掉开头的斜杠
  UPDATE sys_menu
  SET component = LTRIM(component, '/')
  WHERE component LIKE '/%';

  -- 如果有 .vue 后缀，需要去掉
  UPDATE sys_menu
  SET component = REPLACE(component, '.vue', '')
  WHERE component LIKE '%.vue';
  ```

### 1.3 环境配置

- [ ] **前端WebSocket地址配置（如需要）**

  创建或修改 `frontend/.env.development`：
  ```env
  VITE_WS_BASE_URL=ws://localhost:8092
  ```

  创建或修改 `frontend/.env.production`：
  ```env
  VITE_WS_BASE_URL=wss://your-domain.com
  ```

## 2. 可选优化事项

### 2.1 性能优化

- [ ] 添加组件预加载策略
  ```javascript
  // 在路由切换时预加载可能访问的组件
  router.afterEach((to) => {
    // 预加载子路由组件
  })
  ```

- [ ] 添加路由缓存哈希校验
  ```javascript
  // 使用菜单数据的哈希值作为版本号
  const menuHash = md5(JSON.stringify(menuTree))
  ```

### 2.2 监控和日志

- [ ] 添加WebSocket连接状态监控
  ```javascript
  // 在管理界面显示WebSocket连接状态
  const wsStatus = menuWebSocket.getConnectionStatus()
  ```

- [ ] 添加菜单加载性能监控
  ```javascript
  // 记录路由生成耗时
  const startTime = performance.now()
  await generateRoutes()
  const duration = performance.now() - startTime
  console.log(`路由生成耗时: ${duration}ms`)
  ```

### 2.3 安全增强

- [ ] WebSocket连接数限制（后端）
  ```java
  // 限制单用户最大连接数
  private static final int MAX_CONNECTIONS_PER_USER = 5;
  ```

- [ ] Token刷新机制（WebSocket长连接场景）
  ```javascript
  // 定期刷新Token避免过期
  setInterval(refreshToken, 30 * 60 * 1000) // 30分钟
  ```

## 3. 问题排查指南

### 3.1 路由不加载

**可能原因：**
1. 后端接口 `/menu/user/{userId}` 返回空数据
2. 组件路径格式错误
3. 用户权限不足

**排查步骤：**
1. 打开浏览器开发者工具 → Network
2. 查找 `/menu/user/` 请求
3. 检查响应数据是否正确
4. 检查控制台是否有错误日志

### 3.2 组件加载失败

**可能原因：**
1. 组件文件不存在
2. 组件路径配置错误
3. 组件语法错误

**排查步骤：**
1. 检查 `ComponentLoadError` 页面显示的路径
2. 确认组件文件存在于 `@/views/` 目录下
3. 检查组件是否有语法错误

### 3.3 WebSocket连接失败

**可能原因：**
1. 后端未启动
2. Token无效或过期
3. 端口被占用

**排查步骤：**
1. 检查后端日志是否有WebSocket相关错误
2. 检查Token是否有效
3. 确认8092端口可访问

### 3.4 菜单实时更新不生效

**可能原因：**
1. WebSocket未连接
2. 后端推送失败
3. 前端处理逻辑错误

**排查步骤：**
1. 检查浏览器控制台是否有 `[WebSocket] 收到消息` 日志
2. 检查后端日志是否有 `菜单更新广播完成` 日志
3. 确认 `reloadRoutes` 方法被正确调用

## 4. 回滚方案

如果新版本出现严重问题，可以快速回滚：

### 4.1 前端回滚

```bash
# 1. 切换到上一个稳定版本
git checkout <previous-commit-hash> -- frontend/src/router/index.js
git checkout <previous-commit-hash> -- frontend/src/stores/permission.js
git checkout <previous-commit-hash> -- frontend/src/App.vue

# 2. 删除新增文件
rm frontend/src/router/RouteBuilder.js
rm frontend/src/router/componentLoader.js
rm frontend/src/utils/errorLogger.js
rm frontend/src/utils/websocket.js
rm frontend/src/views/error/ComponentLoadError.vue

# 3. 重新构建
cd frontend && npm run build
```

### 4.2 后端回滚

```bash
# 1. 切换到上一个稳定版本
git checkout <previous-commit-hash> -- backend/src/main/java/com/mallmanagesystem/config/SecurityConfig.java
git checkout <previous-commit-hash> -- backend/src/main/java/com/mallmanagesystem/service/impl/MenuServiceImpl.java

# 2. 删除新增文件
rm -rf backend/src/main/java/com/mallmanagesystem/websocket/
rm backend/src/main/java/com/mallmanagesystem/config/WebSocketConfig.java

# 3. 重新构建
cd backend && mvn clean package
```

## 5. 联系支持

如果遇到无法解决的问题，请提供以下信息：

1. **错误日志**
   - 浏览器控制台完整日志
   - 后端application日志

2. **环境信息**
   - Node.js版本
   - Java版本
   - 数据库版本

3. **复现步骤**
   - 详细的操作步骤
   - 预期结果和实际结果

---

**文档版本:** v1.0
**更新日期:** 2026-02-03
