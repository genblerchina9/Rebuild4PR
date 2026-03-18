# 小程序首页工作台 UI 升级计划

> 基于 Figma 设计稿重构首页 UI

## 一、设计稿分析

### 1.1 Figma 设计结构

```
┌─────────────────────────────────────┐
│  顶部欢迎区（蓝色渐变，底部圆角）     │
│  - 问候语 + 日期                     │
│  - 角色切换标签（物业/营运/财务/商户）│
│  - 通知图标（右上角）                 │
├─────────────────────────────────────┤
│  数据统计卡片（2x2 网格）            │
│  - 待处理工单 (12) 蓝色               │
│  - 紧急事项 (3) 红色                  │
│  - 今日新增 (28) 深色                 │
│  - 本月完成率 (94%) 绿色              │
├─────────────────────────────────────┤
│  常用功能（4x2 网格，8个入口）        │
│  - 创建工单、审批任务、招商意向       │
│  - 合同管理、开业筹备、收付管理       │
│  - 工单池、消息中心                   │
├─────────────────────────────────────┤
│  待办事项                            │
│  - 筛选标签（全部/逾期/审批/任务）    │
│  - 待办列表                          │
└─────────────────────────────────────┘
```

### 1.2 设计关键参数

| 元素 | 设计值 |
|------|--------|
| 顶部渐变 | `linear-gradient(151.78deg, #155DFC 0%, #193CB8 100%)` |
| 统计卡片背景 | `rgba(255,255,255,0.9)` |
| 统计卡片圆角 | `16px` |
| 统计数值字号 | `24px` Bold |
| 统计标签字号 | `12px` Regular |
| 功能图标背景 | 各色系淡色（蓝/紫/橙/绿/黄/红/青/靛） |
| 功能图标圆角 | `16px` |
| 待办项图标背景 | 圆形，带颜色区分 |
| 底部导航高度 | `64px` |

### 1.3 颜色系统

```
主色（蓝色）: #155DFC
紧急色（红色）: #FB2C36
成功色（绿色）: #00BC7D
深色文字: #1D293D
次要文字: #62748E
辅助文字: #90A1B9
背景色: #F0F2F5
卡片背景: rgba(255,255,255,0.9)
```

## 二、现有实现对比

### 2.1 可复用组件

| 组件 | 路径 | 复用方式 |
|------|------|---------|
| KpiCard | `src/components/KpiCard.vue` | 升级样式 |
| TodoCard | `src/components/TodoCard.vue` | 升级样式 |
| AppIcon | `src/components/AppIcon/index.vue` | 可复用 |

### 2.2 需要修改的文件

| 文件 | 修改内容 |
|------|---------|
| `src/pages/home/index.vue` | 重构布局和样式 |
| `src/components/KpiCard.vue` | 调整卡片样式 |
| `src/uni.scss` | 新增设计变量 |
| `src/api/dashboard.js` | 可能需要调整接口 |

## 三、实现方案

### 3.1 任务拆分

```
T1. 更新 SCSS 变量
    └── 添加新的颜色变量和样式

T2. 重构 KpiCard 组件
    └── 按设计稿调整卡片布局

T3. 创建 QuickAction 组件
    └── 常用功能入口组件

T4. 更新 TodoCard 组件
    └── 调整待办卡片样式

T5. 重构首页布局
    └── 按设计稿重构整体布局

T6. 调整数据接口（如需）
    └── 确保数据对接正确
```

### 3.2 关键实现细节

#### 3.2.1 顶部欢迎区

```vue
<view class="welcome-header">
  <!-- 装饰背景 -->
  <view class="welcome-bg"></view>

  <!-- 问候语 -->
  <view class="greeting">
    <text class="greeting-text">{{ greeting }}，{{ userName }}</text>
    <text class="greeting-date">{{ currentDate }}</text>
  </view>

  <!-- 通知图标 -->
  <view class="notification-btn" @click="goToMessages">
    <image src="/static/icons/bell.svg" />
    <view v-if="unreadCount > 0" class="badge"></view>
  </view>

  <!-- 角色标签 -->
  <scroll-view scroll-x class="role-tabs">
    <view v-for="role in roles"
          :class="['role-tab', { active: activeRole === role.key }]">
      {{ role.label }}
    </view>
  </scroll-view>
</view>
```

#### 3.2.2 统计卡片

```vue
<view class="stats-grid">
  <view v-for="stat in stats" class="stat-card">
    <text class="stat-value" :style="{ color: stat.color }">{{ stat.value }}</text>
    <text class="stat-label">{{ stat.label }}</text>
  </view>
</view>
```

#### 3.2.3 常用功能

```vue
<view class="section-card quick-section">
  <text class="section-title">常用功能</text>
  <view class="quick-grid">
    <view v-for="action in quickActions" class="quick-item" @click="navigateTo(action.url)">
      <view class="quick-icon" :style="{ background: action.bgColor }">
        <AppIcon :name="action.icon" />
      </view>
      <text class="quick-label">{{ action.label }}</text>
    </view>
  </view>
</view>
```

### 3.3 数据结构

#### 统计数据
```javascript
const stats = computed(() => [
  { value: overview.value.pendingWorkorders, label: '待处理工单', color: '#155DFC' },
  { value: overview.value.urgentItems, label: '紧急事项', color: '#FB2C36' },
  { value: overview.value.todayNew, label: '今日新增', color: '#1D293D' },
  { value: overview.value.monthlyRate, label: '本月完成率', color: '#00BC7D' }
])
```

#### 常用功能
```javascript
const quickActions = [
  { icon: 'plus', label: '创建工单', bgColor: '#EFF6FF', url: '/pagesWorkorder/create' },
  { icon: 'check', label: '审批任务', bgColor: '#FAF5FF', url: '/pagesApproval/list' },
  { icon: 'handshake', label: '招商意向', bgColor: '#FFF7ED', url: '/pagesBusiness/intention' },
  { icon: 'file', label: '合同管理', bgColor: '#ECFDF5', url: '/pagesBusiness/contract' },
  { icon: 'store', label: '开业筹备', bgColor: '#FFFBEB', url: '/pagesOperation/prepare' },
  { icon: 'wallet', label: '收付管理', bgColor: '#FFF1F2', url: '/pagesBusiness/payment' },
  { icon: 'list', label: '工单池', bgColor: '#ECFEFF', url: '/pagesWorkorder/pool' },
  { icon: 'message', label: '消息中心', bgColor: '#EEF2FF', url: '/pages/message/index' }
]
```

## 四、文件修改清单

### 4.1 需要修改的文件

1. **`src/pages/home/index.vue`** - 主页面重构
2. **`src/components/KpiCard.vue`** - 统计卡片组件升级
3. **`src/uni.scss`** - 添加新样式变量

### 4.2 可能需要新建的文件

- `src/components/QuickAction.vue` - 快捷入口组件（可选，也可以内联）

## 五、验收标准

1. ✅ UI 与 Figma 设计稿一致
2. ✅ 角色切换功能正常
3. ✅ 统计数据正确显示
4. ✅ 快捷入口点击跳转正确
5. ✅ 待办列表显示正常
6. ✅ 底部导航栏正常工作
7. ✅ 微信开发者工具预览正常

## 六、风险与注意事项

1. **图标系统**：设计稿使用 SVG 图标，现有 AppIcon 是 CSS 实现，需要评估是否需要调整
2. **数据接口**：需要确认后端是否已提供对应的数据字段
3. **兼容性**：确保在不同机型上显示正常

## 七、执行顺序

```
1. 更新 uni.scss 样式变量
2. 重构 KpiCard 组件
3. 重构首页 index.vue
4. 测试验证
```
