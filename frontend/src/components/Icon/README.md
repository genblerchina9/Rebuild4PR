# Lucide Icons 使用指南

## 安装

```bash
npm install lucide-vue-next
```

## 基础用法

### 1. 使用 Icon 包装组件（推荐）

```vue
<template>
  <!-- 基础用法 -->
  <Icon name="User" />

  <!-- 自定义大小 -->
  <Icon name="Settings" :size="24" />

  <!-- 自定义颜色 -->
  <Icon name="Home" color="#409EFF" />

  <!-- 调整线条粗细 -->
  <Icon name="Search" :stroke-width="2.5" />

  <!-- 组合使用 -->
  <Icon name="Bell" :size="20" color="#F56C6C" :stroke-width="2" />
</template>

<script setup>
import Icon from '@/components/Icon/index.vue'
</script>
```

### 2. 直接使用图标组件

```vue
<template>
  <!-- 直接导入使用 -->
  <User :size="20" />
  <Settings :size="24" color="#409EFF" />
</template>

<script setup>
import { User, Settings } from 'lucide-vue-next'
</script>
```

### 3. 全局注册的常用图标

以下图标已在 main.js 中全局注册，可以直接使用：

- User
- Settings
- Home
- Menu
- X
- Search
- Bell
- ChevronDown
- ChevronRight
- ChevronLeft
- LogOut
- FileText
- Check
- XCircle
- Eye
- EyeOff

```vue
<template>
  <!-- 全局注册的图标无需导入 -->
  <User :size="20" />
  <Settings :size="24" />
</template>
```

## 常用图标列表

### 导航类
- `Menu` - 菜单
- `Home` - 首页
- `ChevronDown` - 向下箭头
- `ChevronUp` - 向上箭头
- `ChevronLeft` - 向左箭头
- `ChevronRight` - 向右箭头

### 用户类
- `User` - 用户
- `Users` - 用户群组
- `LogOut` - 登出
- `LogIn` - 登录

### 操作类
- `Settings` - 设置
- `Search` - 搜索
- `Edit` - 编辑
- `Trash` - 删除
- `Plus` - 添加
- `Save` - 保存
- `RefreshCw` - 刷新

### 状态类
- `Check` - 成功/勾选
- `X` - 关闭/取消
- `XCircle` - 错误
- `AlertCircle` - 警告
- `Info` - 信息
- `Bell` - 通知

### 文件类
- `FileText` - 文档
- `Folder` - 文件夹
- `Download` - 下载
- `Upload` - 上传

### 显示类
- `Eye` - 显示
- `EyeOff` - 隐藏

## 图标尺寸建议

- **小图标**: 16px (按钮内、表格操作)
- **默认图标**: 20px (导航菜单、列表项)
- **中等图标**: 24px (页面标题、表单标签)
- **大图标**: 32px+ (空状态、重点展示)

## 颜色建议

使用项目定义的 CSS 变量：

```vue
<Icon name="User" color="var(--el-text-color-primary)" />
<Icon name="Settings" color="var(--el-color-primary)" />
<Icon name="Bell" color="var(--el-color-warning)" />
```

## 查找更多图标

访问 [Lucide Icons 官网](https://lucide.dev/icons/) 查看所有可用图标。

## 迁移说明

从 Element Plus Icons 迁移到 Lucide Icons 时，图标名称可能不同：

| Element Plus | Lucide |
|-------------|--------|
| el-icon-user | User |
| el-icon-setting | Settings |
| el-icon-search | Search |
| el-icon-close | X |
| el-icon-check | Check |
| el-icon-warning | AlertTriangle |
| el-icon-info | Info |
| el-icon-bell | Bell |
