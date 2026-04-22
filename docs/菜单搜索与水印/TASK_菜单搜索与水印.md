# TASK — 菜单搜索 + 系统配置管理 + 页面水印

> 原子任务分解，按依赖顺序排列

---

## 任务依赖图

```mermaid
graph LR
    T1["T1 sys_config 建表"] --> T2["T2 后端 Entity+Mapper"]
    T2 --> T3["T3 后端 Service"]
    T3 --> T4["T4 后端 Controller"]

    T4 --> T5["T5 前端 config API"]
    T5 --> T6["T6 系统配置管理页面"]
    T5 --> T7["T7 Watermark 组件"]
    T7 --> T8["T8 Layout 集成水印"]
    T6 --> T9["T9 菜单+路由注册"]

    T10["T10 安装 pinyin-match"] --> T11["T11 MenuSearch 组件"]
    T11 --> T12["T12 Layout 集成搜索"]

    T13["T13 i18n 国际化"]

    style T1 fill:#f9f,stroke:#333
    style T10 fill:#bbf,stroke:#333
```

**并行线**：
- **主线**：T1 → T2 → T3 → T4 → T5 → T6 / T7 → T8 / T9
- **副线**：T10 → T11 → T12（与主线并行）
- **横切**：T13（配合各组件同步完成）

---

## T1：sys_config 建表 + 初始数据

### 输入契约
- 数据库连接可用
- CONSENSUS 文档中的表结构定义

### 输出契约
- `sys_config` 表创建成功
- 6 条水印初始数据插入成功
- 系统配置菜单项插入 `sys_menu` 成功

### 实现内容

1. 建表 SQL（字段见 CONSENSUS 文档 4.2 节）
2. 插入水印初始数据（6 条）
3. 插入系统配置菜单到 `sys_menu`：
   - menu_type = `C`（菜单）
   - parent_id = 系统管理目录的 ID
   - path = `/system/config`
   - component = `system/config/index`
   - icon = `Settings`
   - visible = `1`，status = `1`
   - perms 包含 `system:config:list`、`system:config:edit`
4. 插入对应的按钮权限（F 类型）：`system:config:list`、`system:config:edit`

### 验收标准
- [ ] `DESCRIBE sys_config` 返回正确表结构
- [ ] `SELECT * FROM sys_config WHERE config_group='watermark'` 返回 6 条数据
- [ ] 系统管理菜单下可见"系统配置"入口
- [ ] 管理员角色拥有 `system:config:list` 和 `system:config:edit` 权限

### 依赖：无

---

## T2：后端 Entity + Mapper

### 输入契约
- T1 完成的表结构
- 项目 Java 8 规范（不用 var、records 等）

### 输出契约
- `SysConfig.java` 实体类，字段与表结构对应
- `SysConfigMapper.java` 接口
- `SysConfigMapper.xml` 包含核心查询

### 实现内容

**SysConfig.java**：
- `@Data @TableName("sys_config")`
- 字段：id, configKey, configValue, valueType, configGroup, configLabel, configDesc, inputType, options, sortOrder, isReadonly, status, createBy, createTime, updateBy, updateTime, remark
- `@TableId(type = IdType.ASSIGN_ID)` for id

**SysConfigMapper.java**：
- `extends BaseMapper<SysConfig>`

**SysConfigMapper.xml**：
- `selectByGroup(String group)` — 按分组查询启用的配置
- `selectGroups()` — 获取所有分组名
- `selectByKeys(List<String> keys)` — 按多个 key 查询
- `updateValueByKey(String key, String value, String updateBy)` — 更新单个配置值

### 验收标准
- [ ] 编译通过（`mvn compile`）
- [ ] 实体字段与数据库列一一对应

### 依赖：T1

---

## T3：后端 Service 层

### 输入契约
- T2 的 Mapper 接口

### 输出契约
- `ISysConfigService.java` 接口
- `SysConfigServiceImpl.java` 实现类

### 实现内容

```java
public interface ISysConfigService extends IService<SysConfig> {
    List<SysConfig> getByGroup(String group);
    List<SysConfig> listAll(String group);
    List<String> getGroups();
    void batchUpdate(List<SysConfig> items, String operator);
}
```

**SysConfigServiceImpl**：
- `@Slf4j @Service @RequiredArgsConstructor`
- `getByGroup`：调用 mapper.selectByGroup
- `listAll`：支持按 group 过滤，不过滤则返回全部
- `getGroups`：调用 mapper.selectGroups
- `batchUpdate`：遍历更新，校验 isReadonly=1 的跳过

### 验收标准
- [ ] 编译通过
- [ ] batchUpdate 不会更新 is_readonly=1 的配置项

### 依赖：T2

---

## T4：后端 Controller 层

### 输入契约
- T3 的 Service 接口

### 输出契约
- `SysConfigController.java`，包含 4 个接口

### 实现内容

| 接口 | 方法 | 权限 |
|------|------|------|
| `GET /system/config/group/{group}` | getByGroup | 登录即可 |
| `GET /system/config/list` | list | `system:config:list` |
| `GET /system/config/groups` | getGroups | `system:config:list` |
| `PUT /system/config` | batchUpdate | `system:config:edit` + `@Log` |

- 公开接口（getByGroup）仅返回 configKey + configValue，不暴露 valueType / inputType 等管理字段
- batchUpdate 加 `@Log(module="系统配置", function="修改配置", ...)`
- 使用 `SecurityContextHolder` 获取当前用户名作为 updateBy

### 验收标准
- [ ] 编译通过
- [ ] 启动后 curl 可访问 GET /system/config/group/watermark（带 token）
- [ ] PUT /system/config 返回 403（无权限时）
- [ ] 修改操作写入 sys_operation_log

### 依赖：T3

---

## T5：前端 config API

### 输入契约
- T4 的接口定义

### 输出契约
- `api/system/config.js`，封装 4 个 API 方法

### 实现内容

```js
import request from '@/utils/request'

export function getConfigByGroup(group) {
  return request({ url: `/system/config/group/${group}`, method: 'get' })
}

export function getConfigList(group) {
  return request({ url: '/system/config/list', method: 'get', params: { group } })
}

export function getConfigGroups() {
  return request({ url: '/system/config/groups', method: 'get' })
}

export function batchUpdateConfig(data) {
  return request({ url: '/system/config', method: 'put', data })
}
```

### 验收标准
- [ ] 4 个方法可正常调用
- [ ] 使用项目的 `request` 工具（自动带 token）

### 依赖：T4

---

## T6：系统配置管理页面

### 输入契约
- T5 的 API 方法
- CONSENSUS 中的页面交互设计

### 输出契约
- `views/system/config/index.vue`，完整的配置管理页面

### 实现内容

1. **页面结构**：
   - 顶部：页面标题 + 保存按钮
   - Tab 栏：动态渲染 config_group 列表
   - 表单区：根据 inputType 自动渲染控件
   - 每个配置项下方显示 configDesc 说明文字

2. **核心逻辑**：
   - `onMounted`：获取 groups → 加载第一个 group 的配置
   - 切换 Tab：重新加载对应 group 的配置
   - 保存：收集当前 group 表单值 → batchUpdateConfig → ElMessage
   - 只读项禁用编辑

3. **表单控件映射**（见 DESIGN 4.3 节）：
   - `switch` → `el-switch`（active-value="true" inactive-value="false"）
   - `number` → `el-input-number`
   - `textarea` → `el-input type="textarea"`
   - `select` → `el-select`（options JSON 解析）
   - `input` → `el-input`

4. **遵循规范**：
   - 使用 Lucide Icons
   - Dialog/Drawer 内下拉组件加 `:teleported="false"`（如有）
   - CSS 变量体系适配主题

### 验收标准
- [ ] 页面按 Tab 分组展示配置
- [ ] switch/input/number 各控件正确渲染
- [ ] 只读项灰色显示不可编辑
- [ ] 保存成功后 ElMessage 提示
- [ ] 暗色主题下显示正常

### 依赖：T5

---

## T7：Watermark 水印组件

### 输入契约
- T5 的 `getConfigByGroup` 方法
- `userStore` 提供用户信息
- `settingsStore.resolvedTheme` 提供主题状态

### 输出契约
- `components/Watermark/index.vue`，全屏水印覆盖层

### 实现内容

1. **配置加载**：`onMounted` 调用 `getConfigByGroup('watermark')`，解析为配置 Map
2. **模板变量替换**：将 `{username}` 等替换为 userStore 对应数据
3. **Canvas 绘制**：
   - 创建离屏 Canvas（尺寸由 gap 决定）
   - 设置字体、透明度、旋转角度
   - 绘制替换后的水印文本
   - `toDataURL()` 生成 base64 图片
4. **覆盖层渲染**：
   - `position: fixed; top:0; left:0; width:100%; height:100%`
   - `background-image: url(base64); background-repeat: repeat`
   - `pointer-events: none; z-index: 99999`
   - 挂载到 `.app-wrapper` 内部
5. **MutationObserver**：监听覆盖层被删除/属性变更，自动重建
6. **主题响应**：watch `resolvedTheme`，变化时重新绘制（切换文字颜色）
7. **enabled=false**：不渲染覆盖层

### 验收标准
- [ ] enabled=true 时页面显示水印
- [ ] 水印文字正确显示用户名和日期
- [ ] 页面交互不受影响（点击、滚动正常）
- [ ] 暗色主题下水印为白色、亮色下为黑色
- [ ] enabled=false 时不渲染
- [ ] DevTools 删除水印后自动重建

### 依赖：T5

---

## T8：Layout 集成水印

### 输入契约
- T7 的 Watermark 组件

### 输出契约
- `layouts/index.vue` 中引入并渲染 Watermark

### 实现内容

```vue
import Watermark from '@/components/Watermark/index.vue'

<!-- 在 .app-wrapper 内部，main-container 同级 -->
<Watermark />
```

### 验收标准
- [ ] 登录后进入 Layout 页面时水印自动加载
- [ ] 登录页不显示水印

### 依赖：T7

---

## T9：菜单 + 路由注册

### 输入契约
- T6 的系统配置页面组件
- T1 已插入 sys_menu 数据

### 输出契约
- 系统配置页面可通过侧边栏菜单访问

### 实现内容

1. 确认后端 sys_menu 已正确插入（T1 完成）
2. 确认 RouteBuilder 能正确解析 component = `system/config/index` 并加载对应 Vue 组件
3. 如 RouteBuilder 有特殊路径映射逻辑，需确认兼容

### 验收标准
- [ ] 侧边栏"系统管理"下可见"系统配置"菜单
- [ ] 点击菜单跳转到系统配置页面，页面正常渲染
- [ ] 无 `system:config:list` 权限的菜单不显示该入口

### 依赖：T6、T1

---

## T10：安装 pinyin-match

### 输入契约
- 前端项目 package.json

### 输出契约
- `pinyin-match` 安装成功

### 实现内容

```bash
cd frontend && npm install pinyin-match
```

### 验收标准
- [ ] `package.json` 中出现 `pinyin-match` 依赖
- [ ] `import pinyinMatch from 'pinyin-match'` 不报错

### 依赖：无（可与 T1 并行）

---

## T11：MenuSearch 搜索组件

### 输入契约
- `pinyin-match` 已安装（T10）
- `permissionStore.routes` 可用
- CONSENSUS 中的交互设计

### 输出契约
- `components/MenuSearch/index.vue`

### 实现内容

1. **搜索入口**：Navbar 中一个小图标按钮，点击弹出搜索面板
2. **面板 UI**：居中固定定位浮层，搜索框 + 结果列表 + 底部快捷键提示
3. **数据构建**：
   - 递归遍历 `permissionStore.routes`
   - 提取每项的 title（走 i18n）、fullPath、icon、面包屑路径
   - 构建扁平数组作为搜索数据源
4. **搜索逻辑**：
   - `watch(keyword)` 实时过滤
   - 先 `title.includes(keyword)` 中文匹配
   - 再 `pinyinMatch.match(title, keyword)` 拼音匹配
   - 结果高亮匹配字符
5. **键盘交互**：
   - `Ctrl+K` 打开（全局注册 keydown 监听）
   - `↑` / `↓` 移动选中索引
   - `Enter` 跳转 `router.push(path)`
   - `Esc` 关闭
6. **样式**：
   - CSS 变量适配主题
   - 最大高度限制 + 滚动
   - 选中项高亮背景

### 验收标准
- [ ] 搜索图标在 Navbar 可见
- [ ] `Ctrl+K` 弹出搜索面板
- [ ] 中文输入匹配正确
- [ ] 拼音首字母匹配正确（"kh" → "客户管理"）
- [ ] 拼音全拼匹配正确（"kehu" → "客户管理"）
- [ ] 键盘上下键 + Enter 可导航和跳转
- [ ] `Esc` 关闭面板
- [ ] 无结果时显示空状态
- [ ] 暗色主题正常

### 依赖：T10

---

## T12：Layout 集成搜索

### 输入契约
- T11 的 MenuSearch 组件

### 输出契约
- `layouts/index.vue` 中引入 MenuSearch

### 实现内容

```vue
import MenuSearch from '@/components/MenuSearch/index.vue'

<!-- 在 navbar-left 内，面包屑之后 -->
<div class="navbar-left">
  <el-breadcrumb ...>...</el-breadcrumb>
  <MenuSearch />
</div>
```

### 验收标准
- [ ] 搜索图标出现在面包屑右侧
- [ ] `Ctrl+K` 可触发搜索面板
- [ ] 不影响面包屑和 Navbar 其他组件

### 依赖：T11

---

## T13：i18n 国际化

### 输入契约
- 各组件中使用的文案 key

### 输出契约
- 中英文文案文件更新

### 实现内容

**zh-CN/layout.js** 新增：
```
menuSearch.placeholder: '搜索菜单...'
menuSearch.noResult: '未找到匹配的菜单'
menuSearch.hint: '↑↓ 导航  Enter 确认  Esc 关闭'
menuSearch.shortcut: 'Ctrl+K'
```

**en-US/layout.js** 新增：
```
menuSearch.placeholder: 'Search menus...'
menuSearch.noResult: 'No matching menus found'
menuSearch.hint: '↑↓ Navigate  Enter Confirm  Esc Close'
menuSearch.shortcut: 'Ctrl+K'
```

**zh-CN/system.js** 新增系统配置页面文案

**en-US/system.js** 新增系统配置页面文案

### 验收标准
- [ ] 搜索面板中文/英文切换正确
- [ ] 系统配置页面文案完整

### 依赖：T6、T11（可边开发边补充）

---

## 执行顺序建议

| 批次 | 任务 | 说明 |
|------|------|------|
| **Batch 1** | T1 + T10 | 建表 + 安装依赖（并行） |
| **Batch 2** | T2 → T3 → T4 | 后端 MVC 链路（串行） |
| **Batch 3** | T5 + T11 | 前端 API + 搜索组件（并行） |
| **Batch 4** | T6 + T7 | 配置页面 + 水印组件（并行，均依赖 T5） |
| **Batch 5** | T8 + T12 + T9 + T13 | Layout 集成 + 路由注册 + i18n（收尾） |
