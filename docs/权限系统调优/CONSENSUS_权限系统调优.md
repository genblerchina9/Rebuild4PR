# 权限系统调优方案 — 共识文档

> 待用户确认后执行

## 一、背景与问题

### 当前系统层级关系

```
组织 (sys_organization)
 └── 部门 (sys_dept, dept.org_id → 组织)
      └── 用户 (sys_user, user.dept_id → 部门, user.org_id → 组织)
```

组织有上下级：集团总部(orgLevel=1) → 门店/项目(orgLevel=2)

### 已有能力

| 层级 | 机制 | 状态 |
|------|------|------|
| L1 菜单可见性 | sys_role_menu + 动态路由 | ✅ 可用 |
| L2 按钮权限 | v-hasPermi + @RequirePermission | ✅ 可用 |
| L3 组织隔离 | org_id 过滤 | ✅ 可用 |
| L4 部门数据范围 | @DataPermission (ALL/CUSTOM/DEPT/DEPT_CHILD/SELF) | ✅ 可用 |

### 核心缺陷

| # | 问题 | 严重级 |
|---|------|--------|
| 1 | SecurityConfig 硬编码 admin/123456 用户 | P0 |
| 2 | CORS 全开放 allowedOrigins("*") | P0 |
| 3 | /auth/public/reset-password 无鉴权公开接口 | P0 |
| 4 | 前端获取权限失败时回退到管理员权限 | P0 |
| 5 | 数据范围 data_scope 是角色上的单值，对所有业务一刀切，不能按资源类型差异化 | P1 |
| 6 | sys_role_resource_permission 表已建但未激活，资源实例级管控缺失 | P1 |
| 7 | 无字段级脱敏能力（采购价/手机号/身份证等） | P1 |
| 8 | 权限矩阵页面 UI 完整但后端未与鉴权打通 | P1 |
| 9 | 前端 RefreshToken 刷新逻辑被注释，双Token机制半残 | P2 |
| 10 | @DataPermission 需开发者手动标注，遗漏则无过滤 | P2 |
| 11 | 审计日志只记录失败，正常权限变更无审计 | P2 |
| 12 | JwtUtil 大量 deprecated 代码未清理 | P2 |

---

## 二、调优方案总览

### 分4个Phase执行

```
Phase 1: 安全漏洞修复 (P0, 预计1天)
Phase 2: 资源级数据权限 (P1核心, 预计3-4天)
Phase 3: 字段级脱敏 (P1扩展, 预计2-3天)
Phase 4: 安全加固与清理 (P2, 预计1-2天)
```

---

## 三、Phase 1 — 安全漏洞修复

> 目标：堵住 P0 级安全漏洞

### T1.1 移除 SecurityConfig 硬编码用户

**文件**: `SecurityConfig.java`

**改动**:
- 移除 `userDetailsService()` 中硬编码的 admin/123456
- 改为从数据库加载用户（注入已有的 UserService/UserMapper）
- 保留 BCryptPasswordEncoder

### T1.2 收紧 CORS 配置

**文件**: `SecurityConfig.java`

**改动**:
- `allowedOrigins("*")` → 读取配置文件中的白名单
- `.env` 或 `application.yml` 中配置 `cors.allowed-origins`
- 开发环境: `http://localhost:5001`, 生产环境: 实际域名

### T1.3 修复公开密码重置接口

**文件**: `AuthController.java`

**改动**:
- `/auth/public/reset-password` 移出公开路径
- 加入认证要求或删除该接口
- 如需保留自助重置，改为需要验证码或短信验证

### T1.4 移除前端硬编码兜底权限

**文件**: 前端 `stores/user.js` 或 permission store

**改动**:
- API 获取权限失败时不再回退到管理员权限
- 改为: 失败 → 提示错误 → 要求重新登录
- 确保异常场景下宁可不显示也不要越权

---

## 四、Phase 2 — 资源级数据权限

> 目标：从"一刀切"升级为"按资源类型差异化管控"

### 架构设计

```
现有 (Tier1 + Tier2):
  org_id 过滤 + data_scope 全局范围

升级后 (Tier1 + Tier2 + Tier3):
  org_id 过滤 + data_scope 全局默认 + 资源级覆盖

Tier3 优先级 > Tier2:
  先查 sys_role_resource_permission 有无该资源的精确配置
  → 有: 用 Tier3 的配置
  → 无: 回退到 Tier2 的全局 data_scope
```

### T2.1 扩展 @DataPermission 注解

**文件**: `DataPermission.java`

新增属性:
```java
String resourceType() default "";        // 资源类型: ASSET_SHOP / CONTRACT / MERCHANT 等
String resourceFieldName() default "";    // 资源字段名: shop_id / merchant_id 等
```

### T2.2 扩展 DataScopeHelper 增加 Tier3

**文件**: `DataScopeHelper.java`

新增逻辑:
```java
// Tier3: 资源级覆盖
if (annotation.resourceType() 不为空) {
    List<Long> resourceIds = resolveResourceScope(userId, roleIds, annotation.resourceType());
    if (resourceIds != null) {
        // 有精确配置 → 用 Tier3
        wrapper.in(annotation.resourceFieldName(), resourceIds);
    } else {
        // 无精确配置 → 沿用 Tier2 (已有逻辑)
    }
}
```

### T2.3 激活 sys_role_resource_permission 表

**数据库表已存在**，需要:
- 确认 Entity 类存在且字段完整
- 确认 Mapper 和 Service 层可用
- 编写 `ResourcePermissionService` 提供查询能力

核心查询逻辑:
```
输入: userId, resourceType
流程:
  1. 查用户所有角色ID
  2. 查 sys_role_resource_permission 中 role_id IN (角色列表) AND resource_type = ?
  3. 合并多角色的可见范围（取并集）
  4. 根据 scope 类型生成过滤条件:
     - ALL(1): 不过滤，返回 null
     - CUSTOM(2): 解析 custom_scope_config JSON，返回指定ID列表
     - DEPT(3): 返回用户所在部门的ID列表
     - DEPT_CHILD(4): 返回用户部门+子部门ID列表
     - SELF(5): 返回仅用户ID
  5. 缓存结果到 Redis (TTL 2小时)
```

### T2.4 资源继承规则

铺位/商户等资源有层级关系，配置上级自动包含下级:

```
授予楼栋权限 → 自动包含该楼栋下所有楼层 + 铺位
授予楼层权限 → 自动包含该楼层下所有铺位
授予商户权限 → 自动包含该商户的合同 (可选)
```

通过资源树的 `parent_id` 关系在查询时自动展开。

### T2.5 改造角色管理「数据权限」弹窗

**文件**: `DataScopeAssign.vue`

从单选弹窗升级为 Tab 弹窗:

```
┌──────────────────────────────────────────────────────┐
│  数据权限配置 - 招商经理                               │
│                                                       │
│  [基础范围]  [资源权限]                                │
│  ─────────────────────────────────────────────────── │
│                                                       │
│  Tab「基础范围」(现有功能保留):                         │
│    ● 全部数据  ○ 自定义  ○ 本部门                      │
│    ○ 本部门及下级  ○ 仅本人                             │
│                                                       │
│  Tab「资源权限」(新增):                                │
│    ┌──────────┬──────┬──────┬──────┬──────┐          │
│    │ 资源     │ 查看  │ 新增  │ 编辑  │ 删除  │         │
│    ├──────────┼──────┼──────┼──────┼──────┤          │
│    │ 铺位     │ 全部  │ 全部  │ 指定  │ 本部门│         │
│    │ 商户     │ 本部门│ 本部门│ 仅本人│ 仅本人│         │
│    │ 合同     │ 全部  │ 本部门│ 本部门│ 仅本人│         │
│    │ POS终端  │ 仅本人│ 仅本人│  ✗   │  ✗   │         │
│    └──────────┴──────┴──────┴──────┴──────┘          │
│    "指定"时弹出资源选择器                               │
│                                                       │
│                              [取消]  [保存]            │
└──────────────────────────────────────────────────────┘
```

### T2.6 补全业务 Service 的 @DataPermission 标注

为已有业务 Service 的查询方法补充注解:

```java
// 合同查询
@DataPermission(
    resourceType = "CONTRACT",
    resourceFieldName = "create_by",  // 按创建人归属
    deptFieldName = "dept_id"
)

// 铺位查询
@DataPermission(
    resourceType = "ASSET_SHOP",
    resourceFieldName = "id",         // 按铺位ID
    orgFieldName = "org_id"
)

// 商户查询
@DataPermission(
    resourceType = "MERCHANT",
    resourceFieldName = "id",
    deptFieldName = "dept_id"
)
```

优先覆盖核心业务: 合同、铺位、商户、账单、工单。

---

## 五、Phase 3 — 字段级脱敏

> 目标：敏感字段按角色控制可见性

### T3.1 新建 sys_field_permission 表

```sql
CREATE TABLE sys_field_permission (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id     BIGINT NOT NULL,          -- 关联角色
    resource    VARCHAR(50) NOT NULL,     -- 资源域: PRODUCT / MEMBER / CONTRACT
    field_name  VARCHAR(50) NOT NULL,     -- 字段名: cost_price / phone / id_card
    access_type VARCHAR(20) NOT NULL,     -- VIEW(可见) / MASK(脱敏) / HIDE(隐藏)
    status      TINYINT DEFAULT 1,
    create_by   VARCHAR(50),
    create_time DATETIME,
    update_by   VARCHAR(50),
    update_time DATETIME,
    UNIQUE KEY uk_role_field (role_id, resource, field_name)
);
```

### T3.2 @SensitiveField 注解 + Jackson 序列化器

```java
// 注解 - 标注在 Entity/VO 字段上
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SensitiveField {
    String resource();            // PRODUCT / MEMBER
    String field();               // cost_price / phone
}

// 序列化器 - 响应时自动处理
public class SensitiveFieldSerializer extends JsonSerializer<Object> {
    // 查当前用户角色 → 查 sys_field_permission
    // VIEW → 原值返回
    // MASK → 脱敏处理 (138****1234)
    // HIDE → 返回 null
}
```

### T3.3 应用到关键敏感字段

| 资源 | 字段 | 默认策略 |
|------|------|---------|
| PRODUCT | costPrice (采购价) | 非采购/财务角色 HIDE |
| MEMBER | phone (手机号) | 非本人所属部门 MASK |
| MEMBER | idCard (身份证号) | 仅管理员 VIEW，其余 MASK |
| CONTRACT | bankAccount (银行账号) | 仅财务 VIEW，其余 MASK |
| MERCHANT | contactPhone (联系手机) | 非招商/运营 MASK |

### T3.4 字段权限管理界面

在角色管理「数据权限」弹窗中新增 Tab:

```
Tab「字段权限」:
  ┌────────────────────┬──────┬──────┬──────┐
  │ 字段               │ 可见  │ 脱敏  │ 隐藏  │
  ├────────────────────┼──────┼──────┼──────┤
  │ 商品采购价          │  ☐   │  ☐   │  ☑   │
  │ 会员手机号          │  ☐   │  ☑   │  ☐   │
  │ 会员身份证号        │  ☐   │  ☑   │  ☐   │
  │ 商户银行账号        │  ☐   │  ☐   │  ☑   │
  │ 商户联系手机        │  ☐   │  ☑   │  ☐   │
  └────────────────────┴──────┴──────┴──────┘
```

---

## 六、Phase 4 — 安全加固与清理

### T4.1 启用前端 RefreshToken

**文件**: 前端 `utils/request.js` / `auth.js`

- 取消注释已有的刷新逻辑
- 401 → 用 refreshToken 静默刷新 → 重试原请求
- 刷新失败 → 跳转登录页

### T4.2 清理废弃代码

- 删除 JwtUtil 中所有 deprecated 方法
- 删除已禁用的 DataPermissionInterceptor（标注了 `@Component -- 已禁用`）
- 清理 SysUser 中多余的 import

### T4.3 审计日志增强

- 角色权限变更时记录审计日志
- 数据权限配置变更时记录审计日志
- 利用已有的 sys_permission_audit_log 表

### T4.4 权限矩阵页面决策

`permission-matrix/index.vue` 现有 UI 保留为**高级工具页面**:
- 角色管理弹窗内的 Tab「资源权限」负责日常配置
- 独立的权限矩阵页面用于批量操作、对比查看、导入导出
- 后端打通: 矩阵页面和角色弹窗 Tab 读写同一张 `sys_role_resource_permission` 表

---

## 七、不纳入本次范围的事项

| 事项 | 原因 |
|------|------|
| MFA 多因素认证 | 复杂度高，当前无明确需求 |
| 登录验证码/暴力破解防护 | 可后续独立实施 |
| OPA/Casbin 等外部策略引擎 | 当前自研方案足够，引入外部引擎过重 |
| 前端动态路由改造 | 现有方案已可用 |
| MyBatis-Plus 拦截器替代 AOP | 改动范围过大，当前 AOP 方案可行 |
| 数据库行级安全(RLS) | MySQL 版本限制，应用层过滤已足够 |

---

## 八、验收标准

### Phase 1 验收
- [ ] 硬编码 admin 用户已移除，所有登录走数据库
- [ ] CORS 白名单生效，非白名单域名请求被拒
- [ ] /auth/public/reset-password 不可匿名访问
- [ ] 前端权限获取失败不再回退管理员权限

### Phase 2 验收
- [ ] 可为角色配置「铺位看全部、合同看本部门、商户看指定」的差异化范围
- [ ] @DataPermission 的 resourceType 参数生效，Tier3 覆盖 Tier2
- [ ] 资源继承规则生效（楼栋→楼层→铺位）
- [ ] 角色管理弹窗内有「资源权限」Tab 可配置
- [ ] 核心 Service（合同、铺位、商户）已标注 @DataPermission

### Phase 3 验收
- [ ] sys_field_permission 表已创建
- [ ] @SensitiveField 注解 + Jackson 序列化器可用
- [ ] 采购价对非授权角色返回 null
- [ ] 手机号对非授权角色返回 138****1234
- [ ] 角色管理弹窗内有「字段权限」Tab 可配置

### Phase 4 验收
- [ ] 前端 RefreshToken 刷新正常工作
- [ ] JwtUtil 无 deprecated 方法
- [ ] 权限变更操作有审计日志记录

---

## 九、执行方式

- Phase 1: 单 Agent 直接执行，改动小且明确
- Phase 2: 按 T2.1 → T2.2 → T2.3 → T2.5 → T2.6 顺序执行（后端先行，前端跟上）
- Phase 3: 独立于 Phase 2，可并行也可串行
- Phase 4: 收尾清理，最后执行

每个 Phase 完成后暂停，验收通过后再开始下一个。

---

**文档状态**: 待用户确认
**创建时间**: 2026-04-03
