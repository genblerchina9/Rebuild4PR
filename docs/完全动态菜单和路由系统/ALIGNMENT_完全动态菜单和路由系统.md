# ALIGNMENT - 完全动态菜单和路由系统

## 1. 项目上下文分析

### 1.1 现有项目结构

**前端技术栈:**
- Vue 3 + Vite
- Vue Router 4.x
- Pinia (状态管理)
- Element Plus (UI框架)
- NProgress (进度条)

**后端技术栈:**
- Spring Boot
- Spring Security
- MyBatis Plus
- MySQL数据库

**现有架构特点:**
- ✅ 已有完整的菜单管理系统 (sys_menu表)
- ✅ 已有MenuController提供完整的菜单API接口
- ✅ 已有permission store处理权限和菜单转换
- ✅ 已有Layout组件和基础路由结构
- ⚠️ 当前路由采用硬编码方式 (router/index.js中的asyncRoutes)
- ⚠️ 当前菜单转换逻辑依赖组件映射表 (componentMap)

### 1.2 现有代码模式分析

**路由定义模式:**
```javascript
// 当前采用硬编码asyncRoutes (router/index.js:48-353)
export const asyncRoutes = [
  {
    path: '/system',
    component: Layout,
    redirect: '/system/user',
    meta: { title: '系统管理', icon: 'Setting' },
    children: [...]
  },
  // ... 大量硬编码路由
]
```

**菜单转换模式:**
```javascript
// permission.js中的loadView使用组件映射表 (permission.js:164-233)
const componentMap = {
  'system/user/index': () => import('@/views/system/user/index.vue'),
  'merchant/brand/index': () => import('@/views/merchant/brand/index.vue'),
  // ... 大量映射关系
}
```

**路由守卫模式:**
```javascript
// 当前守卫只做权限检查，不做路由注册 (router/index.js:365-419)
router.beforeEach(async (to, from, next) => {
  // 只调用 permissionStore.generateRoutes() 生成菜单数据
  // 未调用 router.addRoute() 动态注册路由
})
```

### 1.3 数据库结构

**sys_menu表字段:**
- id: 菜单ID
- menuName: 菜单名称
- parentId: 父菜单ID
- orderNum: 显示顺序
- path: 路由地址
- component: 组件路径 (如: `system/user/index`)
- menuType: 菜单类型 (M=目录, C=菜单, F=按钮)
- visible: 是否显示 (0显示, 1隐藏)
- perms: 权限标识 (如: `system:user:list`)
- icon: 菜单图标
- createTime: 创建时间
- updateTime: 更新时间

### 1.4 现有API接口

**MenuController提供的接口:**
- GET `/menu/list` - 获取所有菜单列表
- GET `/menu/tree` - 获取完整菜单树
- GET `/menu/user/{userId}` - 获取用户菜单树 (已按权限过滤)
- GET `/menu/{menuId}` - 获取菜单详情
- POST `/menu` - 创建菜单
- PUT `/menu` - 更新菜单
- DELETE `/menu/{menuId}` - 删除菜单
- PUT `/menu/status` - 更新菜单状态

## 2. 原始需求理解

### 2.1 核心需求
实现**完全从数据库驱动的动态菜单和路由系统**，具备以下特性:

1. **完全动态化**
   - 移除所有硬编码路由 (asyncRoutes)
   - 移除组件映射表 (componentMap)
   - 100%从数据库加载菜单和路由

2. **约定式路由**
   - 使用路径约定规则自动映射组件
   - 数据库只存储相对路径 (如: `system/user/index`)
   - 前端自动添加前缀和后缀 (`@/views/` + path + `.vue`)

3. **懒加载支持**
   - 路由组件按需加载
   - 使用Vite动态import
   - 首屏加载优化

4. **实时更新**
   - 通过WebSocket推送菜单变更
   - 用户端自动刷新菜单和路由
   - 无需手动刷新页面

### 2.2 预期效果

**开发体验:**
- ✅ 新增功能模块只需在数据库配置菜单，无需修改前端代码
- ✅ 组件文件遵循约定路径规则，自动被识别
- ✅ 降低维护成本，避免前后端配置不一致

**用户体验:**
- ✅ 管理员更新菜单后，用户立即看到变更
- ✅ 按需加载组件，提升页面加载速度
- ✅ 平滑过渡，无感知更新

## 3. 任务边界确认

### 3.1 范围内 (In Scope)

**前端改造:**
- ✅ 重构router/index.js，移除asyncRoutes硬编码
- ✅ 创建RouteBuilder类，实现菜单树转路由配置
- ✅ 创建componentLoader函数，实现约定式路由
- ✅ 增强permission store，支持动态路由注册和重载
- ✅ 实现WebSocket客户端，监听菜单变更
- ✅ 实现错误处理和降级方案

**后端改造:**
- ✅ 实现WebSocket配置和处理器
- ✅ MenuService集成WebSocket推送
- ✅ 验证现有API接口完整性

**测试验证:**
- ✅ 功能测试 (动态路由生成、权限过滤、实时更新)
- ✅ 错误处理测试 (组件加载失败、路由生成失败)
- ✅ 性能测试 (首屏加载、路由切换响应)

### 3.2 范围外 (Out of Scope)

- ❌ 数据库表结构调整 (sys_menu表保持不变)
- ❌ 现有菜单配置数据迁移 (已有数据直接使用)
- ❌ 权限控制逻辑修改 (保持现有@RequirePermission机制)
- ❌ 基础路由修改 (登录、404等静态路由保持不变)
- ❌ 组件文件重命名或移动 (组件路径遵循现有规范)

### 3.3 技术约束

**必须遵守:**
- ✅ 使用Vue Router 4.x的addRoute API动态注册路由
- ✅ 使用Vite的动态import语法 (`import(/* @vite-ignore */ ...)`)
- ✅ 使用Pinia的composition API风格
- ✅ 遵循项目现有的代码风格和命名规范
- ✅ 使用Spring WebSocket标准实现

**性能要求:**
- ✅ 首屏加载时间 < 2秒
- ✅ 路由切换响应时间 < 300ms
- ✅ 懒加载组件首次加载 < 500ms
- ✅ WebSocket连接建立 < 1秒

## 4. 疑问澄清

### 4.1 已明确的决策

**Q1: 是否需要保留Dashboard等基础路由的硬编码?**
✅ **决策:** 保留基础路由 (登录、404、首页) 作为constantRoutes，其他业务路由全部动态生成

**Q2: 约定式路由规则是否需要支持多种格式?**
✅ **决策:** 统一采用相对路径格式 (如: `system/user/index`)，前端自动添加 `@/views/` 前缀和 `.vue` 后缀

**Q3: 组件加载失败如何处理?**
✅ **决策:** 使用占位组件或404组件作为降级方案，记录错误日志，不阻塞其他菜单

**Q4: WebSocket断连如何处理?**
✅ **决策:** 实现心跳检测 (30秒) 和自动重连 (5秒延迟)，断连期间不影响现有功能

**Q5: 是否需要支持路由缓存?**
✅ **决策:** 使用localStorage缓存路由配置，网络请求失败时使用缓存降级

### 4.2 需要进一步确认的问题

**Q6: WebSocket是否需要支持Token刷新?**
🔶 **建议:** WebSocket连接使用Query参数传递Token，Token过期时自动断连并重连

**Q7: 菜单更新推送是否需要区分用户?**
🔶 **建议:** 全量推送所有在线用户，由客户端判断是否需要刷新 (基于权限和菜单版本号)

**Q8: 是否需要支持菜单权限的动态更新?**
🔶 **建议:** 本期只实现菜单结构的实时更新，权限变更需要重新登录 (避免复杂度过高)

**Q9: 懒加载失败是否需要重试机制?**
🔶 **建议:** 不实现自动重试，显示错误提示，用户手动刷新页面

## 5. 技术实现方案对齐

### 5.1 约定式路由规则

**规则定义:**
```
数据库component字段: system/user/index
↓
前端组件路径: @/views/system/user/index.vue
```

**特殊组件处理:**
- `Layout` → 使用 `@/layouts/index.vue`
- `Empty` / `null` → 使用占位组件 `{ template: '<router-view />' }`
- 其他无效路径 → 降级到404组件

### 5.2 路由生成流程

```
1. 用户登录 → 路由守卫 beforeEach
2. 调用 permissionStore.generateRoutes()
3. 调用后端 GET /menu/user/{userId}
4. RouteBuilder.buildRoutes(menuTree)
5. 遍历菜单树，转换为路由配置
6. 使用 componentLoader 加载组件
7. router.addRoute() 动态注册路由
8. next({ ...to, replace: true }) 重新导航
```

### 5.3 WebSocket实时推送流程

```
1. 用户登录后建立WebSocket连接
2. MenuService执行CRUD操作
3. 触发 menuWebSocketHandler.broadcastMenuUpdate()
4. 所有在线用户收到消息
5. 前端 menuWebSocket.handleMessage()
6. 调用 permissionStore.reloadRoutes()
7. 移除旧路由 → 重新生成路由 → 添加新路由
8. 检查当前页面是否仍然存在，不存在则跳转404
```

### 5.4 错误处理和降级策略

**组件加载失败:**
```javascript
componentLoader(path)
  .catch(() => import('@/views/error/404.vue'))
```

**路由生成失败:**
```javascript
try {
  await generateRoutes()
} catch (error) {
  // 1. 尝试使用localStorage缓存
  // 2. 缓存不存在则重定向登录
}
```

**WebSocket断连:**
```javascript
ws.onclose = () => {
  setTimeout(() => this.connect(), 5000) // 5秒后重连
}
```

## 6. 验收标准

### 6.1 功能验收

- [ ] 移除router/index.js中所有asyncRoutes硬编码
- [ ] 移除permission.js中所有componentMap映射表
- [ ] 路由完全从数据库动态生成
- [ ] 约定式路由规则正确映射组件
- [ ] 组件懒加载生效
- [ ] WebSocket实时推送菜单变更
- [ ] 权限过滤正确 (不同角色看到不同菜单)
- [ ] 组件加载失败正确降级
- [ ] 路由生成失败正确降级
- [ ] WebSocket断连自动重连

### 6.2 性能验收

- [ ] 首屏加载时间 < 2秒
- [ ] 路由切换响应时间 < 300ms
- [ ] 懒加载组件首次加载 < 500ms
- [ ] WebSocket连接建立 < 1秒
- [ ] 菜单更新推送延迟 < 1秒

### 6.3 兼容性验收

- [ ] 现有菜单配置数据无需修改
- [ ] 现有组件路径无需调整
- [ ] 现有权限控制逻辑正常工作
- [ ] 基础路由 (登录、404) 正常访问
- [ ] 不影响其他功能模块

## 7. 风险评估

### 7.1 技术风险

**高风险:**
- ⚠️ Vite动态import的`@vite-ignore`可能导致类型推断失效
  - 缓解: 使用try-catch包裹，降级到404组件

**中风险:**
- ⚠️ WebSocket连接数过多可能影响后端性能
  - 缓解: 使用心跳检测 + 断连后自动清理

**低风险:**
- ⚠️ 路由缓存可能导致版本不一致
  - 缓解: 添加版本号校验机制

### 7.2 业务风险

**中风险:**
- ⚠️ 菜单更新推送可能导致用户当前页面失效
  - 缓解: 检测当前路由是否仍存在，不存在则提示并跳转

**低风险:**
- ⚠️ 组件路径约定可能被误用
  - 缓解: 在文档中明确说明约定规则

## 8. 下一步行动

- [x] ✅ 完成ALIGNMENT文档，明确需求边界和技术方案
- [ ] ⏭️ 等待用户确认疑问澄清 (Q6-Q9)
- [ ] ⏭️ 生成CONSENSUS文档，固化最终共识
- [ ] ⏭️ 进入ARCHITECT阶段，设计详细架构

---

**文档版本:** v1.0
**创建时间:** 2026-02-02
**状态:** ✅ 对齐完成，待用户确认
