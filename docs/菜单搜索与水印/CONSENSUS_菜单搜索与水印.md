# CONSENSUS — 菜单搜索 + 页面水印 + 系统配置

> 状态：**已确认** | 创建日期：2026-04-21 | 确认日期：2026-04-21

---

## 一、需求概述

本次开发包含 **三个功能模块**，其中系统配置管理是水印功能的载体，也是后续其他系统参数的通用基础设施。

| 功能 | 核心目标 | 控制方 |
|------|---------|--------|
| **菜单搜索** | 快速定位并跳转到任意菜单页面，支持拼音匹配 | 用户主动使用 |
| **页面水印** | 在页面覆盖半透明水印（用户名+日期等），用于信息溯源 | 管理员统一管控，用户无法干预 |
| **系统配置管理** | 通用系统参数的集中管理 UI，水印参数是首个接入的业务配置 | 管理员使用 |

---

## 二、决策记录

| # | 问题 | 决策 |
|---|------|------|
| Q1 | 搜索是否支持拼音 | **支持** — 引入 `pinyin-match` 库，支持拼音首字母和全拼匹配 |
| Q2 | 管理员配置 UI 是否本期做 | **本期做** — 作为系统配置管理的首个落地场景 |
| Q3 | sys_config 表设计 | **通用设计** — 按业务域前缀分组，兼容后续任意参数接入 |

---

## 三、功能一：菜单搜索

### 3.1 功能描述

在顶栏导航区增加搜索入口，用户输入关键词后实时匹配当前权限下的菜单项，支持中文、英文、拼音全拼和拼音首字母，点击结果直接跳转。

### 3.2 交互设计

| 交互项 | 说明 |
|--------|------|
| 触发方式 | 点击搜索图标 / 快捷键 `Ctrl+K` |
| 搜索位置 | 顶栏 Navbar 左侧（面包屑右侧） |
| 搜索面板 | 居中弹出浮层，类似 VS Code 命令面板 |
| 匹配规则 | 中文模糊 / 英文模糊 / 拼音全拼 / 拼音首字母 |
| 结果展示 | 图标 + 菜单标题 + 父级路径（如 `资产管理 > 楼层管理`） |
| 确认跳转 | 鼠标点击 / 键盘上下键 + Enter |
| 关闭面板 | `Esc` / 点击面板外区域 |
| 空结果提示 | "未找到匹配的菜单" |
| 侧边栏折叠态 | 不影响，搜索入口始终在顶栏 |

### 3.3 拼音搜索方案

引入 `pinyin-match` 库（~20KB gzipped），匹配逻辑：

```
用户输入 "kh"
  → 匹配 "客户管理" ✓ (拼音首字母 k-h)
  → 匹配 "开户管理" ✓ (拼音首字母 k-h)

用户输入 "kehu"
  → 匹配 "客户管理" ✓ (拼音全拼 ke-hu)

用户输入 "客户"
  → 匹配 "客户管理" ✓ (中文直接匹配)
```

### 3.4 涉及文件

| 操作 | 文件 | 说明 |
|------|------|------|
| 新增 | `components/MenuSearch/index.vue` | 搜索弹窗组件 |
| 修改 | `layouts/index.vue` | Navbar 引入搜索组件 |
| 修改 | `locales/zh-CN/layout.js` | 中文文案 |
| 修改 | `locales/en-US/layout.js` | 英文文案 |
| 安装 | `pinyin-match` | npm 依赖 |

### 3.5 后端改动：**无**

---

## 四、功能二：系统配置管理（通用基础设施）

### 4.1 功能描述

提供一个通用的系统参数管理机制，管理员可以在后台界面集中查看和修改所有系统配置项。水印参数是首个接入的业务配置，后续其他参数（如安全策略、通知设置等）可以直接在同一体系中扩展。

### 4.2 数据库设计 — `sys_config` 通用配置表

```sql
CREATE TABLE sys_config (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  config_key   VARCHAR(100) NOT NULL UNIQUE COMMENT '配置键（前缀分组，如 watermark.enabled）',
  config_value TEXT COMMENT '配置值',
  value_type   VARCHAR(20) DEFAULT 'string' COMMENT '值类型：string / number / boolean / json',
  config_group VARCHAR(50) NOT NULL COMMENT '配置分组（如 watermark / security / notification）',
  config_label VARCHAR(100) COMMENT '配置项显示名称',
  config_desc  VARCHAR(500) COMMENT '配置说明',
  input_type   VARCHAR(20) DEFAULT 'input' COMMENT '输入类型：input / textarea / number / switch / select',
  options      VARCHAR(500) COMMENT 'select 类型的可选项 JSON（如 [{"label":"开启","value":"true"}]）',
  sort_order   INT DEFAULT 0 COMMENT '同组内排序',
  is_readonly  TINYINT(1) DEFAULT 0 COMMENT '是否只读（系统内置不可修改）',
  status       TINYINT(1) DEFAULT 1 COMMENT '状态 1-启用 0-停用',
  create_by    VARCHAR(64),
  create_time  DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64),
  update_time  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark       VARCHAR(500)
) COMMENT '系统配置表';
```

**设计要点**：

| 字段 | 作用 | 扩展性说明 |
|------|------|-----------|
| `config_key` | 唯一标识，用 `.` 分层 | `watermark.enabled`、`security.loginAttemptLimit` 等 |
| `config_group` | 分组，UI 按分组展示 | 水印组、安全组、通知组...后续加组即可 |
| `value_type` | 前端渲染和后端校验的依据 | `boolean` → 开关、`number` → 数字输入、`json` → 复杂结构 |
| `input_type` | 决定管理页面用哪种表单控件 | `input` / `textarea` / `number` / `switch` / `select` |
| `options` | `select` 类型的选项列表 | JSON 数组格式，如 `[{"label":"黑","value":"black"}]` |
| `is_readonly` | 标记系统内置参数 | `true` 的项在前端显示但禁止编辑 |

### 4.3 初始数据（水印配置）

```sql
INSERT INTO sys_config
  (config_key, config_value, value_type, config_group, config_label, config_desc, input_type, options, sort_order, is_readonly)
VALUES
  ('watermark.enabled',      'true',              'boolean', 'watermark', '水印开关',       '是否在页面显示水印',                   'switch', NULL, 1, 0),
  ('watermark.content',      '{username} {date}', 'string',  'watermark', '水印内容模板',   '支持变量：{username} {orgName} {date} {time} {datetime} {userId}', 'input', NULL, 2, 0),
  ('watermark.fontSize',     '14',                'number',  'watermark', '字体大小(px)',   '水印文字大小，建议 12-20',              'number', NULL, 3, 0),
  ('watermark.opacity',      '0.06',              'number',  'watermark', '透明度',         '0-1 之间，越小越透明',                  'number', NULL, 4, 0),
  ('watermark.angle',        '-20',               'number',  'watermark', '旋转角度',       '水印倾斜角度，负数为逆时针',              'number', NULL, 5, 0),
  ('watermark.gap',          '200',               'number',  'watermark', '平铺间距(px)',   '水印单元之间的间距',                     'number', NULL, 6, 0);
```

### 4.4 后端接口设计

| 接口 | 方法 | 权限 | 说明 |
|------|------|------|------|
| `/system/config/group/{group}` | GET | 登录即可 | 获取指定分组的配置（前端水印渲染用） |
| `/system/config/list` | GET | `system:config:list` | 管理员查看所有配置（支持按分组筛选） |
| `/system/config` | PUT | `system:config:edit` | 管理员批量更新配置项 |
| `/system/config/{id}` | GET | `system:config:list` | 获取单条配置详情 |
| `/system/config/groups` | GET | `system:config:list` | 获取所有分组列表（用于 Tab 切换） |

### 4.5 管理前端页面设计

**菜单位置**：系统管理 → 系统配置

**页面布局**：

```
┌──────────────────────────────────────────────────┐
│  系统配置                             [保存修改]   │
├──────────────────────────────────────────────────┤
│                                                  │
│  [ 水印设置 ]  [ 安全策略 ]  [ 通知设置 ]  ...    │  ← Tab 分组
│  ─────────────────────────────────────           │
│                                                  │
│  水印开关          [  ✓ 开启  ]                  │  ← switch
│                                                  │
│  水印内容模板      [ {username} {date}      ]    │  ← input
│  说明：支持变量 {username} {orgName} {date} ...   │
│                                                  │
│  字体大小(px)      [ 14                          ]│  ← number
│                                                  │
│  透明度            [ 0.06                        ]│  ← number
│                                                  │
│  旋转角度          [ -20                         ]│  ← number
│                                                  │
│  平铺间距(px)      [ 200                         ]│  ← number
│                                                  │
└──────────────────────────────────────────────────┘
```

**关键机制**：

| 机制 | 说明 |
|------|------|
| 分组 Tab | 后端返回所有 `config_group`，前端动态生成 Tab 页签 |
| 表单控件映射 | 根据 `input_type` 字段自动渲染 `el-input` / `el-switch` / `el-input-number` 等 |
| 批量保存 | 修改后一次提交当前分组所有配置项 |
| 只读标记 | `is_readonly=1` 的项灰色显示，禁止编辑 |
| 实时预览 | 水印分组提供"预览"按钮，在当前页面即时预览效果 |

**后续扩展**：新增业务参数只需往 `sys_config` 表 INSERT 数据，管理页面自动渲染对应控件，**无需改代码**。

### 4.6 涉及文件

**后端**：

| 操作 | 文件 | 说明 |
|------|------|------|
| 新增 | SQL 建表 + 初始数据 | `sys_config` 表 |
| 新增 | `entity/SysConfig.java` | 实体类 |
| 新增 | `mapper/SysConfigMapper.java` + `.xml` | 数据层 |
| 新增 | `service/ISysConfigService.java` + `impl` | 业务层 |
| 新增 | `controller/SysConfigController.java` | 接口层（含 `@Log` + `@PreAuthorize`） |

**前端**：

| 操作 | 文件 | 说明 |
|------|------|------|
| 新增 | `api/system/config.js` | 配置 API |
| 新增 | `views/system/config/index.vue` | 系统配置管理页面 |
| 修改 | `router/` | 注册系统配置页面路由 |
| 修改 | 后端 `sys_menu` | 新增"系统配置"菜单项（需 INSERT） |
| 修改 | `locales/` | 系统配置相关中英文文案 |

---

## 五、功能三：页面水印（基于系统配置）

### 5.1 功能描述

在所有业务页面（Layout 内）覆盖半透明水印层。水印参数由管理员通过"系统配置"页面统一管理，用户端只读取配置进行渲染。

### 5.2 管控规则

| 规则 | 说明 |
|------|------|
| 开关控制 | **仅管理员**在系统配置页面操作，用户无法自行开启/关闭 |
| 内容定义 | **仅管理员**配置模板，用户无法修改 |
| 配置方式 | 管理员在"系统管理 → 系统配置 → 水印设置"中操作 |
| 配置存储 | `sys_config` 表，`config_group = 'watermark'` |
| 生效范围 | 所有 Layout 内页面；**登录页不显示** |

### 5.3 内容模板变量

| 变量 | 替换结果 | 示例 |
|------|---------|------|
| `{username}` | 当前用户姓名 | 张三 |
| `{orgName}` | 所属组织名称 | 咔咔商业管理 |
| `{date}` | 当前日期 | 2026-04-21 |
| `{time}` | 当前时间 | 14:30:25 |
| `{datetime}` | 日期 + 时间 | 2026-04-21 14:30 |
| `{userId}` | 用户ID | 1001 |

### 5.4 技术实现

| 技术点 | 方案 |
|--------|------|
| 水印生成 | Canvas API → `toDataURL()` → CSS `background-repeat` 平铺 |
| 覆盖层 | `position: fixed; pointer-events: none; z-index: 99999` |
| 暗色主题 | 亮色 `rgba(0,0,0,α)` / 暗色 `rgba(255,255,255,α)`，根据 `resolvedTheme` 动态切换 |
| 防删除 | `MutationObserver` 监听水印 DOM 变更，自动重建 |
| 配置加载 | 页面初始化时 `GET /system/config/group/watermark`，响应缓存避免重复请求 |

### 5.5 数据流

```
管理员                 sys_config 表                    用户前端
┌─────────────────┐   ┌──────────────┐   ┌──────────────────────┐
│ 系统配置页面      │   │ config_group │   │ Watermark 组件        │
│ → 水印设置 Tab   │   │ = watermark  │   │                      │
│                 │   │              │   │ 1. GET /config/group/ │
│ [开启] [保存]    │──→│ enabled=true │──→│    watermark          │
│ 模板: xxx [保存] │   │ content=xxx  │   │ 2. 替换模板变量        │
│ 字号: 14  [保存] │   │ fontSize=14  │   │ 3. Canvas 绘制        │
│ ...             │   │ ...          │   │ 4. 覆盖层渲染          │
└─────────────────┘   └──────────────┘   └──────────────────────┘
```

### 5.6 涉及文件

| 操作 | 文件 | 说明 |
|------|------|------|
| 新增 | `components/Watermark/index.vue` | 水印渲染组件 |
| 修改 | `layouts/index.vue` | 引入水印组件 |

---

## 六、整体文件变更清单

### 6.1 后端新增

```
backend/src/main/java/com/mallmanagesystem/
├── entity/SysConfig.java                          # 实体
├── mapper/SysConfigMapper.java                    # Mapper 接口
├── service/ISysConfigService.java                 # Service 接口
├── service/impl/SysConfigServiceImpl.java          # Service 实现
└── controller/SysConfigController.java             # Controller

backend/src/main/resources/mapper/
└── SysConfigMapper.xml                            # SQL 映射
```

### 6.2 后端修改

```
sys_menu 表 → INSERT 系统配置菜单项
```

### 6.3 前端新增

```
frontend/src/
├── components/MenuSearch/index.vue                # 菜单搜索弹窗
├── components/Watermark/index.vue                 # 水印渲染组件
├── api/system/config.js                           # 系统配置 API
└── views/system/config/index.vue                  # 系统配置管理页面
```

### 6.4 前端修改

```
frontend/src/
├── layouts/index.vue                              # 引入搜索 + 水印组件
├── locales/zh-CN/layout.js                        # 搜索相关中文
├── locales/zh-CN/system.js                        # 系统配置相关中文
├── locales/en-US/layout.js                        # 搜索相关英文
├── locales/en-US/system.js                        # 系统配置相关英文
├── router/ 或 后端菜单                             # 注册系统配置页面路由
└── package.json                                   # 新增 pinyin-match 依赖
```

### 6.5 不涉及的文件

- `DynamicMenu` — 不变
- `permission.js` — 不变
- `RouteBuilder.js` — 不变
- `settings.js` — 不变
- `stores/user.js` — 不变（仅被水印组件读取数据）

---

## 七、验收标准

### 7.1 菜单搜索

- [ ] 顶栏可见搜索图标，点击或 `Ctrl+K` 弹出搜索面板
- [ ] 输入中文关键词可匹配菜单
- [ ] 输入拼音全拼可匹配菜单（如 "kehu" → "客户管理"）
- [ ] 输入拼音首字母可匹配菜单（如 "kh" → "客户管理"）
- [ ] 搜索结果展示图标 + 标题 + 父级路径
- [ ] 支持鼠标点击和键盘（上下键 + Enter）跳转
- [ ] `Esc` / 点击外部关闭面板
- [ ] 无匹配时显示空状态提示
- [ ] 侧边栏折叠状态下搜索正常
- [ ] 暗色主题下搜索面板显示正常

### 7.2 系统配置管理

- [ ] 系统管理菜单下可见"系统配置"入口
- [ ] 页面按 `config_group` 分 Tab 展示
- [ ] 根据 `input_type` 自动渲染对应表单控件（switch/input/number 等）
- [ ] `is_readonly` 的配置项显示为只读
- [ ] 修改后保存成功，接口返回正确
- [ ] 操作写入操作日志（`@Log` 注解）
- [ ] 需要 `system:config:edit` 权限才能修改

### 7.3 页面水印

- [ ] 管理员开启水印后，所有 Layout 内页面显示水印
- [ ] 水印内容正确替换模板变量（用户名、日期等）
- [ ] 水印不遮挡、不影响任何页面交互
- [ ] 暗色主题下水印颜色自动适配
- [ ] 管理员关闭水印后，页面不显示水印
- [ ] 通过 DevTools 删除水印 DOM 后自动重建
- [ ] 登录页不显示水印
- [ ] 管理员修改参数后前端实时生效（无需刷新页面或仅刷新一次）

---

## 八、开发优先级建议

按依赖关系排序：

```
第1步：后端 sys_config 表 + MVC 链路              ← 水印和配置页面的基础
第2步：前端系统配置管理页面                         ← 依赖第1步的接口
第3步：前端水印组件 + Layout 集成                   ← 依赖第1步的接口
第4步：前端菜单搜索组件 + Layout 集成               ← 无后端依赖，可并行
```

> 步骤 3 和 4 可并行开发。
