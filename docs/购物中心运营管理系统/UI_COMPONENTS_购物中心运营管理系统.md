# UI_COMPONENTS_购物中心运营管理系统

## 组件设计概述

本文档定义了购物中心运营管理系统的组件设计规范，基于扁平化Material风格，为前端开发提供详细的组件设计指导和实现规范。

## 基础组件设计

### 1. 按钮组件 (Button)

#### 按钮类型设计

```mermaid
graph TB
    subgraph "按钮类型 Button Types"
        A[主要按钮 Primary]
        B[次要按钮 Secondary]
        C[文本按钮 Text]
        D[链接按钮 Link]
        E[图标按钮 Icon]
        F[危险按钮 Danger]
    end

    subgraph "按钮状态 Button States"
        G[默认状态 Default]
        H[悬停状态 Hover]
        I[激活状态 Active]
        J[禁用状态 Disabled]
        K[加载状态 Loading]
    end

    A --> G
    A --> H
    B --> G
    C --> G
    D --> G
    E --> G
```

#### 按钮尺寸规范

```scss
// 按钮尺寸组件
.btn-xs {
  height: 28px;
  padding: 4px 12px;
  font-size: 12px;
}

.btn-sm {
  height: 32px;
  padding: 6px 16px;
  font-size: 13px;
}

.btn-md {
  height: 40px;
  padding: 8px 24px;
  font-size: 14px;
}

.btn-lg {
  height: 48px;
  padding: 12px 32px;
  font-size: 16px;
}
```

### 2. 输入框组件 (Input)

#### 输入框类型

```mermaid
graph LR
    subgraph "输入框类型 Input Types"
        A[文本输入框 Text]
        B[密码输入框 Password]
        C[数字输入框 Number]
        D[搜索输入框 Search]
        E[文本域 Textarea]
        F[富文本编辑器 Rich Text]
    end

    subgraph "输入框状态 Input States"
        G[默认状态 Default]
        H[聚焦状态 Focus]
        I[错误状态 Error]
        J[禁用状态 Disabled]
        K[只读状态 Readonly]
    end
```

#### 输入框组合

```mermaid
graph TB
    subgraph "输入框组合 Input Group"
        A[前置图标组合]
        B[后置按钮组合]
        C[前后缀组合]
        D[搜索框组合]
    end

    subgraph "A: 前置图标组合"
        A1[图标 20px]
        A2[输入框 auto]
    end

    subgraph "B: 后置按钮组合"
        B1[输入框 auto]
        B2[清除按钮 20px]
        B3[搜索按钮 32px]
    end

    A1 --> A2
    B1 --> B2
    B2 --> B3
```

### 3. 选择器组件 (Select)

#### 选择器类型

```mermaid
graph TB
    subgraph "选择器类型 Select Types"
        A[单选下拉框 Single Select]
        B[多选下拉框 Multi Select]
        C[搜索下拉框 Searchable Select]
        D[级联选择器 Cascader]
        E[树形选择器 Tree Select]
    end

    subgraph "选择器状态 Select States"
        F[默认状态 Default]
        G[展开状态 Expanded]
        H[聚焦状态 Focus]
        I[禁用状态 Disabled]
        J[错误状态 Error]
    end
```

#### 下拉框结构

```mermaid
graph TB
    subgraph "下拉框组件 Select Component"
        A[选择器容器]
        B[选中值显示]
        C[下拉箭头]
        D[下拉面板]
        E[选项列表]
        F[搜索输入框]
    end

    subgraph "选项列表结构"
        E1[选项项 Item]
        E2[选项图标 Icon]
        E3[选项文本 Text]
        E4[选中勾选 Check]
        E5[禁用状态 Disabled]
    end
```

## 表单组件设计

### 1. 表单容器 (Form)

#### 表单布局

```mermaid
graph TB
    subgraph "表单容器 Form Container"
        A[表单标题]
        B[表单描述]
        C[字段区域]
        D[操作区域]
    end

    subgraph "C: 字段区域"
        C1[基础信息区]
        C2[详细信息区]
        C3[附件上传区]
        C4[备注信息区]
    end

    subgraph "字段分组"
        E[分组标题]
        F[字段列表]
        G[分组边框]
    end

    A --> C
    B --> C
    C --> D
    C1 --> E
    E --> F
    F --> G
```

#### 表单验证设计

```mermaid
graph LR
    subgraph "表单验证 Form Validation"
        A[实时验证]
        B[提交验证]
        C[自定义验证]
        D[异步验证]
    end

    subgraph "验证结果展示"
        E[成功状态]
        F[警告状态]
        G[错误状态]
        H[加载状态]
    end

    subgraph "验证提示类型"
        I[字段级提示]
        J[表单级提示]
        K[全局提示]
    end
```

### 2. 文件上传组件 (Upload)

#### 上传组件类型

```mermaid
graph TB
    subgraph "文件上传类型 Upload Types"
        A[点击上传 Button Upload]
        B[拖拽上传 Drag Upload]
        C[图片预览 Image Upload]
        D[批量上传 Multiple Upload]
        E[大文件上传 Chunk Upload]
    end

    subgraph "上传状态 Upload States"
        F[等待上传 Waiting]
        G[上传中 Uploading]
        H[上传成功 Success]
        I[上传失败 Error]
        J[已上传 Uploaded]
    end
```

#### 图片上传组件

```mermaid
graph LR
    subgraph "图片上传组件 Image Upload"
        A[上传区域]
        B[预览区域]
        C[操作按钮]
        D[进度显示]
    end

    subgraph "A: 上传区域"
        A1[点击上传按钮]
        A2[拖拽区域]
        A3[上传提示文字]
    end

    subgraph "B: 预览区域"
        B1[图片列表]
        B2[缩略图]
        B3[删除按钮]
        B4[预览按钮]
    end

    A --> B
    B --> C
    A --> D
```

## 数据展示组件设计

### 1. 表格组件 (Table)

#### 表格结构设计

```mermaid
graph TB
    subgraph "表格组件 Table Component"
        A[表格容器]
        B[表头区域]
        C[表格内容]
        D[表格分页]
        E[工具栏]
    end

    subgraph "表头区域 Header"
        B1[固定表头]
        B2[排序图标]
        B3[筛选按钮]
        B4[列设置按钮]
    end

    subgraph "表格内容 Body"
        C1[表格行]
        C2[数据列]
        C3[操作列]
        C4[选择框列]
    end

    subgraph "工具栏 Toolbar"
        E1[搜索框]
        E2[筛选器]
        E3[批量操作]
        E4[导出按钮]
    end

    A --> B
    B --> C
    A --> E
    C --> D
```

#### 表格行状态设计

```mermaid
graph LR
    subgraph "表格行状态 Row States"
        A[默认行 Default]
        B[悬停行 Hover]
        C[选中行 Selected]
        D[禁用行 Disabled]
        E[展开行 Expanded]
    end

    subgraph "数据状态显示"
        F[正常状态 Normal]
        G[警告状态 Warning]
        H[错误状态 Error]
        I[成功状态 Success]
    end

    subgraph "状态标识方式"
        J[颜色标识]
        K[图标标识]
        L[文字标签]
        M[背景填充]
    end
```

### 2. 卡片组件 (Card)

#### 卡片结构设计

```mermaid
graph TB
    subgraph "卡片组件 Card Component"
        A[卡片容器]
        B[卡片头部]
        C[卡片内容]
        D[卡片底部]
    end

    subgraph "B: 卡片头部"
        B1[标题文字]
        B2[副标题]
        B3[操作按钮]
        B4[状态标签]
    end

    subgraph "C: 卡片内容"
        C1[文本内容]
        C2[图片内容]
        C3[图表内容]
        C4[列表内容]
    end

    subgraph "D: 卡片底部"
        D1[操作按钮组]
        D2[链接文字]
        D3[时间信息]
        D4[作者信息]
    end

    A --> B
    B --> C
    C --> D
```

#### 卡片类型

```mermaid
graph LR
    subgraph "卡片类型 Card Types"
        A[基础卡片 Basic]
        B[图片卡片 Image]
        C[统计卡片 Stats]
        D[列表卡片 List]
        E[表单卡片 Form]
    end

    subgraph "C: 统计卡片设计"
        C1[数值显示]
        C2[趋势指示]
        C3[对比数据]
        C4[迷你图表]
    end
```

### 3. 标签组件 (Tag)

#### 标签类型

```mermaid
graph TB
    subgraph "标签类型 Tag Types"
        A[状态标签 Status]
        B[分类标签 Category]
        C[数量标签 Number]
        D[操作标签 Action]
        E[等级标签 Level]
    end

    subgraph "标签样式 Tag Styles"
        F[实心标签 Solid]
        G[空心标签 Outline]
        H[圆角标签 Rounded]
        I[方角标签 Square]
    end

    subgraph "标签尺寸 Tag Sizes"
        J[小标签 Small]
        K[中标签 Medium]
        L[大标签 Large]
    end
```

## 反馈组件设计

### 1. 对话框组件 (Dialog)

#### 对话框结构

```mermaid
graph TB
    subgraph "对话框组件 Dialog Component"
        A[遮罩层]
        B[对话框容器]
        C[对话框头部]
        D[对话框内容]
        E[对话框底部]
        F[关闭按钮]
    end

    subgraph "对话框类型 Dialog Types"
        G[确认对话框 Confirm]
        H[输入对话框 Input]
        I[表单对话框 Form]
        J[详情对话框 Detail]
        K[警告对话框 Warning]
    end

    subgraph "对话框尺寸 Dialog Sizes"
        L[小型对话框 Small]
        M[中型对话框 Medium]
        N[大型对话框 Large]
        O[全屏对话框 Full]
    end

    A --> B
    B --> C
    B --> D
    B --> E
    B --> F
```

### 2. 消息提示组件 (Message)

#### 消息类型

```mermaid
graph LR
    subgraph "消息类型 Message Types"
        A[成功消息 Success]
        B[警告消息 Warning]
        C[错误消息 Error]
        D[信息消息 Info]
    end

    subgraph "消息位置 Message Positions"
        E[顶部消息 Top]
        F[中间消息 Center]
        G[底部消息 Bottom]
        H[右上消息 Top-Right]
    end

    subgraph "消息样式 Message Styles"
        I[普通消息 Normal]
        J[图标消息 Icon]
        K[带关闭消息 Closable]
        L[带进度消息 Progress]
    end
```

### 3. 加载组件 (Loading)

#### 加载类型

```mermaid
graph LR
    subgraph "加载类型 Loading Types"
        A[加载指示器 Spinner]
        B[进度条 Progress]
        C[骨架屏 Skeleton]
        D[全屏加载 Fullscreen]
        E[按钮加载 Button]
    end

    subgraph "加载样式 Loading Styles"
        F[圆形加载 Circle]
        G[点状加载 Dots]
        H[条状加载 Bars]
        I[波纹加载 Ripple]
    end
```

## 导航组件设计

### 1. 菜单组件 (Menu)

#### 菜单结构

```mermaid
graph TB
    subgraph "菜单组件 Menu Component"
        A[菜单容器]
        B[菜单项]
        C[子菜单]
        D[菜单分隔线]
        E[菜单图标]
        F[菜单文字]
    end

    subgraph "菜单类型 Menu Types"
        G[侧边菜单 Sidebar]
        H[顶部菜单 Top]
        I[下拉菜单 Dropdown]
        J[面包屑菜单 Breadcrumb]
    end

    subgraph "菜单项状态 Item States"
        K[默认状态 Default]
        L[激活状态 Active]
        M[悬停状态 Hover]
        N[禁用状态 Disabled]
        O[展开状态 Expanded]
    end
```

#### 侧边导航设计

```mermaid
graph LR
    subgraph "侧边导航 Sidebar Navigation"
        A[导航容器]
        B[Logo区域]
        C[菜单列表]
        D[用户区域]
        E[折叠按钮]
    end

    subgraph "菜单层级结构"
        F[一级菜单]
        G[二级菜单]
        H[三级菜单]
        I[菜单展开图标]
    end

    A --> B
    B --> C
    C --> D
    A --> E
    F --> G
    G --> H
    F --> I
    G --> I
```

### 2. 步骤条组件 (Steps)

#### 步骤条结构

```mermaid
graph LR
    subgraph "步骤条组件 Steps Component"
        A[步骤容器]
        B[步骤节点]
        C[连接线]
        D[步骤描述]
        E[步骤图标]
        F[步骤编号]
    end

    subgraph "步骤状态 Step States"
        G[等待状态 Wait]
        H[进行状态 Process]
        I[完成状态 Finish]
        J[错误状态 Error]
        K[禁用状态 Disabled]
    end

    subgraph "步骤条类型 Step Types"
        L[水平步骤条 Horizontal]
        M[垂直步骤条 Vertical]
        N[简约步骤条 Simple]
        O[导航步骤条 Navigation]
    end
```

## 图表组件设计

### 1. 基础图表组件

#### 图表类型

```mermaid
graph TB
    subgraph "图表类型 Chart Types"
        A[折线图 Line]
        B[柱状图 Bar]
        C[饼图 Pie]
        D[面积图 Area]
        E[散点图 Scatter]
        F[雷达图 Radar]
        G[仪表盘 Gauge]
    end

    subgraph "组合图表 Composite Charts"
        H[混合图表 Mixed]
        I[堆叠图表 Stacked]
        J[多轴图表 Multi-Axis]
    end

    subgraph "图表配置 Chart Config"
        K[响应式配置]
        L[动画配置]
        M[交互配置]
        N[主题配置]
        O[数据更新配置]
    end
```

### 2. 统计卡片组件

#### 统计卡片结构

```mermaid
graph TB
    subgraph "统计卡片 Stats Card"
        A[卡片容器]
        B[统计数值]
        C[趋势指示]
        D[对比数据]
        E[迷你图表]
        F[图标展示]
        G[时间信息]
    end

    subgraph "趋势指示类型"
        H[上升趋势 Up]
        I[下降趋势 Down]
        J[平稳趋势 Stable]
        K[百分比增长]
        L[数值变化]
    end

    A --> B
    A --> C
    A --> D
    A --> E
    A --> F
    A --> G
    C --> H
    C --> I
    C --> J
    C --> K
    C --> L
```

---

**组件设计完成时间**: 2025-10-25
**设计风格**: 扁平化Material Design
**组件库**: 基于Element Plus扩展
**下一步**: 开始前端组件开发实现