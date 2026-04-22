# DESIGN — 菜单搜索 + 系统配置管理 + 页面水印

> 基于 CONSENSUS 文档，输出系统架构设计

---

## 一、整体架构

```
┌───────────────────────────────────────────────────────────────────┐
│                        前端 (Vue 3)                               │
│                                                                   │
│  ┌─────────────┐  ┌──────────────┐  ┌──────────────────────────┐ │
│  │ MenuSearch   │  │ Watermark    │  │ 系统配置管理页面           │ │
│  │ 搜索组件     │  │ 水印组件     │  │ views/system/config      │ │
│  │              │  │              │  │                          │ │
│  │ 读取 routes  │  │ GET config   │  │ GET/PUT config           │ │
│  │ 本地遍历     │  │ /group/      │  │ /list + /update          │ │
│  │ pinyin-match │  │ watermark    │  │                          │ │
│  └──────┬───────┘  └──────┬───────┘  └───────────┬──────────────┘ │
│         │                 │                      │                │
│  ┌──────┴─────────────────┴──────────────────────┴──────────┐     │
│  │                    layouts/index.vue                      │     │
│  │   ┌─────────┐ ┌──────────┐ ┌────────────┐ ┌───────────┐ │     │
│  │   │ Sidebar │ │ MenuSearch│ │ Navbar     │ │ Watermark │ │     │
│  │   └─────────┘ └──────────┘ └────────────┘ └───────────┘ │     │
│  └──────────────────────────────────────────────────────────┘     │
│                         │                                         │
│                    api/system/config.js                            │
└─────────────────────────┼─────────────────────────────────────────┘
                          │ HTTP
┌─────────────────────────┼─────────────────────────────────────────┐
│                    后端 (Spring Boot)                               │
│                         │                                         │
│  ┌──────────────────────┴──────────────────────┐                  │
│  │         SysConfigController                  │                  │
│  │  GET  /system/config/group/{group}  [公开]    │                  │
│  │  GET  /system/config/list           [需权限]  │                  │
│  │  GET  /system/config/groups         [需权限]  │                  │
│  │  PUT  /system/config                [需权限]  │                  │
│  └──────────────────────┬──────────────────────┘                  │
│                         │                                         │
│  ┌──────────────────────┴──────────────────────┐                  │
│  │         SysConfigServiceImpl                 │                  │
│  │  - getByGroup(group)                         │                  │
│  │  - listAll() / listByGroup(group)            │                  │
│  │  - getGroups()                               │                  │
│  │  - batchUpdate(List<SysConfig>)              │                  │
│  └──────────────────────┬──────────────────────┘                  │
│                         │                                         │
│  ┌──────────────────────┴──────────────────────┐                  │
│  │         SysConfigMapper + XML                │                  │
│  └──────────────────────┬──────────────────────┘                  │
│                         │                                         │
│                    sys_config 表                                   │
└───────────────────────────────────────────────────────────────────┘
```

---

## 二、模块依赖图

```mermaid
graph TD
    A["1. sys_config 建表 + 初始数据"] --> B["2. 后端 Entity + Mapper + Service + Controller"]
    B --> C["3. 前端 api/system/config.js"]
    C --> D["4. 系统配置管理页面"]
    C --> E["5. Watermark 水印组件"]
    E --> F["6. Layout 集成水印"]
    D --> G["7. 注册菜单 + 路由"]

    H["8. MenuSearch 搜索组件"] --> I["9. Layout 集成搜索"]
    J["安装 pinyin-match"] --> H

    style A fill:#f9f,stroke:#333
    style B fill:#f9f,stroke:#333
    style H fill:#bbf,stroke:#333
    style E fill:#bfb,stroke:#333
```

**可并行路径**：
- 路径 A：`1 → 2 → 3 → 4 / 5`（系统配置 + 水印，后端先行）
- 路径 B：`J → 8 → 9`（菜单搜索，纯前端，可与路径 A 并行）

---

## 三、后端设计

### 3.1 Entity — SysConfig.java

```java
@Data
@TableName("sys_config")
public class SysConfig {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String configKey;      // 配置键
    private String configValue;    // 配置值
    private String valueType;      // string / number / boolean / json
    private String configGroup;    // 分组
    private String configLabel;    // 显示名
    private String configDesc;     // 说明
    private String inputType;      // input / textarea / number / switch / select
    private String options;        // select 可选项 JSON
    private Integer sortOrder;     // 排序
    private Integer isReadonly;    // 是否只读
    private Integer status;        // 状态
    private String createBy;
    private LocalDateTime createTime;
    private String updateBy;
    private LocalDateTime updateTime;
    private String remark;
}
```

### 3.2 Mapper — SysConfigMapper.xml

```xml
<!-- 核心查询 -->
<select id="selectByGroup" resultType="SysConfig">
    SELECT * FROM sys_config
    WHERE config_group = #{group} AND status = 1
    ORDER BY sort_order
</select>

<select id="selectGroups" resultType="string">
    SELECT DISTINCT config_group FROM sys_config WHERE status = 1
</select>

<select id="selectByKey" resultType="SysConfig">
    SELECT * FROM sys_config WHERE config_key = #{key} AND status = 1
</select>

<update id="updateValueByKey">
    UPDATE sys_config
    SET config_value = #{value}, update_by = #{updateBy}, update_time = NOW()
    WHERE config_key = #{key}
</update>
```

### 3.3 Service — SysConfigServiceImpl

| 方法 | 签名 | 说明 |
|------|------|------|
| `getByGroup` | `List<SysConfig> getByGroup(String group)` | 获取指定分组所有配置 |
| `listAll` | `List<SysConfig> listAll()` | 获取所有配置 |
| `getGroups` | `List<String> getGroups()` | 获取所有分组名 |
| `batchUpdate` | `void batchUpdate(List<SysConfig> items, String operator)` | 批量更新配置值 |

### 3.4 Controller — SysConfigController

```java
@RestController
@RequestMapping("/system/config")
public class SysConfigController {

    // 公开接口 — 登录即可访问，用于前端水印等组件获取配置
    @GetMapping("/group/{group}")
    public Result<List<SysConfig>> getByGroup(@PathVariable String group);

    // 管理接口 — 需要 system:config:list 权限
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('system:config:list')")
    public Result<List<SysConfig>> list(@RequestParam(required=false) String group);

    @GetMapping("/groups")
    @PreAuthorize("hasAuthority('system:config:list')")
    public Result<List<String>> getGroups();

    // 管理接口 — 需要 system:config:edit 权限
    @PutMapping
    @PreAuthorize("hasAuthority('system:config:edit')")
    @Log(module = "系统配置", function = "修改配置", description = "修改系统配置项",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> batchUpdate(@RequestBody List<SysConfig> items);
}
```

---

## 四、前端设计

### 4.1 MenuSearch 组件

**文件**：`components/MenuSearch/index.vue`

**Props**：无（自包含组件）

**数据流**：
```
permissionStore.routes
  → flattenMenuTree(routes)       // 递归扁平化
  → getMenuTitle(title)           // i18n 翻译
  → 构建搜索索引 [{ title, path, icon, breadcrumb }]
  → 用户输入 keyword
  → filterMenus(keyword)          // 中文 + pinyin.match 双重匹配
  → 渲染结果列表
```

**核心逻辑**：
```js
import pinyinMatch from 'pinyin-match'

function matchMenu(menuTitle, keyword) {
  // 1. 中文直接匹配
  if (menuTitle.includes(keyword)) return true
  // 2. 拼音匹配（全拼 + 首字母）
  return pinyinMatch.match(menuTitle, keyword)
}
```

**键盘交互**：
- `Ctrl+K`：打开搜索面板
- `↑` / `↓`：在结果列表中移动选中项
- `Enter`：跳转选中项
- `Esc`：关闭面板

**UI 结构**：
```
┌─────────────────────────────────────┐
│  🔍 [ 搜索菜单...              ] ×  │  ← 搜索输入框
├─────────────────────────────────────┤
│  🏠 资产管理 > 楼层管理              │  ← 结果项（高亮选中）
│  📊 报表中心 > 资产分析              │
│  🏢 资产管理 > 楼栋管理              │
│  ...                                │
├─────────────────────────────────────┤
│  ↑↓ 导航  Enter 确认  Esc 关闭      │  ← 底部提示
└─────────────────────────────────────┘
```

### 4.2 Watermark 组件

**文件**：`components/Watermark/index.vue`

**数据流**：
```
onMounted
  → GET /system/config/group/watermark
  → 解析配置项为 Map { enabled, content, fontSize, ... }
  → enabled == false → 不渲染
  → enabled == true →
      1. 替换模板变量（userStore 数据）
      2. 创建 Canvas 绘制水印单元
      3. toDataURL() 生成 base64
      4. 创建全屏覆盖 div → background-image 平铺
      5. appendChild 到 app-wrapper
      6. 启动 MutationObserver 防删除
```

**响应式监听**：
- `settingsStore.resolvedTheme` → 重新绘制（切换水印颜色）
- 路由切换 → 不重绘（水印层是 fixed 定位，不受路由影响）

**暗色主题适配**：
```js
const isDark = settingsStore.resolvedTheme === 'dark'
const textColor = isDark
  ? `rgba(255, 255, 255, ${opacity})`
  : `rgba(0, 0, 0, ${opacity})`
```

### 4.3 系统配置管理页面

**文件**：`views/system/config/index.vue`

**页面逻辑**：
```
onMounted
  → GET /system/config/groups → 渲染 Tab 页签
  → GET /system/config/list?group=watermark → 渲染表单

用户切换 Tab
  → GET /system/config/list?group={activeGroup} → 刷新表单

用户点击保存
  → 收集当前分组所有配置项的值
  → PUT /system/config → 提交更新
  → ElMessage.success
```

**表单控件映射**：
```vue
<template v-for="item in configList">
  <!-- switch 类型 -->
  <el-form-item v-if="item.inputType === 'switch'" :label="item.configLabel">
    <el-switch v-model="item.configValue" active-value="true" inactive-value="false" />
  </el-form-item>

  <!-- number 类型 -->
  <el-form-item v-else-if="item.inputType === 'number'" :label="item.configLabel">
    <el-input-number v-model="item.configValue" />
  </el-form-item>

  <!-- textarea 类型 -->
  <el-form-item v-else-if="item.inputType === 'textarea'" :label="item.configLabel">
    <el-input type="textarea" v-model="item.configValue" />
  </el-form-item>

  <!-- select 类型 -->
  <el-form-item v-else-if="item.inputType === 'select'" :label="item.configLabel">
    <el-select v-model="item.configValue">
      <el-option v-for="opt in parseOptions(item.options)" ... />
    </el-select>
  </el-form-item>

  <!-- input 类型（默认） -->
  <el-form-item v-else :label="item.configLabel">
    <el-input v-model="item.configValue" :disabled="item.isReadonly === 1" />
  </el-form-item>

  <!-- 说明文字 -->
  <div class="config-desc" v-if="item.configDesc">{{ item.configDesc }}</div>
</template>
```

### 4.4 Layout 集成

`layouts/index.vue` 的变更：

```diff
  <div class="navbar-left">
    <el-breadcrumb ...>...</el-breadcrumb>
+   <MenuSearch />
  </div>
  ...
  <div class="app-wrapper">
    <div class="sidebar-container">...</div>
    <div class="main-container">...</div>
+   <Watermark />
  </div>
```

---

## 五、异常处理策略

| 场景 | 处理方式 |
|------|---------|
| 配置接口请求失败 | 水印不渲染，控制台 warn；搜索功能不受影响 |
| Canvas 绘制失败 | try-catch，降级为不显示水印 |
| pinyin-match 加载失败 | 降级为纯中文/英文匹配，不影响搜索核心功能 |
| 管理员保存配置失败 | ElMessage.error 提示，保留页面表单值不丢失 |
| 配置项 config_value 为空 | 各参数使用默认值兜底 |

---

## 六、安全设计

| 措施 | 说明 |
|------|------|
| 写接口权限 | `@PreAuthorize("hasAuthority('system:config:edit')")` |
| 操作日志 | `@Log` 注解记录所有配置变更 |
| XSS 防护 | 水印模板内容仅作为 Canvas 文字绘制，不插入 DOM |
| 公开接口范围 | `/group/{group}` 仅返回指定分组的配置值，不暴露配置结构元信息 |
| 只读保护 | 后端 `batchUpdate` 校验 `is_readonly`，拒绝更新只读项 |
