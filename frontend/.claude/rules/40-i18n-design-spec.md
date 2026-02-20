# 多语言 (i18n) 开发规范

> 本项目已集成 vue-i18n v9，所有新增页面和功能**必须**遵循此规范进行国际化开发。

## 一、技术栈

| 组件 | 版本 | 说明 |
|------|------|------|
| vue-i18n | ^9.2.2 | Composition API 模式 (legacy: false) |
| Element Plus | 动态 locale | 通过 `<el-config-provider :locale>` 切换 |
| VxeTable | 动态 locale | 通过 `VxeUI.setLanguage()` 切换 |

## 二、语言包文件结构

```
src/locales/
├── index.js                  # i18n 实例创建 + setLocale() 函数
├── zh-CN/
│   ├── index.js              # 聚合所有模块 → 导出 messages['zh-CN']
│   ├── common.js             # 公共：操作词、布局、登录、标签页、系统标题
│   ├── menu.js               # 菜单名称映射（后端菜单名 → 中文显示）
│   ├── system.js             # 系统管理模块
│   ├── asset.js              # 资产管理模块
│   ├── config.js             # 配置枚举
│   ├── merchant.js           # 招商管理模块（最大，含 brand/info/policy/contract/...）
│   ├── workflow.js           # 工作流模块
│   └── operation.js          # 运营管理模块
├── en-US/
│   ├── index.js
│   ├── common.js
│   ├── menu.js
│   ├── system.js
│   ├── asset.js
│   ├── config.js
│   ├── merchant.js
│   ├── workflow.js
│   └── operation.js
```

**命名空间约定**：

| 前缀 | 用途 | 示例 |
|------|------|------|
| `common.*` | 通用操作词、状态、单位 | `t('common.save')`, `t('common.enable')` |
| `login.*` | 登录页专用 | `t('login.title')`, `t('login.usernameRequired')` |
| `layout.*` | 布局组件 | `t('layout.home')`, `t('layout.logout')` |
| `menu.*` | 菜单国际化映射 | `t('menu.系统管理', '系统管理')` |
| `system.*` | 系统管理子模块 | `t('system.user.title')` |
| `asset.*` | 资产管理 | `t('asset.building.title')` |
| `merchant.*` | 招商管理 | `t('merchant.brand.title')` |
| `workflow.*` | 工作流 | `t('workflow.todo.title')` |
| `operation.*` | 运营管理 | `t('operation.renovation.title')` |

## 三、页面开发流程

### 3.1 使用 `t()` 函数

```vue
<script setup>
import { useI18n } from 'vue-i18n'

const { t } = useI18n()
</script>

<template>
  <!-- 直接使用 -->
  <span>{{ t('merchant.brand.title') }}</span>

  <!-- 属性绑定 -->
  <el-input :placeholder="t('common.inputPlaceholder')" />

  <!-- 带参数 -->
  <span>{{ t('common.total', { total: 100 }) }}</span>
</template>
```

### 3.2 表单验证规则（必须用 computed）

验证消息需要响应语言切换，**禁止**使用 `reactive` 直接写死：

```javascript
// ✅ 正确：用 computed 包裹
const rules = computed(() => ({
  name: [
    { required: true, message: t('merchant.brand.brandNameRequired'), trigger: 'blur' }
  ]
}))

// ❌ 错误：reactive 中的 t() 只在初始化时执行一次
const rules = reactive({
  name: [
    { required: true, message: t('merchant.brand.brandNameRequired'), trigger: 'blur' }
  ]
})
```

### 3.3 下拉选项（必须用 computed）

下拉选项的 label 需要响应语言切换：

```javascript
// ✅ 正确
const statusOptions = computed(() => [
  { label: t('common.enable'), value: 1 },
  { label: t('common.disable'), value: 0 },
])

// ❌ 错误：语言切换后 label 不更新
const statusOptions = [
  { label: t('common.enable'), value: 1 },
  { label: t('common.disable'), value: 0 },
]
```

### 3.4 数据驱动配置文件中的 i18n

纯 JS 配置文件（非 `.vue` 组件）**不能**直接调用 `t()`，因为它们在模块加载时执行，此时 i18n 实例可能尚未初始化。

**解决方案**：在配置文件中存储 i18n key 字符串，在消费组件中调用 `t(key)`。

```javascript
// ✅ config/fieldGroups.js — 存储 key 字符串
export const FIELD_GROUPS = {
  basic: {
    title: 'merchant.policy.fg.groupBasic',   // i18n key
    fields: [
      { label: 'merchant.policy.fg.policyName', type: 'input' },
    ]
  }
}

// ✅ DynamicFieldGroup.vue — 渲染时翻译
<template>
  <span>{{ t(group.title) }}</span>
  <el-form-item :label="t(field.label)">
  <el-option :label="t(opt.label)" />
</template>
```

```javascript
// ❌ 错误：在配置文件中直接调用 t()
import { useI18n } from 'vue-i18n'
const { t } = useI18n()  // ❌ 模块加载时 i18n 未就绪，且不在 setup() 上下文
export const FIELD_GROUPS = {
  basic: { title: t('merchant.policy.fg.groupBasic') }
}
```

### 3.5 ElMessage / ElMessageBox 中使用

```javascript
// ✅ 正确
ElMessage.success(t('common.saveSuccess'))
ElMessageBox.confirm(t('common.deleteConfirm'), t('common.deleteTitle'))

// ❌ 错误：硬编码中文
ElMessage.success('保存成功')
```

## 四、添加新语言 Key 的步骤

### 4.1 确定 Key 命名

1. **查找已有 Key**：先在对应模块的语言包中查找是否已存在
2. **复用通用 Key**：操作词、状态词优先使用 `common.*`
3. **新增 Key 命名规则**：
   - 使用 camelCase：`brandNameRequired`
   - 按功能分组：`merchant.brand.xxxRequired`（验证）、`merchant.brand.addBrand`（弹窗标题）
   - 占位符前缀 `ph`：`phPolicyName`
   - 选项前缀 `opt`：`optRentFixed`
   - 组标题前缀 `group`：`groupBasic`

### 4.2 同步双语

**必须**同时在 `zh-CN/` 和 `en-US/` 对应文件中添加 Key，保持两者结构完全一致。

```javascript
// zh-CN/merchant.js
brand: {
  newField: '新字段',      // ← 新增
}

// en-US/merchant.js
brand: {
  newField: 'New Field',   // ← 同步新增
}
```

### 4.3 常用 Key 速查

| 场景 | Key | 中文 | 英文 |
|------|-----|------|------|
| 新增按钮 | `common.add` | 新增 | Add |
| 编辑按钮 | `common.edit` | 编辑 | Edit |
| 删除按钮 | `common.delete` | 删除 | Delete |
| 保存按钮 | `common.save` | 保存 | Save |
| 搜索按钮 | `common.search` | 搜索 | Search |
| 重置按钮 | `common.reset` | 重置 | Reset |
| 输入占位 | `common.inputPlaceholder` | 请输入 | Please enter |
| 选择占位 | `common.selectPlaceholder` | 请选择 | Please select |
| 删除确认 | `common.deleteConfirm` | 确定要删除吗？ | Are you sure to delete? |
| 保存成功 | `common.saveSuccess` | 保存成功 | Saved successfully |
| 删除成功 | `common.deleteSuccess` | 删除成功 | Deleted successfully |
| 启用 | `common.enable` | 启用 | Enable |
| 停用 | `common.disable` | 停用 | Disable |
| 状态 | `common.status` | 状态 | Status |
| 操作 | `common.operation` | 操作 | Action |
| 备注 | `common.remark` | 备注 | Remark |

## 五、菜单国际化

菜单标题从后端数据库获取（中文），前端通过映射表实现翻译：

```javascript
// src/locales/en-US/menu.js
export default {
  menu: {
    '系统管理': 'System',
    '用户管理': 'Users',
    '角色管理': 'Roles',
    // ...
  }
}
```

DynamicMenu 组件中使用 fallback 模式：
```javascript
t('menu.' + item.menuName, item.menuName)
// 找到映射 → 显示英文；找不到 → fallback 显示原文（中文）
```

**新增菜单时**：在 `zh-CN/menu.js` 和 `en-US/menu.js` 中同步添加条目。

## 六、Element Plus 组件注意事项

### 6.1 日期选择器语言

Element Plus 的日期选择器（月份名、星期名）通过 `<el-config-provider :locale>` 自动切换，无需额外处理。

### 6.2 分页组件语言

Element Plus 分页组件文字通过 locale 自动切换。VxeTable 分页组件通过 `VxeUI.setLanguage()` 切换。

### 6.3 表格空状态

```vue
<!-- Element Plus -->
<el-table :empty-text="t('common.noData')">

<!-- VxeTable -->
<vxe-table :empty-text="t('common.noData')">
```

## 七、不需要翻译的内容

以下内容**不需要**国际化处理：

1. **代码注释**：`// 获取商户列表` 等开发注释保持中文
2. **console.log 调试信息**：开发日志不翻译
3. **后端返回的业务数据**：商户名称、品牌名称等数据库中的业务数据
4. **后端 API 错误消息**：`response.message` 直接展示（后端返回什么显示什么）
5. **CSS class 名**
6. **纯数字占位符**：如 `'0.00'`, `'1'` 等

## 八、自查清单

新建功能页面时，逐项检查：

- [ ] 是否导入 `useI18n` 并解构 `t`
- [ ] 所有用户可见的中文文本是否使用 `t()` 替换
- [ ] 表单验证规则是否使用 `computed()` 包裹
- [ ] 下拉选项是否使用 `computed()` 包裹
- [ ] 是否同步添加了 `zh-CN` 和 `en-US` 两份语言 Key
- [ ] ElMessage/ElMessageBox 消息是否使用 `t()`
- [ ] 弹窗标题是否使用 `t()`
- [ ] 表格列标题是否使用 `t()`
- [ ] 空状态文本是否使用 `t()`
- [ ] 新增 Key 是否复用了已有的 `common.*` 通用 Key
