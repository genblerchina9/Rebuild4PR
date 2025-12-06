# UI_WIREFRAME_购物中心运营管理系统

## 线框图概述

本文档使用Mermaid图表创建购物中心运营管理系统的核心页面线框图，采用扁平化Material风格，重点展示管理后台主界面导航、数据管理和列表页面、业务流程和表单页面。

## 登录页面线框图

### 登录页面布局

```mermaid
graph TB
    subgraph "登录页面 Login Page"
        A[页面容器]
    end

    subgraph "A: 页面容器"
        B[背景装饰层]
        C[登录卡片容器]
        D[系统Logo]
    end

    subgraph "B: 背景装饰层"
        B1[左侧装饰图案]
        B2[右侧装饰图案]
        B3[顶部渐变背景]
    end

    subgraph "C: 登录卡片容器"
        E[卡片标题区]
        F[表单输入区]
        G[操作按钮区]
        H[底部链接区]
    end

    subgraph "F: 表单输入区"
        F1[用户名输入框]
        F2[密码输入框]
        F3[验证码输入框]
        F4[记住密码选项]
    end

    subgraph "G: 操作按钮区"
        G1[登录按钮]
        G2[忘记密码链接]
    end

    B1 --> C
    B2 --> C
    B3 --> C
    C --> E
    E --> F
    F --> G
    F --> H
    G --> H
```

### 登录页面组件设计

```mermaid
graph LR
    subgraph "输入框组件 Input Component"
        A[图标区域 20px]
        B[输入区域 auto]
        C[清除按钮 20px]
        D[验证状态图标 16px]
    end

    A --> B
    B --> C
    B --> D

    subgraph "输入框状态 States"
        E[默认状态]
        F[聚焦状态]
        G[错误状态]
        H[禁用状态]
    end
```

## 主界面布局线框图

### 主界面整体布局

```mermaid
graph TB
    subgraph "主界面布局 Main Layout"
        A[顶部导航栏 64px]
        B[侧边导航栏 240px]
        C[主内容区域]
        D[内容标题栏 60px]
        E[内容主体区]
        F[底部状态栏 32px]
    end

    subgraph "A: 顶部导航栏"
        A1[左侧Logo区 200px]
        A2[中间面包屑 auto]
        A3[右侧功能区 400px]
    end

    subgraph "A3: 右侧功能区"
        A31[通知中心]
        A32[用户菜单]
        A33[全屏切换]
        A34[主题切换]
    end

    subgraph "B: 侧边导航栏"
        B1[折叠按钮]
        B2[系统Logo]
        B3[主导航菜单]
        B4[用户信息卡片]
    end

    subgraph "B3: 主导航菜单"
        B31[系统管理模块]
        B32[资产管理模块]
        B33[招商管理模块]
        B34[合同管理模块]
        B35[营运管理模块]
        B36[缴费管理模块]
        B37[能源计量模块]
        B38[报表查询模块]
    end

    subgraph "D: 内容标题栏"
        D1[页面标题]
        D2[描述文字]
        D3[操作按钮组]
    end

    A --> C
    B --> C
    C --> D
    D --> E
    E --> F
```

### 仪表盘布局线框图

```mermaid
graph TB
    subgraph "仪表盘布局 Dashboard Layout"
        A[顶部统计卡片区 120px]
        B[中间图表区域 300px]
        C[底部数据表格区 auto]
    end

    subgraph "A: 顶部统计卡片 - 4列"
        A1[总资产数量卡片]
        A2[已出租率卡片]
        A3[本月收入卡片]
        A4[商户数量卡片]
    end

    subgraph "A1: 资产数量卡片"
        A11[资产图标 24px]
        A12[数量文字 32px]
        A13[环比增长 14px]
        A14[趋势箭头图标]
    end

    subgraph "B: 中间图表区域 - 2列"
        B1[出租趋势图区域 280px]
        B2[业态分布图区域 280px]
    end

    subgraph "B1: 出租趋势图"
        B11[图表标题栏]
        B12[时间切换按钮组]
        B13[折线图图表区]
        B14[图例说明]
    end

    subgraph "C: 底部数据表格"
        C1[表格标题栏]
        C2[表格内容区]
        C3[表格分页区]
    end

    A --> B
    B --> C
```

## 列表页面线框图

### 通用列表页面布局

```mermaid
graph TB
    subgraph "列表页面布局 List Layout"
        A[页面标题栏 60px]
        B[操作工具栏 64px]
        C[数据表格区 auto]
        D[分页组件 48px]
    end

    subgraph "B: 操作工具栏"
        B1[左侧操作区]
        B2[中间筛选区]
        B3[右侧功能区]
    end

    subgraph "B1: 左侧操作区"
        B11[新增按钮]
        B12[批量操作]
        B13[导入按钮]
    end

    subgraph "B2: 中间筛选区"
        B21[快速搜索框]
        B22[高级筛选按钮]
        B23[重置条件按钮]
    end

    subgraph "B3: 右侧功能区"
        B31[导出按钮]
        B32[列设置按钮]
        B33[刷新按钮]
    end

    subgraph "C: 数据表格区"
        C1[表格固定头]
        C2[表格内容区 可滚动]
        C3[表格操作列]
    end

    A --> B
    B --> C
    C --> D
```

### 表格组件详细线框图

```mermaid
graph LR
    subgraph "表格组件 Table Component"
        A[选择列 40px]
        B[数据列 auto]
        C[状态列 100px]
        D[操作列 150px]
    end

    subgraph "B: 数据列 - 多列"
        B1[字段1列]
        B2[字段2列]
        B3[字段3列]
        B4[字段4列]
        B5[字段5列]
    end

    subgraph "C: 状态列"
        C1[状态标签]
        C2[状态文字]
        C3[状态图标]
    end

    subgraph "D: 操作列"
        D1[查看按钮]
        D2[编辑按钮]
        D3[删除按钮]
        D4[更多操作按钮]
    end
```

### 高级筛选面板线框图

```mermaid
graph TB
    subgraph "高级筛选面板 Advanced Filter"
        A[筛选标题栏]
        B[筛选条件区]
        C[筛选操作区]
    end

    subgraph "B: 筛选条件区 - 3列"
        B1[左侧条件列]
        B2[中间条件列]
        B3[右侧条件列]
    end

    subgraph "B1: 左侧条件列"
        B11[文本输入条件]
        B12[时间范围条件]
        B13[下拉选择条件]
    end

    subgraph "B2: 中间条件列"
        B21[多选框条件]
        B22[单选框条件]
        B23[数值范围条件]
    end

    subgraph "B3: 右侧条件列"
        B31[树形选择条件]
        B32[标签选择条件]
        B33[自定义条件]
    end

    A --> B
    B --> C
```

## 表单页面线框图

### 通用表单页面布局

```mermaid
graph TB
    subgraph "表单页面布局 Form Layout"
        A[页面标题栏 60px]
        B[进度指示器 48px]
        C[表单内容区 auto]
        D[操作按钮区 64px]
    end

    subgraph "B: 进度指示器"
        B1[步骤1 已完成]
        B2[步骤2 进行中]
        B3[步骤3 未开始]
        B4[步骤4 未开始]
        B5[连接线]
    end

    subgraph "C: 表单内容区"
        C1[基本信息卡片]
        C2[详细信息卡片]
        C3[附件上传卡片]
        C4[备注信息卡片]
    end

    subgraph "C1: 基本信息卡片"
        C11[2列布局]
        C12[表单字段组]
        C13[必填字段标记]
        C14[验证提示]
    end

    subgraph "D: 操作按钮区"
        D1[保存草稿按钮]
        D2[下一步按钮]
        D3[提交审核按钮]
        D4[取消按钮]
    end

    A --> B
    B --> C
    C --> D
```

### 表单字段组件线框图

```mermaid
graph LR
    subgraph "表单字段组 Form Field Group"
        A[标签区域 100px]
        B[输入区域 auto]
        C[验证区域 20px]
    end

    subgraph "B: 输入区域"
        B1[输入框组件]
        B2[选择器组件]
        B3[日期选择器]
        B4[文件上传组件]
    end

    subgraph "C: 验证区域"
        C1[错误提示图标]
        C2[错误提示文字]
        C3[成功提示图标]
        C4[帮助提示图标]
    end

    A --> B
    B --> C
```

### 多步骤表单线框图

```mermaid
graph TB
    subgraph "多步骤表单 Multi-Step Form"
        A[步骤导航区]
        B[步骤内容区]
        C[步骤操作区]
    end

    subgraph "A: 步骤导航区"
        A1[第一步 基本信息]
        A2[第二步 详细信息]
        A3[第三步 附件上传]
        A4[第四步 确认提交]
        A5[进度条]
    end

    subgraph "A1: 第一步内容"
        A11[商户基本信息]
        A12[联系人信息]
        A13[经营范围]
        A14[资质信息]
    end

    subgraph "A2: 第二步内容"
        A21[资产选择]
        A22[租赁要求]
        A23[费用标准]
        A24[特殊条款]
    end

    A1 --> B
    A2 --> B
    A3 --> B
    A4 --> B
```

## 详情页面线框图

### 详情页面布局

```mermaid
graph TB
    subgraph "详情页面布局 Detail Layout"
        A[页面头部 80px]
        B[标签页区域 48px]
        C[内容展示区 auto]
    end

    subgraph "A: 页面头部"
        A1[返回按钮]
        A2[页面标题]
        A3[状态标签]
        A4[操作按钮组]
    end

    subgraph "A4: 操作按钮组"
        A41[编辑按钮]
        A42[删除按钮]
        A43[导出按钮]
        A44[打印按钮]
    end

    subgraph "B: 标签页区域"
        B1[基本信息标签]
        B2[合同信息标签]
        B3[缴费记录标签]
        B4[操作日志标签]
    end

    subgraph "C: 内容展示区"
        C1[当前标签内容]
        C2[信息卡片组]
        C3[数据表格区]
    end

    A --> B
    B --> C
```

### 信息卡片线框图

```mermaid
graph TB
    subgraph "信息卡片 Info Card"
        A[卡片标题栏 48px]
        B[卡片内容区 auto]
        C[卡片操作栏 48px]
    end

    subgraph "A: 卡片标题栏"
        A1[卡片图标]
        A2[卡片标题]
        A3[更多按钮]
    end

    subgraph "B: 卡片内容区 - 3列布局"
        B1[左侧信息列]
        B2[中间信息列]
        B3[右侧信息列]
    end

    subgraph "B1: 左侧信息列"
        B11[字段名1]
        B12[字段值1]
        B13[字段名2]
        B14[字段值2]
    end

    A --> B
    B --> C
```

## 数据可视化页面线框图

### 图表页面布局

```mermaid
graph TB
    subgraph "图表页面布局 Chart Layout"
        A[查询条件区 80px]
        B[图表展示区 400px]
        C[数据表格区 auto]
    end

    subgraph "A: 查询条件区"
        A1[时间范围选择]
        A2[统计维度选择]
        A3[对比条件选择]
        A4[查询按钮]
    end

    subgraph "B: 图表展示区 - 2x2网格"
        B1[左上图表区]
        B2[右上图表区]
        B3[左下图表区]
        B4[右下图表区]
    end

    subgraph "B1: 左上图表区"
        B11[图表标题]
        B12[图例说明]
        B13[折线图]
        B14[数据标签]
    end

    subgraph "B2: 右上图表区"
        B21[图表标题]
        B22[饼图]
        B23[百分比标签]
        B24[中心空白]
    end

    A --> B
    B --> C
```

### 驾驶舱线框图

```mermaid
graph TB
    subgraph "驾驶舱布局 Dashboard"
        A[顶部KPI区 120px]
        B[核心指标区 200px]
        C[对比分析区 200px]
        D[趋势图表区 300px]
        E[实时数据区 auto]
    end

    subgraph "A: 顶部KPI区 - 4列"
        A1[总收入指标]
        A2[出租率指标]
        A3[新增商户指标]
        A4[活跃度指标]
    end

    subgraph "B: 核心指标区 - 2x2网格"
        B1[资产统计]
        B2[合同统计]
        B3[缴费统计]
        B4[招商统计]
    end

    subgraph "D: 趋势图表区"
        D1[收入趋势图]
        D2[出租趋势图]
        D3[商户增长图]
    end

    A --> B
    B --> C
    C --> D
    D --> E
```

## 移动端适配线框图

### 移动端主界面

```mermaid
graph TB
    subgraph "移动端主界面 Mobile Main"
        A[顶部导航栏 48px]
        B[底部标签栏 56px]
        C[主内容区 auto]
    end

    subgraph "A: 顶部导航栏"
        A1[汉堡菜单按钮]
        A2[页面标题]
        A3[搜索按钮]
        A4[通知按钮]
    end

    subgraph "B: 底部标签栏"
        B1[首页标签]
        B2[资产标签]
        B3[合同标签]
        B4[报表标签]
    end

    subgraph "C: 主内容区"
        C1[仪表盘卡片]
        C2[快速操作按钮]
        C3[数据列表]
    end

    A --> C
    B --> C
```

### 移动端表单页面

```mermaid
graph TB
    subgraph "移动端表单 Mobile Form"
        A[顶部导航栏 48px]
        B[表单内容区 auto]
        C[底部固定按钮区 64px]
    end

    subgraph "A: 顶部导航栏"
        A1[返回按钮]
        A2[页面标题]
        A3[保存按钮]
    end

    subgraph "B: 表单内容区"
        B1[单列布局]
        B2[大输入框]
        B3[触摸友好选择器]
        B4[分组卡片]
    end

    subgraph "C: 底部固定按钮区"
        C1[下一步按钮]
        C2[提交按钮]
    end

    A --> B
    B --> C
```

---

**设计完成时间**: 2025-10-25
**设计风格**: 扁平化Material Design
**设计工具**: Mermaid图表
**下一步**: 完善组件设计规范文档